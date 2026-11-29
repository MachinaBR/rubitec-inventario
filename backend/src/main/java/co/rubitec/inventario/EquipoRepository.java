package co.rubitec.inventario;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.List;

public interface EquipoRepository extends JpaRepository<Equipo, String> {
    @Query("""
        select e from Equipo e where (:incluirBajas = true or e.activo = true)
        and (lower(e.idRubitec) like lower(concat('%', :q, '%'))
          or lower(e.serial) like lower(concat('%', :q, '%'))
          or lower(e.marca) like lower(concat('%', :q, '%'))
          or lower(e.modelo) like lower(concat('%', :q, '%')))
        order by e.idRubitec
        """)
    List<Equipo> buscarCatalogo(@Param("q") String q, @Param("incluirBajas") boolean incluirBajas);
    boolean existsBySerialAndIdRubitecNot(String serial, String idRubitec);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Equipo e where e.idRubitec = :id")
    Optional<Equipo> bloquear(@Param("id") String id);
}
