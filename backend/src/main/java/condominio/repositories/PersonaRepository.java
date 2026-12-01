package condominio.repositories;

import condominio.entities.Residente;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PersonaRepository extends JpaRepository<Residente, Long> {
    boolean existsByTipoDocumentoAndNroDocumento(String tipo, String documento);
}
