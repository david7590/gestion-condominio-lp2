package condominio.repositories;

import condominio.entities.Cuota;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReciboRepository extends JpaRepository<Cuota, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Cuota> findLockedById(Long id);

    boolean existsByUnidadIdAndEstadoInAndPeriodoAnioLessThan(Long unidad, Collection<String> estados, int anio);

    boolean existsByUnidadIdAndEstadoInAndPeriodoAnioAndPeriodoMesLessThan(
            Long unidad, Collection<String> estados, int anio, int mes);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Cuota> findLockedByPeriodoId(Long periodo);

    List<Cuota> findByPeriodoId(Long periodo);

    /** Recibos con deuda (para actualizar la mora). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Cuota> findByEstadoNotIn(Collection<String> estados);
}
