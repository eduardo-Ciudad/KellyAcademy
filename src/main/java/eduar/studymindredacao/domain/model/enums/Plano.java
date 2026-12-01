package eduar.studymindredacao.domain.model.enums;

import eduar.studymindredacao.domain.model.LimiteDeUso;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;


public enum Plano {
    GRATIS(LimiteDeUso.porMes(4), LimiteDeUso.porMes(2), EnumSet.noneOf(RecursoPro.class)),
    PRO(LimiteDeUso.porDia(3), LimiteDeUso.porDia(3), EnumSet.allOf(RecursoPro.class));

    /**
     * Limite do Pro para assinaturas e concessões criadas antes da mudança de limites
     * (data de corte em app.planos.limites-novos-desde): continuam como estavam.
     */
    public static final LimiteDeUso LIMITE_PRO_ANTERIOR = LimiteDeUso.porDia(10);

    private final LimiteDeUso limiteCorrecao;
    private final LimiteDeUso limiteTranscricao;
    private final Set<RecursoPro> recursos;

    Plano(LimiteDeUso limiteCorrecao, LimiteDeUso limiteTranscricao, Set<RecursoPro> recursos) {
        this.limiteCorrecao = limiteCorrecao;
        this.limiteTranscricao = limiteTranscricao;
        this.recursos = Collections.unmodifiableSet(recursos);
    }

    /** Limite do plano para o recurso, com o período em que vale. A Júlia tem regra própria (PoliticaJulia). */
    public LimiteDeUso limite(RecursoIA recurso) {
        Objects.requireNonNull(recurso, "recurso é obrigatório");
        return switch (recurso) {
            case CORRECAO -> limiteCorrecao;
            case TRANSCRICAO -> limiteTranscricao;
            case JULIA -> throw new IllegalArgumentException("o limite da Júlia vem da PoliticaJulia");
        };
    }


    public boolean libera(RecursoPro recurso) {
        Objects.requireNonNull(recurso, "recurso é obrigatório");
        return recursos.contains(recurso);
    }
}
