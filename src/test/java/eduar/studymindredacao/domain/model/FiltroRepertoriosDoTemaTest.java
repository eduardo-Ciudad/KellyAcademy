package eduar.studymindredacao.domain.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FiltroRepertoriosDoTemaTest {
    private static final UUID TEMA = UUID.fromString("dfb761a2-360d-4586-97bb-6bf756b584ba");

    @Test
    void primeiraPaginaUsaTamanhoPadrao() {
        var filtro = FiltroRepertoriosDoTema.primeiraPagina(TEMA);

        assertThat(filtro.temaId()).isEqualTo(TEMA);
        assertThat(filtro.pagina()).isZero();
        assertThat(filtro.tamanho()).isEqualTo(FiltroRepertorio.TAMANHO_PADRAO);
    }

    @Test
    void guardaOsValoresInformados() {
        var filtro = new FiltroRepertoriosDoTema(TEMA, 3, 10);

        assertThat(filtro.pagina()).isEqualTo(3);
        assertThat(filtro.tamanho()).isEqualTo(10);
    }

    @Test
    void recusaTemaNulo() {
        assertThatThrownBy(() -> new FiltroRepertoriosDoTema(null, 0, 20))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("temaId");
    }

    @Test
    void recusaPaginaNegativa() {
        assertThatThrownBy(() -> new FiltroRepertoriosDoTema(TEMA, -1, 20))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("pagina");
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 51, -5})
    void recusaTamanhoForaDoIntervalo(int tamanho) {
        assertThatThrownBy(() -> new FiltroRepertoriosDoTema(TEMA, 0, tamanho))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("tamanho");
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 50})
    void aceitaTamanhoNosLimites(int tamanho) {
        assertThat(new FiltroRepertoriosDoTema(TEMA, 0, tamanho).tamanho()).isEqualTo(tamanho);
    }
}
