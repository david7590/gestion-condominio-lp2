package condominio.repositories;

import condominio.entities.Periodo;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PeriodoRepository extends JpaRepository<Periodo, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Periodo p where p.id = :id")
    Optional<Periodo> bloquear(@Param("id") Long id);

    boolean existsByCondominioIdAndAnioAndMes(Long condominio, Integer anio, Integer mes);

    boolean existsByCondominioIdAndAnioAndMesAndIdNot(Long condominio, Integer anio, Integer mes, Long id);
}
