package eduar.studymindredacao.domain.model;

import java.util.UUID;


public record FiltroRepertoriosDoTema(UUID temaId, int pagina, int tamanho) {

    public FiltroRepertoriosDoTema {
        Validacoes.requererNaoNulo(temaId, "temaId");
        if (pagina < 0) {
            throw new IllegalArgumentException("pagina não pode ser negativa");
        }
        if (tamanho < 1 || tamanho > FiltroRepertorio.TAMANHO_MAXIMO) {
            throw new IllegalArgumentException("tamanho deve estar entre 1 e " + FiltroRepertorio.TAMANHO_MAXIMO);
        }
    }

    public static FiltroRepertoriosDoTema primeiraPagina(UUID temaId) {
        return new FiltroRepertoriosDoTema(temaId, 0, FiltroRepertorio.TAMANHO_PADRAO);
    }
}
