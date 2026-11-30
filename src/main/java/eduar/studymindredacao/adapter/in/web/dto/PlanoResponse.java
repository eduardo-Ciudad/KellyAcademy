package eduar.studymindredacao.adapter.in.web.dto;

import eduar.studymindredacao.application.usecase.PlanoDoUsuario;
import eduar.studymindredacao.domain.model.Assinatura;
import eduar.studymindredacao.domain.model.LimiteDeUso;
import eduar.studymindredacao.domain.model.ConcessaoPro;
import eduar.studymindredacao.domain.model.enums.CicloAssinatura;
import eduar.studymindredacao.domain.model.enums.OrigemPlano;
import eduar.studymindredacao.domain.model.enums.Plano;
import eduar.studymindredacao.domain.model.enums.RecursoPro;

import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;

/**
 * Plano do aluno para o front travar e destravar telas (quem decide de verdade continua sendo o backend).
 * Não expõe ids do Stripe, o status cru da assinatura, nem quem concedeu o Pro manual ou o motivo.
 * {@code origem} é null no Grátis; {@code concessao} só vem quando o Pro é por concessão.
 */
public record PlanoResponse(
        String plano,
        Limites limites,
        List<String> recursos,
        AssinaturaResumo assinatura,
        OrigemPlano origem,
        ConcessaoResumo concessao
) {

    /** Limite de cada recurso com o período (DIA ou MES): Grátis por mês, Pro por dia. */
    public record Limites(Limite correcoes, Limite transcricoes) {
    }

    public record Limite(int quantidade, String periodo) {
        static Limite de(LimiteDeUso limite) {
            return new Limite(limite.quantidade(), limite.periodo().name());
        }
    }

    public record AssinaturaResumo(CicloAssinatura ciclo, OffsetDateTime periodoAtualFim,
                                   boolean cancelarNoFimDoPeriodo) {
        static AssinaturaResumo de(Assinatura assinatura) {
            if (assinatura == null) {
                return null;
            }
            return new AssinaturaResumo(assinatura.ciclo(), assinatura.periodoAtualFim(),
                    assinatura.cancelarNoFimDoPeriodo());
        }
    }

    public record ConcessaoResumo(OffsetDateTime fim) {
        static ConcessaoResumo de(ConcessaoPro concessao) {
            return concessao == null ? null : new ConcessaoResumo(concessao.fim());
        }
    }

    /** Os limites vêm prontos do ConsultarPlanoService, que conhece a regra do Pro anterior ao corte. */
    public static PlanoResponse de(PlanoDoUsuario detalhe, LimiteDeUso correcoes, LimiteDeUso transcricoes) {
        Plano plano = detalhe.plano();
        var limites = new Limites(Limite.de(correcoes), Limite.de(transcricoes));
        List<String> recursos = Arrays.stream(RecursoPro.values())
                .filter(plano::libera)
                .map(Enum::name)
                .toList();
        return new PlanoResponse(
                plano.name(),
                limites,
                recursos,
                AssinaturaResumo.de(detalhe.assinaturaVigente()),
                detalhe.origem(),
                ConcessaoResumo.de(detalhe.concessaoVigente())
        );
    }
}
