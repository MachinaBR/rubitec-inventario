package co.rubitec.inventario;

import co.rubitec.inventario.DatosApi.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.List;

/** Productos es un alias del recurso Equipos para el vocabulario de la actividad. */
@RestController
@RequestMapping({"/api/equipos", "/api/productos"})
public class EquipoController {
    private final InventarioService service;
    public EquipoController(InventarioService service) { this.service = service; }
    @GetMapping
    public List<Ficha> listar(@RequestParam(defaultValue = "") String q,
                             @RequestParam(required = false) String serial,
                             @RequestParam(defaultValue = "false") boolean incluirBajas) {
        return service.listar(serial == null ? q : serial, incluirBajas).stream()
            .filter(f -> serial == null || f.equipo().serial.equalsIgnoreCase(serial.strip())).toList();
    }
    @GetMapping("/{id}") public Ficha consultar(@PathVariable String id) { return service.ficha(id); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasRole('TECNICO')")
    public Ficha crear(@Valid @RequestBody CrearEquipo d, Principal usuario) { return service.crear(d, usuario.getName()); }
    @PutMapping("/{id}") @PreAuthorize("hasRole('TECNICO')")
    public Ficha editar(@PathVariable String id, @Valid @RequestBody EditarEquipo d, Principal usuario) { return service.editar(id, d, usuario.getName()); }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) @PreAuthorize("hasRole('TECNICO')")
    public void baja(@PathVariable String id, Principal usuario) { service.darBaja(id, usuario.getName()); }
    @GetMapping("/{id}/historial") public List<Evento> historial(@PathVariable String id) { return service.historial(id); }
    @PostMapping("/{id}/revisiones") @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasRole('TECNICO')")
    public Evento revisar(@PathVariable String id, @Valid @RequestBody Revision d, Principal usuario) { return service.revisar(id, d, usuario.getName()); }
    @PostMapping("/{id}/pendientes") @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasRole('TECNICO')")
    public Pendiente pendiente(@PathVariable String id, @Valid @RequestBody AbrirPendiente d, Principal usuario) { return service.abrirPendiente(id, d, usuario.getName()); }
}
