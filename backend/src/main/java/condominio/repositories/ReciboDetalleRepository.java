package condominio.repositories;

import condominio.entities.ReciboDetalle;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReciboDetalleRepository extends JpaRepository<ReciboDetalle, Long> {

    List<ReciboDetalle> findByReciboIdOrderByCategoriaNombre(Long recibo);

    @Modifying
    @Query("delete from ReciboDetalle d where d.recibo.id in (select r.id from Cuota r where r.periodo.id = :periodo)")
    void borrarDePeriodo(@Param("periodo") Long periodo);
}
