package condominio.repositories;

import condominio.entities.UnidadPersona;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UnidadPersonaRepository extends JpaRepository<UnidadPersona, Long> {

    /** Vínculos vigentes de una unidad (sin fecha de fin). */
    List<UnidadPersona> findByUnidadIdAndFechaFinIsNull(Long unidad);

    @Query("select v.unidad.id from UnidadPersona v where v.id = :id")
    Optional<Long> buscarIdUnidad(@Param("id") Long id);

    /** ¿La persona ya tiene un vínculo vigente con ese rol en la unidad? */
    @Query("select count(v) > 0 from UnidadPersona v where v.unidad.id = :unidad and v.persona.id = :persona"
            + " and v.rol = :rol and v.fechaFin is null and (:excluir is null or v.id <> :excluir)")
    boolean existeVigente(@Param("unidad") Long unidad, @Param("persona") Long persona,
                          @Param("rol") String rol, @Param("excluir") Long excluir);

    boolean existsByUnidadIdAndResponsablePagoTrueAndFechaFinIsNull(Long unidad);

    boolean existsByUnidadIdAndResponsablePagoTrueAndFechaFinIsNullAndIdNot(Long unidad, Long id);
}
