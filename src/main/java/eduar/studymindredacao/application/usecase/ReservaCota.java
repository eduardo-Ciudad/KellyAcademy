package eduar.studymindredacao.application.usecase;

import eduar.studymindredacao.domain.model.enums.RecursoIA;
import eduar.studymindredacao.domain.port.UsoIADiarioRepositoryPort;
import eduar.studymindredacao.domain.port.UsoIAGlobalRepositoryPort;
import eduar.studymindredacao.domain.port.UsoIAMensalRepositoryPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Vagas reservadas para uma chamada de IA: a do dia do aluno, a global do dia e, nos limites por mês,
 * a do mês do aluno. liberar() devolve todas, uma vez só.
 */
public final class ReservaCota {
    private static final Logger log = LoggerFactory.getLogger(ReservaCota.class);

    private final UUID usuarioId;
    private final RecursoIA recurso;
    private final LocalDate dia;
    private final UsoIADiarioRepositoryPort usoAluno;
    private final UsoIAGlobalRepositoryPort usoGlobal;
    private final UsoIAMensalRepositoryPort usoMensal;
    private final AtomicBoolean liberada = new AtomicBoolean(false);

    /** Reserva de limite por dia: sem vaga mensal. */
    ReservaCota(UUID usuarioId, RecursoIA recurso, LocalDate dia,
                UsoIADiarioRepositoryPort usoAluno, UsoIAGlobalRepositoryPort usoGlobal) {
        this(usuarioId, recurso, dia, usoAluno, usoGlobal, null);
    }

    /** usoMensal != null: a reserva também ocupou uma vaga no mês do dia. */
    ReservaCota(UUID usuarioId, RecursoIA recurso, LocalDate dia,
                UsoIADiarioRepositoryPort usoAluno, UsoIAGlobalRepositoryPort usoGlobal,
                UsoIAMensalRepositoryPort usoMensal) {
        this.usuarioId = usuarioId;
        this.recurso = recurso;
        this.dia = dia;
        this.usoAluno = usoAluno;
        this.usoGlobal = usoGlobal;
        this.usoMensal = usoMensal;
    }

    /** Devolve todas as vagas. Só a primeira chamada tem efeito; as seguintes não fazem nada. */
    public void liberar() {
        if (!liberada.compareAndSet(false, true)) {
            return;
        }
        try {
            ReservadorCotaIA.liberarDoAluno(usoAluno, recurso, usuarioId, dia);
        } catch (RuntimeException e) {
            log.warn("Não foi possível devolver a vaga do aluno ({} em {}): {}",
                    recurso, dia, LogSeguro.limpar(e.getMessage()));
        }
        if (usoMensal != null) {
            try {
                ReservadorCotaIA.liberarDoMes(usoMensal, recurso, usuarioId, YearMonth.from(dia));
            } catch (RuntimeException e) {
                log.warn("Não foi possível devolver a vaga do mês ({} em {}): {}",
                        recurso, YearMonth.from(dia), LogSeguro.limpar(e.getMessage()));
            }
        }
        try {
            usoGlobal.liberar(recurso, dia);
        } catch (RuntimeException e) {
            log.warn("Não foi possível devolver a vaga global ({} em {}): {}",
                    recurso, dia, LogSeguro.limpar(e.getMessage()));
        }
    }

    public RecursoIA recurso() {
        return recurso;
    }

    public LocalDate dia() {
        return dia;
    }

    /** Se a reserva ocupou também uma vaga no mês (limite mensal). */
    public boolean mensal() {
        return usoMensal != null;
    }
}
