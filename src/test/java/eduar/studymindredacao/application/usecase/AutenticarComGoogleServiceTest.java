package eduar.studymindredacao.application.usecase;

import eduar.studymindredacao.domain.exception.CadastroFechadoException;
import eduar.studymindredacao.domain.exception.CredenciaisInvalidasException;
import eduar.studymindredacao.domain.exception.LoginGoogleIndisponivelException;
import eduar.studymindredacao.domain.model.DadosToken;
import eduar.studymindredacao.domain.model.IdentidadeGoogle;
import eduar.studymindredacao.domain.model.TokenGerado;
import eduar.studymindredacao.domain.model.Usuario;
import eduar.studymindredacao.domain.model.enums.Role;
import eduar.studymindredacao.domain.port.GoogleTokenVerifierPort;
import eduar.studymindredacao.domain.port.TokenPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AutenticarComGoogleServiceTest {
    private static final Instant INSTANTE = Instant.parse("2026-12-05T13:00:00Z");
    private static final OffsetDateTime AGORA = OffsetDateTime.ofInstant(INSTANTE, ZoneOffset.UTC);
    private static final String TOKEN_GOOGLE = "id-token-do-google";
    private static final String SUB = "109876543210";
    private static final String EMAIL = "aluno@gmail.com";

    private UsuarioRepositoryEmMemoria repository;
    private GoogleFake google;
    private List<Usuario> tokensGeradosPara;
    private AutenticarComGoogleService service;

    /** Devolve a identidade cadastrada para cada ID token; token desconhecido = inválido. */
    static class GoogleFake implements GoogleTokenVerifierPort {
        final Map<String, IdentidadeGoogle> identidades = new HashMap<>();
        RuntimeException falha;

        @Override
        public IdentidadeGoogle verificar(String idToken) {
            if (falha != null) {
                throw falha;
            }
            var identidade = identidades.get(idToken);
            if (identidade == null) {
                throw new CredenciaisInvalidasException();
            }
            return identidade;
        }
    }

    private final TokenPort tokenFake = new TokenPort() {
        @Override
        public TokenGerado gerar(Usuario usuario) {
            tokensGeradosPara.add(usuario);
            return new TokenGerado("jwt-de-" + usuario.email(), INSTANTE.plusSeconds(3600));
        }

        @Override
        public Optional<DadosToken> validar(String token) {
            return Optional.empty();
        }
    };

    private AutenticarComGoogleService novoService(PoliticaCadastro politica) {
        return new AutenticarComGoogleService(google, repository, new SenhaEncoderFake(), new GeradorTokenFake(),
                tokenFake, politica, Clock.fixed(INSTANTE, ZoneOffset.UTC));
    }

    @BeforeEach
    void setUp() {
        repository = new UsuarioRepositoryEmMemoria();
        google = new GoogleFake();
        tokensGeradosPara = new ArrayList<>();
        google.identidades.put(TOKEN_GOOGLE, new IdentidadeGoogle(SUB, EMAIL, true, "Ana Souza"));
        service = novoService(PoliticaCadastro.aberta());
    }

    private Usuario contaComSenha(String email, OffsetDateTime verificadoEm) {
        return repository.salvar(new Usuario(null, "Ana", email, "hash:senha-da-ana", Role.ALUNO,
                AGORA.minusDays(10), verificadoEm));
    }

    private Usuario ultimoComToken() {
        return tokensGeradosPara.get(tokensGeradosPara.size() - 1);
    }

    @Test
    void contaJaVinculadaSoEntraSemMexerEmNada() {
        var conta = contaComSenha(EMAIL, AGORA.minusDays(10));
        repository.vincularGoogle(conta.id(), SUB, AGORA.minusDays(5));
        var antes = repository.buscarPorId(conta.id()).orElseThrow();

        var token = service.autenticar(TOKEN_GOOGLE);

        assertThat(token.token()).isEqualTo("jwt-de-" + EMAIL);
        assertThat(repository.buscarPorId(conta.id())).contains(antes);
    }

    @Test
    void contaVinculadaEntraPeloSubMesmoSeOEmailDoGoogleMudou() {
        var conta = contaComSenha("antigo@gmail.com", AGORA.minusDays(10));
        repository.vincularGoogle(conta.id(), SUB, AGORA.minusDays(5));
        google.identidades.put(TOKEN_GOOGLE, new IdentidadeGoogle(SUB, "novo@gmail.com", true, null));

        service.autenticar(TOKEN_GOOGLE);

        assertThat(ultimoComToken().id()).isEqualTo(conta.id());
        assertThat(repository.existePorEmail("novo@gmail.com")).isFalse();
    }

    @Test
    void emailJaVerificadoEVinculadoSemTrocarASenha() {
        var conta = contaComSenha(EMAIL, AGORA.minusDays(10));

        service.autenticar(TOKEN_GOOGLE);

        var depois = repository.buscarPorId(conta.id()).orElseThrow();
        assertThat(repository.googleSubDe(conta.id())).isEqualTo(SUB);
        assertThat(depois.senhaHash()).isEqualTo("hash:senha-da-ana");
        assertThat(depois.versaoSessao()).isZero();
        assertThat(depois.emailVerificadoEm()).isEqualTo(AGORA.minusDays(10));
        assertThat(ultimoComToken().id()).isEqualTo(conta.id());
    }

    @Test
    void emailNaoVerificadoEVinculadoETemASenhaInvalidadaContraPreHijack() {
        var conta = contaComSenha(EMAIL, null);

        service.autenticar(TOKEN_GOOGLE);

        var depois = repository.buscarPorId(conta.id()).orElseThrow();
        assertThat(repository.googleSubDe(conta.id())).isEqualTo(SUB);
        assertThat(depois.senhaHash()).as("a senha de quem cadastrou deixa de valer").isNotEqualTo("hash:senha-da-ana");
        assertThat(depois.versaoSessao()).as("as sessões de quem cadastrou caem").isEqualTo(1);
        assertThat(depois.emailVerificado()).isTrue();
        assertThat(ultimoComToken().versaoSessao()).as("o JWT sai com a versão nova").isEqualTo(1);
    }

    @Test
    void contaComOutroGoogleVinculadoERecusada() {
        var conta = contaComSenha(EMAIL, AGORA.minusDays(10));
        repository.vincularGoogle(conta.id(), "outro-sub", AGORA.minusDays(5));

        assertThatThrownBy(() -> service.autenticar(TOKEN_GOOGLE))
                .isInstanceOf(CredenciaisInvalidasException.class);
        assertThat(repository.googleSubDe(conta.id())).isEqualTo("outro-sub");
        assertThat(tokensGeradosPara).isEmpty();
    }

    @Test
    void emailNaoVerificadoNoGoogleERecusadoSemCriarNada() {
        google.identidades.put(TOKEN_GOOGLE, new IdentidadeGoogle(SUB, EMAIL, false, "Ana"));

        assertThatThrownBy(() -> service.autenticar(TOKEN_GOOGLE))
                .isInstanceOf(CredenciaisInvalidasException.class);
        assertThat(repository.existePorEmail(EMAIL)).isFalse();
    }

    @Test
    void emailNaoVerificadoNoGoogleNaoVinculaContaExistente() {
        var conta = contaComSenha(EMAIL, AGORA.minusDays(10));
        google.identidades.put(TOKEN_GOOGLE, new IdentidadeGoogle(SUB, EMAIL, false, "Ana"));

        assertThatThrownBy(() -> service.autenticar(TOKEN_GOOGLE))
                .isInstanceOf(CredenciaisInvalidasException.class);
        assertThat(repository.googleSubDe(conta.id())).isNull();
    }

    @Test
    void contaNovaNasceVerificadaComoAlunoEVinculada() {
        service.autenticar(TOKEN_GOOGLE);

        var nova = repository.buscarPorEmail(EMAIL).orElseThrow();
        assertThat(nova.nome()).isEqualTo("Ana Souza");
        assertThat(nova.role()).isEqualTo(Role.ALUNO);
        assertThat(nova.emailVerificadoEm()).isEqualTo(AGORA);
        assertThat(repository.googleSubDe(nova.id())).isEqualTo(SUB);
        assertThat(ultimoComToken().id()).isEqualTo(nova.id());
    }

    @Test
    void contaNovaRecebeSenhaAleatoriaQueNinguemConhece() {
        service.autenticar(TOKEN_GOOGLE);

        var nova = repository.buscarPorEmail(EMAIL).orElseThrow();
        assertThat(nova.senhaHash()).startsWith("hash:token-");
    }

    @Test
    void contaNovaSemNomeNoGoogleUsaAParteAntesDoArroba() {
        google.identidades.put(TOKEN_GOOGLE, new IdentidadeGoogle(SUB, EMAIL, true, null));

        service.autenticar(TOKEN_GOOGLE);

        assertThat(repository.buscarPorEmail(EMAIL).orElseThrow().nome()).isEqualTo("aluno");
    }

    @Test
    void cadastroFechadoRecusaEmailForaDaListaSemCriarNada() {
        var fechado = novoService(PoliticaCadastro.de(false, "amigo@gmail.com"));

        assertThatThrownBy(() -> fechado.autenticar(TOKEN_GOOGLE))
                .isInstanceOf(CadastroFechadoException.class);
        assertThat(repository.existePorEmail(EMAIL)).isFalse();
    }

    @Test
    void cadastroFechadoAceitaEmailDaLista() {
        var fechado = novoService(PoliticaCadastro.de(false, EMAIL));

        fechado.autenticar(TOKEN_GOOGLE);

        assertThat(repository.existePorEmail(EMAIL)).isTrue();
    }

    @Test
    void cadastroFechadoNaoImpedeQuemJaTemConta() {
        var conta = contaComSenha(EMAIL, AGORA.minusDays(10));
        var fechado = novoService(PoliticaCadastro.de(false, ""));

        fechado.autenticar(TOKEN_GOOGLE);

        assertThat(ultimoComToken().id()).isEqualTo(conta.id());
    }

    @Test
    void tokenInvalidoPropagaCredenciaisInvalidas() {
        assertThatThrownBy(() -> service.autenticar("token-falso"))
                .isInstanceOf(CredenciaisInvalidasException.class);
        assertThat(tokensGeradosPara).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void tokenAusenteERecusadoSemChamarOGoogle(String idToken) {
        google.falha = new IllegalStateException("não deveria chamar o Google");

        assertThatThrownBy(() -> service.autenticar(idToken))
                .isInstanceOf(CredenciaisInvalidasException.class);
    }

    @Test
    void googleIndisponivelPropagaAExcecao() {
        google.falha = new LoginGoogleIndisponivelException("login com Google desligado");

        assertThatThrownBy(() -> service.autenticar(TOKEN_GOOGLE))
                .isInstanceOf(LoginGoogleIndisponivelException.class);
    }
}
