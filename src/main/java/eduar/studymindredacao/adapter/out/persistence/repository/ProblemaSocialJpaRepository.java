package eduar.studymindredacao.adapter.out.persistence.repository;

import eduar.studymindredacao.adapter.out.persistence.entity.ProblemaSocialEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

interface ProblemaSocialJpaRepository extends JpaRepository<ProblemaSocialEntity, UUID> {
    /** Join fetch: carrega o macroeixo junto, numa consulta só. */
    @Query("select p from ProblemaSocialEntity p join fetch p.macroeixo m order by m.ordem, p.nome")
    List<ProblemaSocialEntity> listarComMacroeixo();

    /** Problemas ligados ao tema, na ordem da tema_problemas. Projeção: a tema_problemas não tem entity. */
    @Query(nativeQuery = true, value = """
            SELECT p.id AS "id", p.slug AS "slug", p.nome AS "nome", m.slug AS "macroeixoSlug"
            FROM tema_problemas tp
            JOIN problemas_sociais p ON p.id = tp.problema_id
            JOIN macroeixos m ON m.id = p.macroeixo_id
            WHERE tp.tema_id = :temaId
            ORDER BY tp.ordem
            """)
    List<ProblemaDoTema> listarDoTema(@Param("temaId") UUID temaId);

    interface ProblemaDoTema {
        UUID getId();

        String getSlug();

        String getNome();

        String getMacroeixoSlug();
    }
}
