package co.rubitec.inventario;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EventoRepository extends JpaRepository<Evento, String> {
    List<Evento> findByIdRubitecOrderByFechaDescIdEventoDesc(String idRubitec);
    List<Evento> findTop200ByTipoInOrderByFechaDesc(List<String> tipos);
}
