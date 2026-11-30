package eduar.studymindredacao.adapter.out.persistence.repository;

import eduar.studymindredacao.domain.port.UsoIAMensalRepositoryPort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Objects;
import java.util.UUID;

/** O mês vira a data do dia 1º, que é como a coluna mes guarda (CHECK da V28). */
@Repository
public class UsoIAMensalRepositoryAdapter implements UsoIAMensalRepositoryPort {
    private final UsoIAMensalJpaRepository repository;

    public UsoIAMensalRepositoryAdapter(UsoIAMensalJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public boolean reservarCorrecao(UUID usuarioId, YearMonth mes, int limite) {
        if (limite <= 0) {
            return false;
        }
        return repository.reservarCorrecao(usuarioId, diaUm(mes), limite) == 1;
    }

    @Override
    @Transactional
    public void liberarCorrecao(UUID usuarioId, YearMonth mes) {
        repository.liberarCorrecao(usuarioId, diaUm(mes));
    }

    @Override
    @Transactional
    public boolean reservarTranscricao(UUID usuarioId, YearMonth mes, int limite) {
        if (limite <= 0) {
            return false;
        }
        return repository.reservarTranscricao(usuarioId, diaUm(mes), limite) == 1;
    }

    @Override
    @Transactional
    public void liberarTranscricao(UUID usuarioId, YearMonth mes) {
        repository.liberarTranscricao(usuarioId, diaUm(mes));
    }

    @Override
    @Transactional(readOnly = true)
    public int contarCorrecoes(UUID usuarioId, YearMonth mes) {
        return repository.contarCorrecoes(usuarioId, diaUm(mes));
    }

    @Override
    @Transactional(readOnly = true)
    public int contarTranscricoes(UUID usuarioId, YearMonth mes) {
        return repository.contarTranscricoes(usuarioId, diaUm(mes));
    }

    @Override
    @Transactional
    public boolean zerarContadores(UUID usuarioId, YearMonth mes) {
        return repository.zerarContadores(usuarioId, diaUm(mes)) > 0;
    }

    private static LocalDate diaUm(YearMonth mes) {
        return Objects.requireNonNull(mes, "mes é obrigatório").atDay(1);
    }
}
