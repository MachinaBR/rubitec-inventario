package co.rubitec.inventario;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PendienteRepository extends JpaRepository<Pendiente, String> {
    long countByIdRubitecAndCerradoFalse(String idRubitec);
    List<Pendiente> findByIdRubitecOrderByFechaAperturaDesc(String idRubitec);
    List<Pendiente> findByIdRubitecInOrderByFechaAperturaDesc(List<String> ids);
}
