package eduar.studymindredacao.application.usecase;

import eduar.studymindredacao.domain.exception.LimiteDiarioAtingidoException;
import eduar.studymindredacao.domain.exception.LimiteGlobalAtingidoException;
import eduar.studymindredacao.domain.model.LimiteDeUso;
import eduar.studymindredacao.domain.model.enums.Periodo;
import eduar.studymindredacao.domain.model.enums.RecursoIA;
import eduar.studymindredacao.domain.port.UsoIADiarioRepositoryPort;
import eduar.studymindredacao.domain.port.UsoIAGlobalRepositoryPort;
import eduar.studymindredacao.domain.port.UsoIAMensalRepositoryPort;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Objects;
import java.util.UUID;

/**
 * Reserva as vagas de uma chamada de IA antes de chamá-la. Limite por dia: vaga global + vaga do dia do aluno.
 * Limite por mês (Grátis): vaga global + vaga do mês do aluno + uma linha no dia sem limite, só para o registro
 * de tokens e as estatísticas do painel, que leem a uso_ia_diario.
 */
@Component
public class ReservadorCotaIA {
    /** A linha do dia no limite mensal só registra uso: não pode ser ela a recusar. */
    static final int SEM_LIMITE_NO_DIA = Integer.MAX_VALUE;

    private final UsoIAGlobalRepositoryPort usoGlobal;
    private final UsoIADiarioRepositoryPort usoAluno;
    private final UsoIAMensalRepositoryPort usoMensal;

    public ReservadorCotaIA(UsoIAGlobalRepositoryPort usoGlobal, UsoIADiarioRepositoryPort usoAluno,
                            UsoIAMensalRepositoryPort usoMensal) {
        this.usoGlobal = usoGlobal;
        this.usoAluno = usoAluno;
        this.usoMensal = usoMensal;
    }

    /**
     * Limite por dia (Júlia e os casos de uso que ainda passam um número).
     * @throws LimiteGlobalAtingidoException o teto do sistema no dia já foi atingido
     * @throws LimiteDiarioAtingidoException o aluno já usou as vagas dele no dia
     */
    public ReservaCota reservar(UUID usuarioId, RecursoIA recurso, LocalDate dia, int limiteAluno, int tetoGlobal) {
        reservarGlobal(recurso, dia, tetoGlobal);

        boolean reservouAluno;
        try {
            reservouAluno = reservarDoAluno(recurso, usuarioId, dia, limiteAluno);
        } catch (RuntimeException e) {
            devolverGlobal(recurso, dia, e);
            throw e;
        }
        if (!reservouAluno) {
            var limiteAtingido = new LimiteDiarioAtingidoException(recurso, limiteAluno);
            devolverGlobal(recurso, dia, limiteAtingido);
            throw limiteAtingido;
        }
        return new ReservaCota(usuarioId, recurso, dia, usoAluno, usoGlobal);
    }

    /**
     * Limite com período, vindo do plano.
     * @throws LimiteGlobalAtingidoException o teto do sistema no dia já foi atingido
     * @throws LimiteDiarioAtingidoException o aluno já usou as vagas dele no período (com o período na exceção)
     */
    public ReservaCota reservar(UUID usuarioId, RecursoIA recurso, LocalDate dia, LimiteDeUso limite, int tetoGlobal) {
        Objects.requireNonNull(limite, "limite é obrigatório");
        if (limite.periodo() == Periodo.DIA) {
            return reservar(usuarioId, recurso, dia, limite.quantidade(), tetoGlobal);
        }
        return reservarNoMes(usuarioId, recurso, dia, limite.quantidade(), tetoGlobal);
    }

