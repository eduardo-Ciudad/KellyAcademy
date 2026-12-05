package eduar.studymindredacao.application.usecase;

import eduar.studymindredacao.domain.exception.CadastroFechadoException;
import eduar.studymindredacao.domain.exception.CredenciaisInvalidasException;
import eduar.studymindredacao.domain.model.IdentidadeGoogle;
import eduar.studymindredacao.domain.model.TokenGerado;
import eduar.studymindredacao.domain.model.Usuario;
import eduar.studymindredacao.domain.model.enums.Role;
import eduar.studymindredacao.domain.port.GeradorTokenPort;
import eduar.studymindredacao.domain.port.GoogleTokenVerifierPort;
import eduar.studymindredacao.domain.port.SenhaEncoderPort;
import eduar.studymindredacao.domain.port.TokenPort;
import eduar.studymindredacao.domain.port.UsuarioRepositoryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Optional;

/**
 * Login com Google a partir do ID token que o botão do Google entregou ao front. Três caminhos:
 * <ol>
 *   <li>conta já vinculada (pelo sub): só entra;</li>
 *   <li>e-mail já cadastrado sem vínculo: vincula e entra;</li>
 *   <li>e-mail novo: cria a conta (respeitando a política de cadastro), vincula e entra.</li>
 * </ol>
 * Conta criada pelo Google recebe uma senha aleatória que ninguém conhece; se o aluno quiser entrar com senha
 * depois, usa o "Esqueci minha senha".
 */
@Service
public class AutenticarComGoogleService {
    private final GoogleTokenVerifierPort googleVerifier;
    private final UsuarioRepositoryPort usuarioRepository;
    private final SenhaEncoderPort senhaEncoder;
    private final GeradorTokenPort geradorToken;
    private final TokenPort tokenPort;
    private final PoliticaCadastro politica;
    private final Clock clock;

    public AutenticarComGoogleService(
            GoogleTokenVerifierPort googleVerifier,
            UsuarioRepositoryPort usuarioRepository,
            SenhaEncoderPort senhaEncoder,
            GeradorTokenPort geradorToken,
            TokenPort tokenPort,
            PoliticaCadastro politica,
            Clock clock
    ) {
        this.googleVerifier = googleVerifier;
        this.usuarioRepository = usuarioRepository;
        this.senhaEncoder = senhaEncoder;
        this.geradorToken = geradorToken;
        this.tokenPort = tokenPort;
        this.politica = politica;
        this.clock = clock;
    }

    @Transactional
    public TokenGerado autenticar(String idToken) {
        if (idToken == null || idToken.isBlank()) {
            throw new CredenciaisInvalidasException();
        }
        IdentidadeGoogle identidade = googleVerifier.verificar(idToken);
        // Sem e-mail verificado o Google não garante que o e-mail é do aluno: não cria nem vincula conta
        if (!identidade.emailVerificado()) {
            throw new CredenciaisInvalidasException();
        }

        Optional<Usuario> vinculado = usuarioRepository.buscarPorGoogleSub(identidade.sub());
        if (vinculado.isPresent()) {
            return tokenPort.gerar(vinculado.get());
        }

        OffsetDateTime agora = OffsetDateTime.now(clock);
        Usuario usuario = usuarioRepository.buscarPorEmail(identidade.email())
                .map(existente -> vincularContaExistente(existente, identidade, agora))
                .orElseGet(() -> criarConta(identidade, agora));
        return tokenPort.gerar(usuario);
    }

    private Usuario vincularContaExistente(Usuario existente, IdentidadeGoogle identidade, OffsetDateTime agora) {
        boolean estavaVerificado = existente.emailVerificado();
        vincularOuRecusar(existente, identidade, agora);

        if (!estavaVerificado) {
            /*
             * Pre-hijack: alguém pode ter cadastrado o e-mail do aluno antes dele, com uma senha que só essa pessoa
             * sabe, e nunca confirmou o e-mail. Agora que o Google provou quem é o dono, a senha é trocada por uma
             * aleatória e a versão da sessão sobe (derruba qualquer sessão aberta por quem cadastrou).
             */
            return usuarioRepository.alterarSenha(existente.id(), senhaAleatoria(), agora)
                    .orElseThrow(CredenciaisInvalidasException::new);
        }
        return usuarioRepository.buscarPorId(existente.id()).orElseThrow(CredenciaisInvalidasException::new);
    }

    private Usuario criarConta(IdentidadeGoogle identidade, OffsetDateTime agora) {
        if (!politica.permite(identidade.email())) {
            throw new CadastroFechadoException();
        }
        // O Google já verificou o e-mail: a conta nasce confirmada e não sai e-mail de verificação
        var nova = usuarioRepository.salvar(new Usuario(
                null,
                identidade.nomeParaConta(),
                identidade.email(),
                senhaAleatoria(),
                Role.ALUNO,
                null,
                agora
        ));
        vincularOuRecusar(nova, identidade, agora);
        return nova;
    }

    /** Falha se a conta já tem outro Google vinculado ou se o sub foi vinculado a outra conta no meio do caminho. */
    private void vincularOuRecusar(Usuario usuario, IdentidadeGoogle identidade, OffsetDateTime agora) {
        if (!usuarioRepository.vincularGoogle(usuario.id(), identidade.sub(), agora)) {
            throw new CredenciaisInvalidasException();
        }
    }

    private String senhaAleatoria() {
        return senhaEncoder.codificar(geradorToken.emitir().valorEmClaro());
    }
}
