package condominio.repositories;

import condominio.entities.Departamento;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UnidadRepository extends JpaRepository<Departamento, Long> {

    List<Departamento> findByMoraTrueOrderByBloqueNombreAscNumeroAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Departamento> findLockedById(Long id);

    boolean existsByBloqueIdAndNumero(Long bloque, String numero);

    boolean existsByBloqueIdAndNumeroAndIdNot(Long bloque, String numero, Long id);

    /** Piso más alto con unidades en un bloque (null si no tiene). */
    @Query("select max(u.piso) from Departamento u where u.bloque.id = :bloque")
    Integer pisoMaximo(@Param("bloque") Long bloque);

    /** Todas las unidades de un condominio (a través de su bloque), ordenadas. */
    @Query("select u from Departamento u where u.bloque.condominio.id = :condominio order by u.bloque.nombre, u.numero")
    List<Departamento> deCondominio(@Param("condominio") Long condominio);
}
