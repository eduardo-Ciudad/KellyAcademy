package eduar.studymindredacao.adapter.in.web.dto;

import eduar.studymindredacao.application.usecase.RepertoriosDoTema;

import java.util.List;

/**
 * Repertórios sugeridos para um tema. problemas vem do principal para o último (o front mostra como chips
 * que levam ao filtro ?problema=); repertorios é a mesma página da listagem geral, com o limitadoAoPlano.
 */
public record RepertoriosDoTemaResponse(List<ProblemaSocialResponse> problemas, RepertorioPaginaResponse repertorios) {
    public static RepertoriosDoTemaResponse de(RepertoriosDoTema resultado) {
        return new RepertoriosDoTemaResponse(
                resultado.problemas().stream().map(ProblemaSocialResponse::de).toList(),
                RepertorioPaginaResponse.de(resultado.listagem())
        );
    }
}
