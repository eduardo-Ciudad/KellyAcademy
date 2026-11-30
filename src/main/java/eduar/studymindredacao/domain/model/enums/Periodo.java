package eduar.studymindredacao.domain.model.enums;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Objects;

/** Janela em que um limite de uso vale. Os dois renovam à meia-noite do fuso da aplicação. */
public enum Periodo {
    /** Renova na próxima meia-noite. */
    DIA,
    /** Renova à meia-noite do dia 1º do mês seguinte. */
    MES;

    /** Próximo instante em que o contador deste período volta a zero, a partir de agora, no fuso informado. */
    public OffsetDateTime renovaEm(OffsetDateTime agora, ZoneId fuso) {
        Objects.requireNonNull(agora, "agora é obrigatório");
        Objects.requireNonNull(fuso, "fuso é obrigatório");
        ZonedDateTime local = agora.atZoneSameInstant(fuso);
        var proximoInicio = switch (this) {
            case DIA -> local.toLocalDate().plusDays(1);
            case MES -> local.toLocalDate().withDayOfMonth(1).plusMonths(1);
        };
        return proximoInicio.atStartOfDay(fuso).toOffsetDateTime();
    }
}
