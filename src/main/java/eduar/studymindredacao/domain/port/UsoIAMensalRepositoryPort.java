package eduar.studymindredacao.domain.port;

import java.time.YearMonth;
import java.util.UUID;

/**
 * Contadores mensais de uso de IA por aluno (V28), usados pelos limites por mês do plano Grátis.
 * Mesma regra da tabela diária (KELLY-SEC-002): reservar confere o limite e incrementa numa operação só,
 * sem "somar e depois reservar".
 */
public interface UsoIAMensalRepositoryPort {

    /** Reserva uma correção no mês se ainda houver vaga. @return true se reservou */
    boolean reservarCorrecao(UUID usuarioId, YearMonth mes, int limite);

    /** Devolve uma correção reservada (ex.: a IA falhou). Nunca deixa o contador negativo. */
    void liberarCorrecao(UUID usuarioId, YearMonth mes);

    /** Reserva uma transcrição no mês se ainda houver vaga. @return true se reservou */
    boolean reservarTranscricao(UUID usuarioId, YearMonth mes, int limite);

    /** Devolve uma transcrição reservada. Nunca deixa o contador negativo. */
    void liberarTranscricao(UUID usuarioId, YearMonth mes);

    /** Correções usadas no mês; 0 se o aluno ainda não usou nada. */
    int contarCorrecoes(UUID usuarioId, YearMonth mes);

    /** Transcrições usadas no mês; 0 se o aluno ainda não usou nada. */
    int contarTranscricoes(UUID usuarioId, YearMonth mes);


    boolean zerarContadores(UUID usuarioId, YearMonth mes);
}
