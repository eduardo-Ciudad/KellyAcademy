package eduar.studymindredacao.adapter.out.persistence.repository;

import eduar.studymindredacao.domain.model.Usuario;
import eduar.studymindredacao.domain.model.enums.Role;
import eduar.studymindredacao.domain.port.UsuarioRepositoryPort;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Vínculo com a conta Google contra o Postgres real (Flyway até a V29). Cada teste roda numa transação
 * desfeita no fim; antes de ler o que está no banco faz flush + clear.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(UsuarioRepositoryAdapter.class)
class UsuarioVinculoGoogleIntegrationTest {
    private static final OffsetDateTime AGORA = OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.SECONDS);

    @Autowired
    private UsuarioRepositoryPort usuarios;
    @Autowired
    private EntityManager em;

    private UUID id;
    private String sub;

    @BeforeEach
    void criarUsuario() {
        id = novoUsuario();
        sub = "google-" + UUID.randomUUID();
        recarregarDoBanco();
    }

    private UUID novoUsuario() {
        String email = "google-" + UUID.randomUUID() + "@exemplo.com";
        return usuarios.salvar(new Usuario(null, "Teste", email, "hash", Role.ALUNO, null, null)).id();
    }

    private void recarregarDoBanco() {
        em.flush();
        em.clear();
    }

    private String googleSubNoBanco(UUID usuarioId) {
        recarregarDoBanco();
        return (String) em.createNativeQuery("SELECT google_sub FROM usuarios WHERE id = :id")
                .setParameter("id", usuarioId)
                .getSingleResult();
    }

    @Test
    void contaNovaNasceSemVinculo() {
        assertThat(googleSubNoBanco(id)).isNull();
        assertThat(usuarios.buscarPorGoogleSub(sub)).isEmpty();
    }

    @Test
    void vincularGravaOSubEPermiteBuscarPorEle() {
        assertThat(usuarios.vincularGoogle(id, sub, AGORA)).isTrue();

        assertThat(googleSubNoBanco(id)).isEqualTo(sub);
        assertThat(usuarios.buscarPorGoogleSub(sub)).get().extracting(Usuario::id).isEqualTo(id);
    }

    @Test
    void vincularConfirmaOEmailQueAindaNaoEstavaVerificado() {
        usuarios.vincularGoogle(id, sub, AGORA);
        recarregarDoBanco();

        assertThat(usuarios.buscarPorId(id).orElseThrow().emailVerificadoEm()).isAtSameInstantAs(AGORA);
    }

    @Test
    void vincularMantemADataDeVerificacaoQueJaExistia() {
        var verificadoEm = AGORA.minusDays(3);
        usuarios.salvar(usuarios.buscarPorId(id).orElseThrow().comEmailVerificado(verificadoEm));
        recarregarDoBanco();

        usuarios.vincularGoogle(id, sub, AGORA);
        recarregarDoBanco();

        assertThat(usuarios.buscarPorId(id).orElseThrow().emailVerificadoEm()).isAtSameInstantAs(verificadoEm);
    }

    @Test
    void contaJaVinculadaNaoTrocaDeSub() {
        usuarios.vincularGoogle(id, sub, AGORA);

        assertThat(usuarios.vincularGoogle(id, "outro-" + UUID.randomUUID(), AGORA)).isFalse();
        assertThat(googleSubNoBanco(id)).isEqualTo(sub);
    }

    @Test
    void subQueJaEstaEmOutraContaNaoVinculaDeNovo() {
        usuarios.vincularGoogle(id, sub, AGORA);
        UUID outra = novoUsuario();

        assertThat(usuarios.vincularGoogle(outra, sub, AGORA)).isFalse();
        assertThat(googleSubNoBanco(outra)).isNull();
    }

    @Test
    void vincularContaInexistenteDevolveFalse() {
        assertThat(usuarios.vincularGoogle(UUID.randomUUID(), sub, AGORA)).isFalse();
    }

    @Test
    void buscarPorSubVazioDevolveVazio() {
        assertThat(usuarios.buscarPorGoogleSub(null)).isEmpty();
        assertThat(usuarios.buscarPorGoogleSub(" ")).isEmpty();
    }

    @Test
    void vincularSemSubFalhaAntesDoBanco() {
        assertThatThrownBy(() -> usuarios.vincularGoogle(id, " ", AGORA))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("sub");
    }

    @Test
    void salvarUmUsuarioDepoisDoVinculoNaoApagaOVinculo() {
        var carregadoAntes = usuarios.buscarPorId(id).orElseThrow();
        usuarios.vincularGoogle(id, sub, AGORA);
        recarregarDoBanco();

        usuarios.salvar(carregadoAntes.comEmailVerificado(AGORA.plusMinutes(5)));

        assertThat(googleSubNoBanco(id)).isEqualTo(sub);
    }

    @Test
    void oBancoRecusaOMesmoSubEmDuasContas() {
        usuarios.vincularGoogle(id, sub, AGORA);
        UUID outra = novoUsuario();
        recarregarDoBanco();

        // último passo do teste: depois do erro a transação do Postgres fica abortada
        assertThatThrownBy(() -> em.createNativeQuery("UPDATE usuarios SET google_sub = :sub WHERE id = :id")
                .setParameter("sub", sub)
                .setParameter("id", outra)
                .executeUpdate())
                .isInstanceOf(PersistenceException.class);
    }
}
