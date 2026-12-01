package condominio.repositories;

import condominio.entities.Pago;
import java.math.BigDecimal;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PagoRepository extends JpaRepository<Pago, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Pago> findLockedById(Long id);

    @Query("select p.recibo.id from Pago p where p.id = :id")
    Optional<Long> reciboId(@Param("id") Long id);

    /** Suma de pagos de un recibo en un estado. Si se indica {@code excluir}, ese pago no se cuenta. */
    @Query("select coalesce(sum(p.monto), 0) from Pago p where p.recibo.id = :recibo and p.estado = :estado"
            + " and (:excluir is null or p.id <> :excluir)")
    BigDecimal suma(@Param("recibo") Long recibo, @Param("estado") String estado, @Param("excluir") Long excluir);

    boolean existsByReciboPeriodoId(Long periodo);
}
