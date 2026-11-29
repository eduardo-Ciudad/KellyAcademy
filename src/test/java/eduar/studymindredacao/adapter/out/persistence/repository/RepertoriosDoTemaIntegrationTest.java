package eduar.studymindredacao.adapter.out.persistence.repository;

import eduar.studymindredacao.domain.model.FiltroRepertorio;
import eduar.studymindredacao.domain.model.FiltroRepertoriosDoTema;
import eduar.studymindredacao.domain.model.Pagina;
import eduar.studymindredacao.domain.model.ProblemaSocial;
import eduar.studymindredacao.domain.model.Repertorio;
import eduar.studymindredacao.domain.port.MacroeixoRepositoryPort;
import eduar.studymindredacao.domain.port.RepertorioRepositoryPort;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integração com o Postgres real (Flyway até a V27): repertórios e problemas de um tema pela tema_problemas.
 * Só lê o seed. Os temas são buscados pelo título, porque os UUIDs mudam de um banco para outro.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({RepertorioRepositoryAdapter.class, MacroeixoRepositoryAdapter.class})
class RepertoriosDoTemaIntegrationTest {
    private static final String ENVELHECIMENTO = "Perspectivas acerca do envelhecimento na sociedade brasileira";
    private static final String DOENCAS_MENTAIS = "O estigma associado às doenças mentais na sociedade brasileira";

    @Autowired
    private RepertorioRepositoryPort repertorios;

    @Autowired
    private MacroeixoRepositoryPort taxonomia;

    @Autowired
    private EntityManager entityManager;

    @Test
    void problemasDoTemaVemNaOrdemDaV27() {
        var problemas = taxonomia.listarProblemasDoTema(tema(ENVELHECIMENTO));

        assertThat(problemas).extracting(ProblemaSocial::slug)
                .containsExactly("etarismo", "inclusao-pessoa-idosa", "cuidado-pessoa-idosa", "autonomia-pessoa-idosa");
        assertThat(problemas).allMatch(p -> p.macroeixoSlug().equals("envelhecimento"));
    }

    @Test
    void repertoriosDoProblemaPrincipalVemPrimeiro() {
        UUID temaId = tema(DOENCAS_MENTAIS);
        List<String> problemas = slugs(taxonomia.listarProblemasDoTema(temaId));

        var pagina = repertorios.buscarPorTema(new FiltroRepertoriosDoTema(temaId, 0, 50), false);

        assertThat(pagina.itens()).isNotEmpty();
        assertThat(slugs(pagina.itens().get(0).problemas())).contains("saude-mental");
        assertThat(pagina.itens().stream().map(r -> ordemNoTema(r, problemas)).toList()).isSorted();
    }

    @Test
    void trazExatamenteOsRepertoriosDosProblemasDoTemaSemRepetir() {
        UUID temaId = tema(DOENCAS_MENTAIS);
        Set<String> esperados = new HashSet<>();
        for (String problema : slugs(taxonomia.listarProblemasDoTema(temaId))) {
            var filtro = new FiltroRepertorio(null, problema, null, null, null, 0, FiltroRepertorio.TAMANHO_MAXIMO);
            esperados.addAll(codigos(repertorios.buscar(filtro).itens()));
        }

        var pagina = repertorios.buscarPorTema(new FiltroRepertoriosDoTema(temaId, 0, 50), false);

        assertThat(codigos(pagina.itens())).doesNotHaveDuplicates();
        assertThat(codigos(pagina.itens())).containsExactlyInAnyOrderElementsOf(esperados);
        assertThat(pagina.totalItens()).isEqualTo(esperados.size());
        assertThat(pagina.itens()).allMatch(Repertorio::ativo);
    }

    @Test
    void paginasJuntasBatemComOTotal() {
        UUID temaId = tema(DOENCAS_MENTAIS);
        List<String> todos = new ArrayList<>();
        Pagina<Repertorio> pagina;
        int numero = 0;
        do {
            pagina = repertorios.buscarPorTema(new FiltroRepertoriosDoTema(temaId, numero++, 3), false);
            todos.addAll(codigos(pagina.itens()));
        } while (pagina.temProxima());

        assertThat(todos).doesNotHaveDuplicates();
        assertThat((long) todos.size()).isEqualTo(pagina.totalItens());
        assertThat(todos).isEqualTo(codigos(
                repertorios.buscarPorTema(new FiltroRepertoriosDoTema(temaId, 0, 50), false).itens()));
    }

    @Test
    void gratisTrazNoMaximoUmPorProblemaDoTema() {
        UUID temaId = tema(ENVELHECIMENTO);
        int problemas = taxonomia.listarProblemasDoTema(temaId).size();

        var gratis = repertorios.buscarPorTema(new FiltroRepertoriosDoTema(temaId, 0, 50), true);
        var completo = repertorios.buscarPorTema(new FiltroRepertoriosDoTema(temaId, 0, 50), false);

        assertThat(gratis.itens()).isNotEmpty().hasSizeLessThanOrEqualTo(problemas);
        assertThat(gratis.itens()).allMatch(r -> repertorios.liberadoNoGratis(r.codigo()));
        assertThat(gratis.totalItens()).isEqualTo(gratis.itens().size());
        assertThat(codigos(completo.itens())).containsAll(codigos(gratis.itens()));
    }

    @Test
    void temaSemVinculoVemVazio() {
        UUID inexistente = UUID.fromString("00000000-0000-0000-0000-000000000000");

        var pagina = repertorios.buscarPorTema(FiltroRepertoriosDoTema.primeiraPagina(inexistente), false);

        assertThat(pagina.itens()).isEmpty();
        assertThat(pagina.totalItens()).isZero();
        assertThat(taxonomia.listarProblemasDoTema(inexistente)).isEmpty();
    }

    private UUID tema(String titulo) {
        return (UUID) entityManager.createNativeQuery(
                        "SELECT id FROM temas WHERE titulo = :titulo AND origem IN ('ENEM_OFICIAL', 'PREVISAO')")
                .setParameter("titulo", titulo)
                .getSingleResult();
    }

    private static int ordemNoTema(Repertorio repertorio, List<String> problemasDoTema) {
        return repertorio.problemas().stream()
                .mapToInt(p -> problemasDoTema.indexOf(p.slug()))
                .filter(i -> i >= 0)
                .min()
                .orElse(Integer.MAX_VALUE);
    }

    private static List<String> slugs(List<ProblemaSocial> problemas) {
        return problemas.stream().map(ProblemaSocial::slug).toList();
    }

    private static List<String> codigos(List<Repertorio> itens) {
        return itens.stream().map(Repertorio::codigo).toList();
    }
}
