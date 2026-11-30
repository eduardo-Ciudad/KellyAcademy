package eduar.studymindredacao.application.usecase;

import eduar.studymindredacao.domain.model.LimiteDeUso;
import eduar.studymindredacao.domain.model.enums.Periodo;
import eduar.studymindredacao.domain.model.enums.RecursoIA;
import eduar.studymindredacao.domain.port.UsoIADiarioRepositoryPort;
import eduar.studymindredacao.domain.port.UsoIAMensalRepositoryPort;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.UUID;

/**
 * Lê os mesmos contadores que o EnviarRedacaoService e o TranscreverRedacaoService usam para reservar vagas,
 * e o mesmo limite do plano, então o saldo mostrado ao aluno nunca diverge do que dispara o 429.
 * Limite por dia lê a uso_ia_diario; limite por mês lê a uso_ia_mensal (V28).
 * Correções e transcrições em andamento já contam como usadas (a vaga foi reservada).
 */
@Service
public class ConsultarUsoDiarioService {
    private final UsoIADiarioRepositoryPort usoRepository;
    private final UsoIAMensalRepositoryPort usoMensal;
    private final ConsultarPlanoService consultarPlano;
    private final Clock clock;

    public ConsultarUsoDiarioService(
            UsoIADiarioRepositoryPort usoRepository,
            UsoIAMensalRepositoryPort usoMensal,
            ConsultarPlanoService consultarPlano,
            Clock clock
    ) {
        this.usoRepository = usoRepository;
        this.usoMensal = usoMensal;
        this.consultarPlano = consultarPlano;
        this.clock = clock;
    }

    public UsoDiario consultar(UUID usuarioId) {
        return saldo(usuarioId, RecursoIA.CORRECAO);
    }

    /** Saldo de transcrições de foto: cota própria, separada das correções (#16). */
    public UsoDiario consultarTranscricoes(UUID usuarioId) {
        return saldo(usuarioId, RecursoIA.TRANSCRICAO);
    }

    private UsoDiario saldo(UUID usuarioId, RecursoIA recurso) {
        LimiteDeUso limite = consultarPlano.limite(usuarioId, recurso);
        OffsetDateTime agora = OffsetDateTime.now(clock);
        int usadas = limite.periodo() == Periodo.MES
                ? usadasNoMes(usuarioId, recurso, YearMonth.now(clock))
                : usadasNoDia(usuarioId, recurso, LocalDate.now(clock));
        int restantes = Math.max(limite.quantidade() - usadas, 0);
        OffsetDateTime renovaEm = limite.periodo().renovaEm(agora, clock.getZone());
        return new UsoDiario(usadas, limite.quantidade(), restantes, renovaEm, limite.periodo());
    }

    private int usadasNoDia(UUID usuarioId, RecursoIA recurso, LocalDate hoje) {
        return usoRepository.buscarPorUsuarioIdEData(usuarioId, hoje)
                .map(uso -> switch (recurso) {
                    case CORRECAO -> uso.qtdCorrecoes();
                    case TRANSCRICAO -> uso.qtdTranscricoes();
                    case JULIA -> throw new IllegalArgumentException("o saldo da Júlia vem da PoliticaJulia");
                })
                .orElse(0);
    }

    private int usadasNoMes(UUID usuarioId, RecursoIA recurso, YearMonth mes) {
        return switch (recurso) {
            case CORRECAO -> usoMensal.contarCorrecoes(usuarioId, mes);
            case TRANSCRICAO -> usoMensal.contarTranscricoes(usuarioId, mes);
            case JULIA -> throw new IllegalArgumentException("o saldo da Júlia vem da PoliticaJulia");
        };
    }
}
