package eduar.studymindredacao.adapter.out.persistence.repository;

import eduar.studymindredacao.domain.model.Usuario;
import eduar.studymindredacao.domain.model.enums.Role;
import eduar.studymindredacao.domain.port.UsoIAMensalRepositoryPort;
import eduar.studymindredacao.domain.port.UsuarioRepositoryPort;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contadores mensais (V28) direto no Postgres. NOT_SUPPORTED desliga a transação do @DataJpaTest: cada reserva
 * faz commit na própria transação, como em produção, e as threads do teste de concorrência disputam a mesma
 * linha de verdade (mesmo motivo do UsoIAGlobalIntegrationTest). Cada teste cria um aluno e o apaga no fim;
 * o ON DELETE CASCADE da V28 leva os contadores junto.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({UsoIAMensalRepositoryAdapter.class, UsuarioRepositoryAdapter.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class UsoIAMensalRepositoryAdapterIntegrationTest {
    private static final YearMonth NOVEMBRO = YearMonth.of(2026, 11);
    private static final YearMonth DEZEMBRO = YearMonth.of(2026, 12);

    @Autowired
    private UsoIAMensalRepositoryPort mensal;
    @Autowired
    private UsuarioRepositoryPort usuarios;
    @Autowired
    private EntityManagerFactory emf;

    private UUID aluno;

    @BeforeEach
    void criarAluno() {
        String email = "uso-mensal-" + UUID.randomUUID() + "@exemplo.com";
        aluno = usuarios.salvar(new Usuario(null, "Teste", email, "hash", Role.ALUNO, null, null)).id();
    }

    @AfterEach
    void apagarAluno() {
        var em = emf.createEntityManager();
        try {
            em.getTransaction().begin();
            em.createNativeQuery("DELETE FROM usuarios WHERE id = :id").setParameter("id", aluno).executeUpdate();
            em.getTransaction().commit();
        } finally {
            em.close();
        }
    }

    @Test
    void reservaAteOLimiteERecusaASeguinte() {
        for (int i = 0; i < 4; i++) {
            assertThat(mensal.reservarCorrecao(aluno, DEZEMBRO, 4)).isTrue();
        }

        assertThat(mensal.reservarCorrecao(aluno, DEZEMBRO, 4)).isFalse();
        assertThat(mensal.contarCorrecoes(aluno, DEZEMBRO)).isEqualTo(4);
    }

    @Test
    void liberarDevolveUmaVagaENuncaFicaNegativo() {
        mensal.reservarCorrecao(aluno, DEZEMBRO, 4);
        mensal.reservarCorrecao(aluno, DEZEMBRO, 4);

        mensal.liberarCorrecao(aluno, DEZEMBRO);
        assertThat(mensal.contarCorrecoes(aluno, DEZEMBRO)).isEqualTo(1);

        mensal.liberarCorrecao(aluno, DEZEMBRO);
        mensal.liberarCorrecao(aluno, DEZEMBRO);
        assertThat(mensal.contarCorrecoes(aluno, DEZEMBRO)).isZero();
    }

    @Test
    void liberarSemLinhaNoMesNaoFalha() {
        mensal.liberarTranscricao(aluno, DEZEMBRO);

        assertThat(mensal.contarTranscricoes(aluno, DEZEMBRO)).isZero();
    }

    @Test
    void correcoesETranscricoesSaoContadoresIndependentes() {
        mensal.reservarCorrecao(aluno, DEZEMBRO, 1);

        assertThat(mensal.reservarCorrecao(aluno, DEZEMBRO, 1)).isFalse();
        assertThat(mensal.reservarTranscricao(aluno, DEZEMBRO, 2)).isTrue();
        assertThat(mensal.reservarTranscricao(aluno, DEZEMBRO, 2)).isTrue();
        assertThat(mensal.reservarTranscricao(aluno, DEZEMBRO, 2)).isFalse();
        assertThat(mensal.contarCorrecoes(aluno, DEZEMBRO)).isEqualTo(1);
        assertThat(mensal.contarTranscricoes(aluno, DEZEMBRO)).isEqualTo(2);
    }

    @Test
    void mesesNaoSeMisturam() {
        for (int i = 0; i < 4; i++) {
            mensal.reservarCorrecao(aluno, NOVEMBRO, 4);
        }

        assertThat(mensal.reservarCorrecao(aluno, NOVEMBRO, 4)).isFalse();
        assertThat(mensal.reservarCorrecao(aluno, DEZEMBRO, 4)).isTrue();
        assertThat(mensal.contarCorrecoes(aluno, DEZEMBRO)).isEqualTo(1);
    }

    @Test
    void mesSemUsoContaZero() {
        assertThat(mensal.contarCorrecoes(aluno, DEZEMBRO)).isZero();
        assertThat(mensal.contarTranscricoes(aluno, DEZEMBRO)).isZero();
    }

    @Test
    void limiteZeroRecusa() {
        assertThat(mensal.reservarCorrecao(aluno, DEZEMBRO, 0)).isFalse();
        assertThat(mensal.reservarTranscricao(aluno, DEZEMBRO, 0)).isFalse();
    }

    @Test
    void zerarVoltaOsDoisContadoresAZero() {
        mensal.reservarCorrecao(aluno, DEZEMBRO, 4);
        mensal.reservarTranscricao(aluno, DEZEMBRO, 2);

        assertThat(mensal.zerarContadores(aluno, DEZEMBRO)).isTrue();
        assertThat(mensal.contarCorrecoes(aluno, DEZEMBRO)).isZero();
        assertThat(mensal.contarTranscricoes(aluno, DEZEMBRO)).isZero();
    }

    @Test
    void zerarSemLinhaNoMesDevolveFalse() {
        assertThat(mensal.zerarContadores(aluno, DEZEMBRO)).isFalse();
    }

    @Test
    void oitoReservasSimultaneasComQuatroVagasSoQuatroPassam() throws Exception {
        List<Boolean> resultados = disputarAoMesmoTempo(8, () -> mensal.reservarCorrecao(aluno, DEZEMBRO, 4));

        assertThat(resultados).filteredOn(Boolean::booleanValue).hasSize(4);
        assertThat(mensal.contarCorrecoes(aluno, DEZEMBRO)).isEqualTo(4);
    }

    /** Solta todas as threads juntas num CountDownLatch, para as reservas disputarem a mesma linha. */
    private static List<Boolean> disputarAoMesmoTempo(int threads, Callable<Boolean> reserva) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch largada = new CountDownLatch(1);
        try {
            List<Future<Boolean>> futuros = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futuros.add(executor.submit(() -> {
                    largada.await();
                    return reserva.call();
                }));
            }
            largada.countDown();
            List<Boolean> resultados = new ArrayList<>();
            for (Future<Boolean> futuro : futuros) {
                resultados.add(futuro.get(30, TimeUnit.SECONDS));
            }
            return resultados;
        } finally {
            executor.shutdownNow();
        }
    }
}
