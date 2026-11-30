package eduar.studymindredacao.adapter.out.persistence.repository;

import eduar.studymindredacao.adapter.out.persistence.entity.UsoIAMensalEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.UUID;

/** Mesmo padrão da uso_ia_diario: INSERT ... ON CONFLICT com o limite no WHERE do UPDATE (KELLY-SEC-002). */
interface UsoIAMensalJpaRepository extends JpaRepository<UsoIAMensalEntity, UUID> {

    @Modifying
    @Query(value = """
            INSERT INTO uso_ia_mensal (usuario_id, mes, qtd_correcoes)
            VALUES (:usuarioId, :mes, 1)
            ON CONFLICT (usuario_id, mes) DO UPDATE
                SET qtd_correcoes = uso_ia_mensal.qtd_correcoes + 1
                WHERE uso_ia_mensal.qtd_correcoes < :limite
            """, nativeQuery = true)
    int reservarCorrecao(@Param("usuarioId") UUID usuarioId, @Param("mes") LocalDate mes, @Param("limite") int limite);

    @Modifying
    @Query(value = """
            UPDATE uso_ia_mensal
               SET qtd_correcoes = GREATEST(qtd_correcoes - 1, 0)
             WHERE usuario_id = :usuarioId AND mes = :mes
            """, nativeQuery = true)
    int liberarCorrecao(@Param("usuarioId") UUID usuarioId, @Param("mes") LocalDate mes);

    @Modifying
    @Query(value = """
            INSERT INTO uso_ia_mensal (usuario_id, mes, qtd_transcricoes)
            VALUES (:usuarioId, :mes, 1)
            ON CONFLICT (usuario_id, mes) DO UPDATE
                SET qtd_transcricoes = uso_ia_mensal.qtd_transcricoes + 1
                WHERE uso_ia_mensal.qtd_transcricoes < :limite
            """, nativeQuery = true)
    int reservarTranscricao(@Param("usuarioId") UUID usuarioId, @Param("mes") LocalDate mes, @Param("limite") int limite);

    @Modifying
    @Query(value = """
            UPDATE uso_ia_mensal
               SET qtd_transcricoes = GREATEST(qtd_transcricoes - 1, 0)
             WHERE usuario_id = :usuarioId AND mes = :mes
            """, nativeQuery = true)
    int liberarTranscricao(@Param("usuarioId") UUID usuarioId, @Param("mes") LocalDate mes);

    @Query(value = """
            SELECT COALESCE(MAX(qtd_correcoes), 0)
              FROM uso_ia_mensal
             WHERE usuario_id = :usuarioId AND mes = :mes
            """, nativeQuery = true)
    int contarCorrecoes(@Param("usuarioId") UUID usuarioId, @Param("mes") LocalDate mes);

    @Query(value = """
            SELECT COALESCE(MAX(qtd_transcricoes), 0)
              FROM uso_ia_mensal
             WHERE usuario_id = :usuarioId AND mes = :mes
            """, nativeQuery = true)
    int contarTranscricoes(@Param("usuarioId") UUID usuarioId, @Param("mes") LocalDate mes);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE uso_ia_mensal
               SET qtd_correcoes = 0,
                   qtd_transcricoes = 0
             WHERE usuario_id = :usuarioId AND mes = :mes
            """, nativeQuery = true)
    int zerarContadores(@Param("usuarioId") UUID usuarioId, @Param("mes") LocalDate mes);
}
