package eduar.studymindredacao.application.usecase;

import eduar.studymindredacao.domain.port.UsoIAMensalRepositoryPort;

import java.time.YearMonth;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Fake dos contadores mensais com a mesma regra do adapter: reserva só abaixo do limite, liberar não fica negativo. */
class UsoIAMensalEmMemoria implements UsoIAMensalRepositoryPort {
    private record Chave(UUID usuarioId, YearMonth mes) {
    }

    private final Map<Chave, Integer> correcoes = new HashMap<>();
    private final Map<Chave, Integer> transcricoes = new HashMap<>();

    @Override
    public boolean reservarCorrecao(UUID usuarioId, YearMonth mes, int limite) {
        return reservar(correcoes, new Chave(usuarioId, mes), limite);
    }

    @Override
    public void liberarCorrecao(UUID usuarioId, YearMonth mes) {
        liberar(correcoes, new Chave(usuarioId, mes));
    }

    @Override
    public boolean reservarTranscricao(UUID usuarioId, YearMonth mes, int limite) {
        return reservar(transcricoes, new Chave(usuarioId, mes), limite);
    }

    @Override
    public void liberarTranscricao(UUID usuarioId, YearMonth mes) {
        liberar(transcricoes, new Chave(usuarioId, mes));
    }

    @Override
    public int contarCorrecoes(UUID usuarioId, YearMonth mes) {
        return correcoes.getOrDefault(new Chave(usuarioId, mes), 0);
    }

    @Override
    public int contarTranscricoes(UUID usuarioId, YearMonth mes) {
        return transcricoes.getOrDefault(new Chave(usuarioId, mes), 0);
    }

    @Override
    public boolean zerarContadores(UUID usuarioId, YearMonth mes) {
        var chave = new Chave(usuarioId, mes);
        boolean havia = correcoes.containsKey(chave) || transcricoes.containsKey(chave);
        correcoes.computeIfPresent(chave, (k, v) -> 0);
        transcricoes.computeIfPresent(chave, (k, v) -> 0);
        return havia;
    }

    private static synchronized boolean reservar(Map<Chave, Integer> contadores, Chave chave, int limite) {
        int atual = contadores.getOrDefault(chave, 0);
        if (limite <= 0 || atual >= limite) {
            return false;
        }
        contadores.put(chave, atual + 1);
        return true;
    }

    private static synchronized void liberar(Map<Chave, Integer> contadores, Chave chave) {
        contadores.computeIfPresent(chave, (k, v) -> Math.max(v - 1, 0));
    }
}
