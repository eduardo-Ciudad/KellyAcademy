package eduar.studymindredacao.domain.exception;

import eduar.studymindredacao.domain.model.enums.Periodo;
import eduar.studymindredacao.domain.model.enums.RecursoIA;

import java.util.Objects;

/**
 * O aluno usou todas as vagas de um recurso de IA no período do limite: no dia (Pro, Júlia) ou no mês (Grátis).
 * O nome ainda diz "diário" por compatibilidade; vira LimiteAtingidoException na limpeza dos limites.
 */
public class LimiteDiarioAtingidoException extends RuntimeException {
    private final RecursoIA recurso;
    private final int limite;
    private final Periodo periodo;

    public LimiteDiarioAtingidoException(RecursoIA recurso, int limite) {
        this(recurso, limite, Periodo.DIA);
    }

    public LimiteDiarioAtingidoException(RecursoIA recurso, int limite, Periodo periodo) {
        super(mensagem(recurso, limite, periodo));
        this.recurso = recurso;
        this.limite = limite;
        this.periodo = periodo;
    }

    private static String mensagem(RecursoIA recurso, int limite, Periodo periodo) {
        Objects.requireNonNull(recurso, "recurso é obrigatório");
        Objects.requireNonNull(periodo, "periodo é obrigatório");
        return switch (periodo) {
            case DIA -> "Limite diário de " + limite + " " + recurso.rotuloPlural()
                    + " atingido. Tente novamente amanhã.";
            case MES -> "Você usou suas " + limite + " " + recurso.rotuloPlural()
                    + " deste mês. Novas liberam no dia 1º.";
        };
    }

    public RecursoIA getRecurso() {
        return recurso;
    }

    public int getLimite() {
        return limite;
    }

    public Periodo getPeriodo() {
        return periodo;
    }
}
