package eduar.studymindredacao.domain.model.enums;

import eduar.studymindredacao.domain.model.LimiteDeUso;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlanoTest {

    @ParameterizedTest
    @EnumSource(RecursoPro.class)
    void gratisNaoLiberaNenhumRecursoPro(RecursoPro recurso) {
        assertThat(Plano.GRATIS.libera(recurso)).isFalse();
    }

    @ParameterizedTest
    @EnumSource(RecursoPro.class)
    void proLiberaTodosOsRecursos(RecursoPro recurso) {
        assertThat(Plano.PRO.libera(recurso)).isTrue();
    }

    @Test
    void liberaExigeRecurso() {
        assertThatThrownBy(() -> Plano.PRO.libera(null)).isInstanceOf(NullPointerException.class);
    }

    // ---------- limites ----------

    @Test
    void gratisTemQuatroCorrecoesEDuasTranscricoesPorMes() {
        assertThat(Plano.GRATIS.limite(RecursoIA.CORRECAO)).isEqualTo(LimiteDeUso.porMes(4));
        assertThat(Plano.GRATIS.limite(RecursoIA.TRANSCRICAO)).isEqualTo(LimiteDeUso.porMes(2));
    }

    @Test
    void proTemTresCorrecoesETresTranscricoesPorDia() {
        assertThat(Plano.PRO.limite(RecursoIA.CORRECAO)).isEqualTo(LimiteDeUso.porDia(3));
        assertThat(Plano.PRO.limite(RecursoIA.TRANSCRICAO)).isEqualTo(LimiteDeUso.porDia(3));
    }

    @Test
    void proNuncaTemMenosVagasPorDiaQueOGratis() {
        for (RecursoIA recurso : new RecursoIA[]{RecursoIA.CORRECAO, RecursoIA.TRANSCRICAO}) {
            // O Grátis é por mês e o Pro por dia: no menor mês, o Pro cobre pelo menos o mês inteiro do Grátis
            assertThat(Plano.PRO.limite(recurso).quantidade() * 28)
                    .as(recurso.name())
                    .isGreaterThanOrEqualTo(Plano.GRATIS.limite(recurso).quantidade());
        }
    }

    @Test
    void proAnteriorAoCorteContinuaComDezPorDia() {
        assertThat(Plano.LIMITE_PRO_ANTERIOR).isEqualTo(LimiteDeUso.porDia(10));
    }

    @ParameterizedTest
    @EnumSource(Plano.class)
    void limiteDaJuliaNaoVemDoPlano(Plano plano) {
        assertThatThrownBy(() -> plano.limite(RecursoIA.JULIA))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @EnumSource(Plano.class)
    void limiteExigeRecurso(Plano plano) {
        assertThatThrownBy(() -> plano.limite(null)).isInstanceOf(NullPointerException.class);
    }
}
