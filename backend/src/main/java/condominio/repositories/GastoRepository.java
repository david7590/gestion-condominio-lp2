package condominio.repositories;

import condominio.entities.Gasto;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GastoRepository extends JpaRepository<Gasto, Long> {

    List<Gasto> findByPeriodoId(Long periodo);

    boolean existsByPeriodoId(Long periodo);
}
