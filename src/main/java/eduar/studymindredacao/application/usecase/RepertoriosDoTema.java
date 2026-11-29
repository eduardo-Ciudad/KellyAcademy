package eduar.studymindredacao.application.usecase;

import eduar.studymindredacao.domain.model.ProblemaSocial;

import java.util.List;
import java.util.Objects;

/**
 * Repertórios sugeridos para um tema: os problemas sociais ligados a ele (do principal para o último)
 * e a página de repertórios desses problemas, com o corte do plano.
 * Tema sem vínculo (ex.: personalizado): problemas vazios e página vazia.
 */
public record RepertoriosDoTema(List<ProblemaSocial> problemas, ListagemRepertorios listagem) {
    public RepertoriosDoTema {
        problemas = List.copyOf(Objects.requireNonNull(problemas, "problemas é obrigatório"));
        Objects.requireNonNull(listagem, "listagem é obrigatória");
    }
}
