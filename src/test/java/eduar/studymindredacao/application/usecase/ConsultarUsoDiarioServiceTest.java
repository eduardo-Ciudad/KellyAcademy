package eduar.studymindredacao.application.usecase;

import eduar.studymindredacao.domain.model.LimiteDeUso;
import eduar.studymindredacao.domain.model.enums.Periodo;
import eduar.studymindredacao.domain.model.enums.Plano;
import eduar.studymindredacao.domain.model.enums.RecursoIA;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ConsultarUsoDiarioServiceTest {
    private static final int LIMITE = 3;
    private static final int LIMITE_TRANSCRICOES = 2;
    // 01:30 UTC do dia 29 = 22:30 do dia 28 em São Paulo
    private static final Clock RELOGIO = Clock.fixed(Instant.parse("2026-09-29T01:30:00Z"), ZoneId.of("America/Sao_Paulo"));
    private static final LocalDate HOJE_EM_SP = LocalDate.of(2026, 9, 28);
    private static final YearMonth MES_EM_SP = YearMonth.of(2026, 9);

    private final UUID alunoId = UUID.randomUUID();
    private final UsoIADiarioEmMemoria uso = new UsoIADiarioEmMemoria();
    private final UsoIAMensalEmMemoria mensal = new UsoIAMensalEmMemoria();
    private final ConsultarPlanoService planos = mock(ConsultarPlanoService.class);

    {
        // Limite por dia genérico para os testes de contagem; os do plano ficam no fim
        limites(LimiteDeUso.porDia(LIMITE), LimiteDeUso.porDia(LIMITE_TRANSCRICOES));
    }

    private final ConsultarUsoDiarioService service = new ConsultarUsoDiarioService(uso, mensal, planos, RELOGIO);

    private void limites(LimiteDeUso correcoes, LimiteDeUso transcricoes) {
        when(planos.limite(any(UUID.class), eq(RecursoIA.CORRECAO))).thenReturn(correcoes);
        when(planos.limite(any(UUID.class), eq(RecursoIA.TRANSCRICAO))).thenReturn(transcricoes);
    }

    private void doPlano(Plano plano) {
        limites(plano.limite(RecursoIA.CORRECAO), plano.limite(RecursoIA.TRANSCRICAO));
    }

    @Test
    void semUsoNoDia_retornaLimiteInteiro() {
        var resultado = service.consultar(alunoId);

        assertThat(resultado.usadas()).isZero();
        assertThat(resultado.limite()).isEqualTo(LIMITE);
        assertThat(resultado.restantes()).isEqualTo(LIMITE);
        assertThat(resultado.periodo()).isEqualTo(Periodo.DIA);
    }

    @Test
    void contaAsVagasReservadasNoDiaDeSaoPaulo() {
        uso.reservarCorrecao(alunoId, HOJE_EM_SP, LIMITE);
        uso.reservarCorrecao(alunoId, HOJE_EM_SP, LIMITE);
        // uso do dia seguinte em UTC não pode entrar na conta
        uso.reservarCorrecao(alunoId, HOJE_EM_SP.plusDays(1), LIMITE);

        var resultado = service.consultar(alunoId);

        assertThat(resultado.usadas()).isEqualTo(2);
        assertThat(resultado.restantes()).isEqualTo(1);
    }

    @Test
    void restantesNuncaFicaNegativo_seOLimiteCairNoMesmoDia() {
        for (int i = 0; i < 4; i++) {
            uso.reservarCorrecao(alunoId, HOJE_EM_SP, 10);
        }

        var resultado = service.consultar(alunoId);

        assertThat(resultado.usadas()).isEqualTo(4);
        assertThat(resultado.limite()).isEqualTo(LIMITE);
        assertThat(resultado.restantes()).isZero();
    }

    @Test
    void saldoDeTranscricoesUsaContadorELimitePropriosSemMisturarComCorrecoes() {
        uso.reservarCorrecao(alunoId, HOJE_EM_SP, LIMITE);
        uso.reservarTranscricao(alunoId, HOJE_EM_SP, LIMITE_TRANSCRICOES);

        var transcricoes = service.consultarTranscricoes(alunoId);
        var correcoes = service.consultar(alunoId);

        assertThat(transcricoes.usadas()).isEqualTo(1);
        assertThat(transcricoes.limite()).isEqualTo(LIMITE_TRANSCRICOES);
        assertThat(transcricoes.restantes()).isEqualTo(1);
        assertThat(correcoes.usadas()).isEqualTo(1);
        assertThat(correcoes.restantes()).isEqualTo(LIMITE - 1);
    }

    @Test
    void renovaNaMeiaNoiteDeSaoPaulo() {
        var resultado = service.consultar(alunoId);

        assertThat(resultado.renovaEm())
                .isEqualTo(OffsetDateTime.of(2026, 9, 29, 0, 0, 0, 0, ZoneOffset.ofHours(-3)));
    }

    // ---------- limite por plano ----------

    @Test
    void gratisMostraQuatroCorrecoesEDuasTranscricoesPorMes() {
        doPlano(Plano.GRATIS);

        var correcoes = service.consultar(alunoId);
        var transcricoes = service.consultarTranscricoes(alunoId);

        assertThat(correcoes.limite()).isEqualTo(4);
        assertThat(correcoes.periodo()).isEqualTo(Periodo.MES);
        assertThat(transcricoes.limite()).isEqualTo(2);
        assertThat(transcricoes.periodo()).isEqualTo(Periodo.MES);
    }

    @Test
    void gratisContaOMesInteiroERenovaNoDiaPrimeiro() {
        doPlano(Plano.GRATIS);
        mensal.reservarCorrecao(alunoId, MES_EM_SP, 4);
        // o contador do dia não entra na conta do Grátis
        uso.reservarCorrecao(alunoId, HOJE_EM_SP, 10);
        uso.reservarCorrecao(alunoId, HOJE_EM_SP, 10);

        var resultado = service.consultar(alunoId);

        assertThat(resultado.usadas()).isEqualTo(1);
        assertThat(resultado.restantes()).isEqualTo(3);
        assertThat(resultado.renovaEm())
                .isEqualTo(OffsetDateTime.of(2026, 10, 1, 0, 0, 0, 0, ZoneOffset.ofHours(-3)));
    }

    @Test
    void gratisNaoContaOMesSeguinteEmUtc() {
        doPlano(Plano.GRATIS);
        // 22:30 de 28/09 em São Paulo: mesmo que em UTC já seja dia 29, o mês é setembro
        mensal.reservarTranscricao(alunoId, MES_EM_SP.plusMonths(1), 2);

        assertThat(service.consultarTranscricoes(alunoId).usadas()).isZero();
    }

    @Test
    void proMostraTresPorDiaERenovaNaMeiaNoite() {
        doPlano(Plano.PRO);
        uso.reservarCorrecao(alunoId, HOJE_EM_SP, 3);

        var resultado = service.consultar(alunoId);

        assertThat(resultado.limite()).isEqualTo(3);
        assertThat(resultado.restantes()).isEqualTo(2);
        assertThat(resultado.periodo()).isEqualTo(Periodo.DIA);
        assertThat(resultado.renovaEm())
                .isEqualTo(OffsetDateTime.of(2026, 9, 29, 0, 0, 0, 0, ZoneOffset.ofHours(-3)));
    }

    @Test
    void proAnteriorAoCorteMostraDezPorDia() {
        limites(Plano.LIMITE_PRO_ANTERIOR, Plano.LIMITE_PRO_ANTERIOR);
        for (int i = 0; i < 4; i++) {
            uso.reservarCorrecao(alunoId, HOJE_EM_SP, 10);
        }

        var resultado = service.consultar(alunoId);

        assertThat(resultado.limite()).isEqualTo(10);
        assertThat(resultado.restantes()).isEqualTo(6);
    }
}
