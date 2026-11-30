package eduar.studymindredacao.domain.model;

import eduar.studymindredacao.domain.model.enums.Periodo;

import java.util.Objects;

/** Quantas vezes um recurso de IA pode ser usado e em que janela (ex.: 4 por mês, 3 por dia). */
public record LimiteDeUso(int quantidade, Periodo periodo) {
    public LimiteDeUso {
        if (quantidade <= 0) {
            throw new IllegalArgumentException("quantidade deve ser maior que zero");
        }
        Objects.requireNonNull(periodo, "periodo é obrigatório");
    }

    public static LimiteDeUso porDia(int quantidade) {
        return new LimiteDeUso(quantidade, Periodo.DIA);
    }

    public static LimiteDeUso porMes(int quantidade) {
        return new LimiteDeUso(quantidade, Periodo.MES);
    }
}