    private ReservaCota reservarNoMes(UUID usuarioId, RecursoIA recurso, LocalDate dia, int limiteMes, int tetoGlobal) {
        YearMonth mes = YearMonth.from(dia);
        reservarGlobal(recurso, dia, tetoGlobal);

        boolean reservouMes;
        try {
            reservouMes = reservarDoMes(recurso, usuarioId, mes, limiteMes);
        } catch (RuntimeException e) {
            devolverGlobal(recurso, dia, e);
            throw e;
        }
        if (!reservouMes) {
            var limiteAtingido = new LimiteDiarioAtingidoException(recurso, limiteMes, Periodo.MES);
            devolverGlobal(recurso, dia, limiteAtingido);
            throw limiteAtingido;
        }

        try {
            reservarDoAluno(recurso, usuarioId, dia, SEM_LIMITE_NO_DIA);
        } catch (RuntimeException e) {
            devolverMes(recurso, usuarioId, mes, e);
            devolverGlobal(recurso, dia, e);
            throw e;
        }
        return new ReservaCota(usuarioId, recurso, dia, usoAluno, usoGlobal, usoMensal);
    }

    private void reservarGlobal(RecursoIA recurso, LocalDate dia, int tetoGlobal) {
        if (!usoGlobal.reservar(recurso, dia, tetoGlobal)) {
            throw new LimiteGlobalAtingidoException(recurso);
        }
    }

    /** Switch expression: um recurso novo no enum sem caso aqui não compila, então não fica sem cota. */
    private boolean reservarDoAluno(RecursoIA recurso, UUID usuarioId, LocalDate dia, int limite) {
        return switch (recurso) {
            case CORRECAO -> usoAluno.reservarCorrecao(usuarioId, dia, limite);
            case TRANSCRICAO -> usoAluno.reservarTranscricao(usuarioId, dia, limite);
            case JULIA -> usoAluno.reservarMensagemJulia(usuarioId, dia, limite);
        };
    }

    /** A Júlia não tem limite mensal: pedir isso é erro de programação. */
    private boolean reservarDoMes(RecursoIA recurso, UUID usuarioId, YearMonth mes, int limite) {
        return switch (recurso) {
            case CORRECAO -> usoMensal.reservarCorrecao(usuarioId, mes, limite);
            case TRANSCRICAO -> usoMensal.reservarTranscricao(usuarioId, mes, limite);
            case JULIA -> throw new IllegalArgumentException("a Júlia não tem limite mensal");
        };
    }

    /** Também switch expression (um switch comum sobre enum não obriga a cobrir todos os casos). */
    static void liberarDoAluno(UsoIADiarioRepositoryPort usoAluno, RecursoIA recurso, UUID usuarioId, LocalDate dia) {
        Runnable devolver = switch (recurso) {
            case CORRECAO -> () -> usoAluno.liberarCorrecao(usuarioId, dia);
            case TRANSCRICAO -> () -> usoAluno.liberarTranscricao(usuarioId, dia);
            case JULIA -> () -> usoAluno.liberarMensagemJulia(usuarioId, dia);
        };
        devolver.run();
    }

    static void liberarDoMes(UsoIAMensalRepositoryPort usoMensal, RecursoIA recurso, UUID usuarioId, YearMonth mes) {
        Runnable devolver = switch (recurso) {
            case CORRECAO -> () -> usoMensal.liberarCorrecao(usuarioId, mes);
            case TRANSCRICAO -> () -> usoMensal.liberarTranscricao(usuarioId, mes);
            case JULIA -> () -> { };
        };
        devolver.run();
    }

    /** O erro original é o que importa: uma falha ao devolver vai como suprimida, sem escondê-lo. */
    private void devolverGlobal(RecursoIA recurso, LocalDate dia, RuntimeException causa) {
        try {
            usoGlobal.liberar(recurso, dia);
        } catch (RuntimeException falhaAoDevolver) {
            causa.addSuppressed(falhaAoDevolver);
        }
    }

    private void devolverMes(RecursoIA recurso, UUID usuarioId, YearMonth mes, RuntimeException causa) {
        try {
            liberarDoMes(usoMensal, recurso, usuarioId, mes);
        } catch (RuntimeException falhaAoDevolver) {
            causa.addSuppressed(falhaAoDevolver);
        }
    }
}
