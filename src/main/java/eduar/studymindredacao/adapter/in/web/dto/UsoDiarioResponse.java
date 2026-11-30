package eduar.studymindredacao.adapter.in.web.dto;

import eduar.studymindredacao.application.usecase.UsoDiario;

import java.time.OffsetDateTime;

/** periodo: DIA (renova à meia-noite) ou MES (renova no dia 1º); o front usa para o texto do saldo. */
public record UsoDiarioResponse(int usadas, int limite, int restantes, OffsetDateTime renovaEm, String periodo) {
    public static UsoDiarioResponse de(UsoDiario uso) {
        return new UsoDiarioResponse(uso.usadas(), uso.limite(), uso.restantes(), uso.renovaEm(), uso.periodo().name());
    }
}
