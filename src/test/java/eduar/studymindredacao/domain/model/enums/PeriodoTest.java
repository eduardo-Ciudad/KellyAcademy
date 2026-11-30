package eduar.studymindredacao.domain.model.enums;

import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PeriodoTest {
    private static final ZoneId SAO_PAULO = ZoneId.of("America/Sao_Paulo");

    private static OffsetDateTime sp(String dataHora) {
        return OffsetDateTime.parse(dataHora + "-03:00");
    }

    @Test
    void diaRenovaNaProximaMeiaNoite() {
        assertThat(Periodo.DIA.renovaEm(sp("2026-11-30T15:10:00"), SAO_PAULO))
                .isEqualTo(sp("2026-12-01T00:00:00"));
    }

    @Test
    void diaPertoDaMeiaNoiteRenovaNoDiaSeguinte() {
        assertThat(Periodo.DIA.renovaEm(sp("2026-11-30T23:59:59"), SAO_PAULO))
                .isEqualTo(sp("2026-12-01T00:00:00"));
    }

    @Test
    void diaNaMeiaNoiteEmPontoRenovaNaOutraMeiaNoite() {
        assertThat(Periodo.DIA.renovaEm(sp("2026-12-01T00:00:00"), SAO_PAULO))
                .isEqualTo(sp("2026-12-02T00:00:00"));
    }

    @Test
    void mesRenovaNoDiaPrimeiroDoMesSeguinte() {
        assertThat(Periodo.MES.renovaEm(sp("2026-11-30T15:10:00"), SAO_PAULO))
                .isEqualTo(sp("2026-12-01T00:00:00"));
    }

    @Test
    void mesDeDezembroViraOAno() {
        assertThat(Periodo.MES.renovaEm(sp("2026-12-15T10:00:00"), SAO_PAULO))
                .isEqualTo(sp("2027-01-01T00:00:00"));
    }

    @Test
    void mesNoDiaPrimeiroEmPontoRenovaNoMesSeguinte() {
        assertThat(Periodo.MES.renovaEm(sp("2026-12-01T00:00:00"), SAO_PAULO))
                .isEqualTo(sp("2027-01-01T00:00:00"));
    }

    @Test
    void usaOMesDoFusoInformadoENaoODoUtc() {
        OffsetDateTime noite30EmSaoPaulo = OffsetDateTime.parse("2026-12-01T02:00:00Z");

        assertThat(Periodo.MES.renovaEm(noite30EmSaoPaulo, SAO_PAULO)).isEqualTo(sp("2026-12-01T00:00:00"));
        assertThat(Periodo.DIA.renovaEm(noite30EmSaoPaulo, SAO_PAULO)).isEqualTo(sp("2026-12-01T00:00:00"));
    }

    @Test
    void exigeAgoraEFuso() {
        assertThatThrownBy(() -> Periodo.DIA.renovaEm(null, SAO_PAULO)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> Periodo.MES.renovaEm(sp("2026-11-30T15:10:00"), null))
                .isInstanceOf(NullPointerException.class);
    }
}
