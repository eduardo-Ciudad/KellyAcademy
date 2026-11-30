package eduar.studymindredacao.domain.model;

import eduar.studymindredacao.domain.model.enums.Periodo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LimiteDeUsoTest {

    @Test
    void fabricasMontamQuantidadeEPeriodo() {
        assertThat(LimiteDeUso.porDia(3)).isEqualTo(new LimiteDeUso(3, Periodo.DIA));
        assertThat(LimiteDeUso.porMes(4)).isEqualTo(new LimiteDeUso(4, Periodo.MES));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void recusaQuantidadeQueNaoSejaPositiva(int quantidade) {
        assertThatThrownBy(() -> new LimiteDeUso(quantidade, Periodo.DIA))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("quantidade");
    }

    @Test
    void recusaPeriodoNulo() {
        assertThatThrownBy(() -> new LimiteDeUso(1, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("periodo");
    }
}
