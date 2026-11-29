package co.rubitec.inventario;

import co.rubitec.inventario.DatosApi.*;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.*;

@RestController
@RequestMapping("/api")
public class OperacionController {
    private final InventarioService service;
    private final JdbcTemplate jdbc;
    public OperacionController(InventarioService service, JdbcTemplate jdbc) { this.service = service; this.jdbc = jdbc; }
    @GetMapping("/health") public ResponseEntity<Map<String, String>> health() {
        try { jdbc.queryForObject("select 1", Integer.class); return ResponseEntity.ok(Map.of("estado", "UP", "servicio", "rubitec-api")); }
        catch (Exception ex) { return ResponseEntity.status(503).body(Map.of("estado", "DOWN")); }
    }
    @GetMapping("/sesion") public Map<String, Object> sesion(Authentication usuario) {
        return Map.of("usuario", usuario.getName(), "roles", usuario.getAuthorities().stream().map(a -> a.getAuthority()).toList());
    }
    @GetMapping("/resumen") public Resumen resumen() { return service.resumen(); }
    @GetMapping("/movimientos") public List<Evento> movimientos() { return service.movimientos(); }
    @PostMapping("/movimientos") @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasRole('ADMIN')")
    public Evento movimiento(@Valid @RequestBody Movimiento d, Principal usuario) { return service.movimiento(d, usuario.getName()); }
    @PatchMapping("/pendientes/{id}") @PreAuthorize("hasRole('TECNICO')")
    public Pendiente cerrar(@PathVariable String id, @Valid @RequestBody CerrarPendiente d, Principal usuario) { return service.cerrarPendiente(id, d, usuario.getName()); }
}
