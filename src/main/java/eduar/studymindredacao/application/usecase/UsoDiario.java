package eduar.studymindredacao.application.usecase;

import eduar.studymindredacao.domain.model.enums.Periodo;

import java.time.OffsetDateTime;

/**
 * Saldo de um recurso de IA do aluno no período do limite dele (dia ou mês, no fuso da aplicação).
 * O nome ainda diz "diário" por compatibilidade das rotas /me/correcoes-hoje e /me/transcricoes-hoje.
 */
public record UsoDiario(int usadas, int limite, int restantes, OffsetDateTime renovaEm, Periodo periodo) {
}
