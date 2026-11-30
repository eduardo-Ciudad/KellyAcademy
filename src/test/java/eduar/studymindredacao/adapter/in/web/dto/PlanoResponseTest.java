package eduar.studymindredacao.adapter.in.web.dto;

import eduar.studymindredacao.application.usecase.PlanoDoUsuario;
import eduar.studymindredacao.domain.model.Assinatura;
import eduar.studymindredacao.domain.model.ConcessaoPro;
import eduar.studymindredacao.domain.model.LimiteDeUso;
import eduar.studymindredacao.domain.model.enums.CicloAssinatura;
import eduar.studymindredacao.domain.model.enums.OrigemPlano;
import eduar.studymindredacao.domain.model.enums.StatusAssinatura;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PlanoResponseTest {
    private static final OffsetDateTime AGORA = OffsetDateTime.of(2026, 10, 26, 15, 0, 0, 0, ZoneOffset.UTC);
    private static final OffsetDateTime FIM = AGORA.plusYears(1);
    private static final PlanoResponse.Limites DO_PRO =
            new PlanoResponse.Limites(new PlanoResponse.Limite(3, "DIA"), new PlanoResponse.Limite(3, "DIA"));

    private static PlanoResponse pro(PlanoDoUsuario detalhe) {
        return PlanoResponse.de(detalhe, LimiteDeUso.porDia(3), LimiteDeUso.porDia(3));
    }

    @Test
    void gratisTemLimitesDoGratisNenhumRecursoESemAssinatura() {
        var resposta = PlanoResponse.de(PlanoDoUsuario.gratis(), LimiteDeUso.porMes(4), LimiteDeUso.porMes(2));

        assertThat(resposta.plano()).isEqualTo("GRATIS");
        assertThat(resposta.limites()).isEqualTo(
                new PlanoResponse.Limites(new PlanoResponse.Limite(4, "MES"), new PlanoResponse.Limite(2, "MES")));
        assertThat(resposta.recursos()).isEmpty();
        assertThat(resposta.assinatura()).isNull();
        assertThat(resposta.origem()).isNull();
        assertThat(resposta.concessao()).isNull();
    }

    @Test
    void proTemLimitesDoProTodosOsRecursosEAAssinaturaResumida() {
        var assinatura = Assinatura.nova(UUID.randomUUID(), "sub_123", CicloAssinatura.ANUAL,
                StatusAssinatura.ACTIVE, FIM, true, AGORA);

        var resposta = pro(PlanoDoUsuario.pro(assinatura));

        assertThat(resposta.plano()).isEqualTo("PRO");
        assertThat(resposta.limites()).isEqualTo(DO_PRO);
        assertThat(resposta.recursos()).containsExactly("JULIA", "TEMAS_POSSIVEIS", "REPERTORIO_COMPLETO");
        assertThat(resposta.assinatura())
                .isEqualTo(new PlanoResponse.AssinaturaResumo(CicloAssinatura.ANUAL, FIM, true));
        assertThat(resposta.origem()).isEqualTo(OrigemPlano.ASSINATURA);
        assertThat(resposta.concessao()).isNull();
    }

    @Test
    void proPorConcessaoTemOsRecursosDoProSemAssinaturaEComOFimDaConcessao() {
        var concessao = ConcessaoPro.conceder(UUID.randomUUID(), UUID.randomUUID(), "Testador do piloto", 30,
                AGORA, ZoneId.of("America/Sao_Paulo"));

        var resposta = pro(PlanoDoUsuario.proPorConcessao(concessao));

        assertThat(resposta.plano()).isEqualTo("PRO");
        assertThat(resposta.limites()).isEqualTo(DO_PRO);
        assertThat(resposta.recursos()).containsExactly("JULIA", "TEMAS_POSSIVEIS", "REPERTORIO_COMPLETO");
        assertThat(resposta.assinatura()).isNull();
        assertThat(resposta.origem()).isEqualTo(OrigemPlano.CONCESSAO);
        assertThat(resposta.concessao()).isEqualTo(new PlanoResponse.ConcessaoResumo(concessao.fim()));
    }

    @Test
    void naoExpoeIdsDoStripeNemStatusCru() {
        assertThat(PlanoResponse.class.getRecordComponents())
                .extracting(c -> c.getName())
                .containsExactly("plano", "limites", "recursos", "assinatura", "origem", "concessao");
        assertThat(PlanoResponse.AssinaturaResumo.class.getRecordComponents())
                .extracting(c -> c.getName())
                .containsExactly("ciclo", "periodoAtualFim", "cancelarNoFimDoPeriodo");
        // da concessão o aluno só vê até quando vale: nem quem concedeu, nem o motivo
        assertThat(PlanoResponse.ConcessaoResumo.class.getRecordComponents())
                .extracting(c -> c.getName())
                .containsExactly("fim");
    }

    @Test
    void limitesRepassamQuantidadeEPeriodoRecebidos() {
        var resposta = pro(PlanoDoUsuario.proPorConcessao(ConcessaoPro.conceder(UUID.randomUUID(), UUID.randomUUID(),
                "Testador do piloto", 30, AGORA, ZoneId.of("America/Sao_Paulo"))));
        var anterior = PlanoResponse.de(PlanoDoUsuario.gratis(), LimiteDeUso.porDia(10), LimiteDeUso.porDia(10));

        assertThat(resposta.limites().correcoes()).isEqualTo(new PlanoResponse.Limite(3, "DIA"));
        assertThat(anterior.limites().transcricoes()).isEqualTo(new PlanoResponse.Limite(10, "DIA"));
    }
}
