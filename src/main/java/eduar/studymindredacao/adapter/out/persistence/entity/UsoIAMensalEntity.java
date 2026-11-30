package eduar.studymindredacao.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Linha de uso_ia_mensal (V28). Existe só para o Spring Data: todas as operações são queries nativas
 * em UsoIAMensalJpaRepository, para a reserva ser atômica no banco.
 */
@Entity
@Table(
        name = "uso_ia_mensal",
        uniqueConstraints = @UniqueConstraint(columnNames = {"usuario_id", "mes"})
)
@Getter
@NoArgsConstructor
public class UsoIAMensalEntity {
    @Id
    private UUID id;

    @Column(name = "usuario_id", nullable = false)
    private UUID usuarioId;

    @Column(nullable = false)
    private LocalDate mes;

    @Column(name = "qtd_correcoes", nullable = false)
    private int qtdCorrecoes;

    @Column(name = "qtd_transcricoes", nullable = false)
    private int qtdTranscricoes;
}
