package eduar.studymindredacao.domain.exception;

import eduar.studymindredacao.domain.model.enums.Periodo;
import eduar.studymindredacao.domain.model.enums.RecursoIA;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LimiteDiarioAtingidoExceptionTest {

    @Test
    void semPeriodoContinuaSendoDoDia() {
        var e = new LimiteDiarioAtingidoException(RecursoIA.CORRECAO, 3);

        assertThat(e.getPeriodo()).isEqualTo(Periodo.DIA);
        assertThat(e.getMessage()).isEqualTo("Limite diário de 3 correções atingido. Tente novamente amanhã.");
    }

    @Test
    void doMesFalaDoMesEDoDiaPrimeiro() {
        var e = new LimiteDiarioAtingidoException(RecursoIA.CORRECAO, 4, Periodo.MES);

        assertThat(e.getPeriodo()).isEqualTo(Periodo.MES);
        assertThat(e.getLimite()).isEqualTo(4);
        assertThat(e.getRecurso()).isEqualTo(RecursoIA.CORRECAO);
        assertThat(e.getMessage()).isEqualTo("Você usou suas 4 correções deste mês. Novas liberam no dia 1º.");
    }

    @Test
    void transcricaoDoMesUsaORotuloDoRecurso() {
        var e = new LimiteDiarioAtingidoException(RecursoIA.TRANSCRICAO, 2, Periodo.MES);

        assertThat(e.getMessage()).contains("2 transcrições deste mês");
    }

    @Test
    void exigeRecursoEPeriodo() {
        assertThatThrownBy(() -> new LimiteDiarioAtingidoException(null, 4, Periodo.MES))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new LimiteDiarioAtingidoException(RecursoIA.CORRECAO, 4, null))
                .isInstanceOf(NullPointerException.class);
    }
}
