package eduar.studymindredacao.application.usecase;

import eduar.studymindredacao.domain.exception.TemaNaoEncontradoException;
import eduar.studymindredacao.domain.model.FiltroRepertoriosDoTema;
import eduar.studymindredacao.domain.model.ProblemaSocial;
import eduar.studymindredacao.domain.model.Tema;
import eduar.studymindredacao.domain.model.enums.OrigemTema;
import eduar.studymindredacao.domain.model.enums.TipoEntidade;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static eduar.studymindredacao.application.usecase.Repertorios.EVASAO_ESCOLAR;
import static eduar.studymindredacao.application.usecase.Repertorios.SAUDE_MENTAL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ListarRepertoriosDoTemaServiceTest {
    private static final ProblemaSocial MORADIA = new ProblemaSocial(null, "moradia", "Moradia", "cidades-clima");

    private final TemaRepositoryEmMemoria temas = new TemaRepositoryEmMemoria();
    private final RepertorioRepositoryEmMemoria repertorios = new RepertorioRepositoryEmMemoria();
    private final MacroeixoRepositoryEmMemoria taxonomia = new MacroeixoRepositoryEmMemoria();
    private final ListarRepertoriosDoTemaService doPro =
            new ListarRepertoriosDoTemaService(temas, repertorios, taxonomia, PlanosDeTeste.pro());
    private final ListarRepertoriosDoTemaService doGratis =
            new ListarRepertoriosDoTemaService(temas, repertorios, taxonomia, PlanosDeTeste.gratis());
    private final UUID aluno = UUID.randomUUID();
    private Tema tema;

    @BeforeEach
    void prepararTemaComDoisProblemas() {
        tema = temas.salvar(new Tema(null, "O estigma associado às doenças mentais", null,
                OrigemTema.ENEM_OFICIAL, (short) 2020, true, null));
        taxonomia.salvar(SAUDE_MENTAL);
        taxonomia.salvar(EVASAO_ESCOLAR);
        taxonomia.vincularTema(tema.id(), "saude-mental", "evasao-escolar");
        repertorios.vincularTema(tema.id(), "saude-mental", "evasao-escolar");

        repertorios.salvar(Repertorios.ativo("REP-040", "Anísio Teixeira", TipoEntidade.PERSON, EVASAO_ESCOLAR));
        repertorios.salvar(Repertorios.ativo("REP-031", "Durkheim", TipoEntidade.PERSON, SAUDE_MENTAL));
        repertorios.salvar(Repertorios.ativo("REP-030", "Goffman", TipoEntidade.PERSON, SAUDE_MENTAL));
        repertorios.salvar(Repertorios.ativo("REP-050", "Fora do tema", TipoEntidade.PERSON, MORADIA));
    }

    @Test
    void proVeTodosOsRepertoriosDoTemaDoProblemaPrincipalParaOUltimo() {
        var resultado = doPro.listar(aluno, FiltroRepertoriosDoTema.primeiraPagina(tema.id()));

        assertThat(resultado.listagem().limitadoAoPlano()).isFalse();
        assertThat(repertorios.ultimoSomenteGratis()).isFalse();
        assertThat(resultado.listagem().pagina().itens()).extracting(r -> r.codigo())
                .containsExactly("REP-031", "REP-030", "REP-040");
    }

    @Test
    void problemasVemNaOrdemDoTema() {
        var resultado = doPro.listar(aluno, FiltroRepertoriosDoTema.primeiraPagina(tema.id()));

        assertThat(resultado.problemas()).extracting(ProblemaSocial::slug)
                .containsExactly("saude-mental", "evasao-escolar");
    }

    @Test
    void gratisVeUmPorProblemaComAFlagLigada() {
        var resultado = doGratis.listar(aluno, FiltroRepertoriosDoTema.primeiraPagina(tema.id()));

        assertThat(resultado.listagem().limitadoAoPlano()).isTrue();
        assertThat(repertorios.ultimoSomenteGratis()).isTrue();
        assertThat(resultado.listagem().pagina().itens()).extracting(r -> r.codigo())
                .containsExactly("REP-030", "REP-040");
        assertThat(resultado.problemas()).hasSize(2);
    }

    @Test
    void repassaOFiltroParaAPorta() {
        var filtro = new FiltroRepertoriosDoTema(tema.id(), 1, 2);

        var resultado = doPro.listar(aluno, filtro);

        assertThat(repertorios.ultimoFiltroDoTema()).isSameAs(filtro);
        assertThat(resultado.listagem().pagina().itens()).extracting(r -> r.codigo()).containsExactly("REP-040");
        assertThat(resultado.listagem().pagina().totalItens()).isEqualTo(3);
    }

    @Test
    void temaInativoContinuaTrazendoSugestoes() {
        var inativo = temas.salvar(new Tema(null, "Tema desativado do banco", null,
                OrigemTema.AUTORAL, null, false, null));
        taxonomia.vincularTema(inativo.id(), "saude-mental");
        repertorios.vincularTema(inativo.id(), "saude-mental");

        var resultado = doPro.listar(aluno, FiltroRepertoriosDoTema.primeiraPagina(inativo.id()));

        assertThat(resultado.listagem().pagina().totalItens()).isEqualTo(2);
    }

    @Test
    void personalizadoDoProprioAlunoVemVazioSemErro() {
        var proprio = temas.salvar(Tema.personalizado("Um tema escrito pelo próprio aluno", aluno));

        var resultado = doPro.listar(aluno, FiltroRepertoriosDoTema.primeiraPagina(proprio.id()));

        assertThat(resultado.problemas()).isEmpty();
        assertThat(resultado.listagem().pagina().itens()).isEmpty();
        assertThat(resultado.listagem().pagina().totalItens()).isZero();
    }

    @Test
    void personalizadoDeOutroAlunoDa404() {
        var deOutro = temas.salvar(Tema.personalizado("Um tema escrito por outro aluno", UUID.randomUUID()));

        assertThatThrownBy(() -> doPro.listar(aluno, FiltroRepertoriosDoTema.primeiraPagina(deOutro.id())))
                .isInstanceOf(TemaNaoEncontradoException.class);
        assertThat(repertorios.ultimoFiltroDoTema()).isNull();
    }

    @Test
    void temaInexistenteDa404() {
        UUID inexistente = UUID.randomUUID();

        assertThatThrownBy(() -> doPro.listar(aluno, FiltroRepertoriosDoTema.primeiraPagina(inexistente)))
                .isInstanceOf(TemaNaoEncontradoException.class)
                .hasMessageContaining(inexistente.toString());
        assertThat(repertorios.ultimoFiltroDoTema()).isNull();
    }
}
