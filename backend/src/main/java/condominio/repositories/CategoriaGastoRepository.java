package condominio.repositories;

import condominio.entities.CategoriaGasto;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoriaGastoRepository extends JpaRepository<CategoriaGasto, Long> {
}
