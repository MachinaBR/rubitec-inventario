package co.rubitec.inventario;

import co.rubitec.inventario.DatosApi.*;
import co.rubitec.inventario.ReglasInventario.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class InventarioService {
    private final EquipoRepository equipos;
    private final EventoRepository eventos;
    private final PendienteRepository pendientes;
    public InventarioService(EquipoRepository equipos, EventoRepository eventos, PendienteRepository pendientes) {
        this.equipos = equipos; this.eventos = eventos; this.pendientes = pendientes;
    }
    private Equipo buscar(String id, boolean bloquear) {
        Equipo equipo = (bloquear ? equipos.bloquear(id) : equipos.findById(id))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El equipo no existe."));
        // Una relación LAZY puede haber registrado un proxy antes de consultar la ficha.
        // El modelo accede a campos, por lo que debe trabajar con la entidad real.
        return org.hibernate.Hibernate.unproxy(equipo, Equipo.class);
    }
    private void conflicto(boolean condicion, String mensaje) {
        if (condicion) throw new ResponseStatusException(HttpStatus.CONFLICT, mensaje);
    }
    private void validarSerial(String serial, String id) {
        conflicto(equipos.existsBySerialAndIdRubitecNot(serial, id), "El serial ya pertenece a otro equipo.");
    }
    private static String texto(String value) { return value == null ? "" : value.strip(); }
    private static String serial(String value) { return value.strip().toUpperCase(Locale.ROOT); }

    @Transactional(readOnly = true)
    public Ficha ficha(String id) { return ficha(buscar(id, false)); }
    private Ficha ficha(Equipo e) {
        var lista = pendientes.findByIdRubitecOrderByFechaAperturaDesc(e.idRubitec);
        return ficha(e, lista);
    }
    private Ficha ficha(Equipo e, List<Pendiente> lista) {
        long abiertos = lista.stream().filter(p -> !p.cerrado).count();
        return new Ficha(e, ReglasInventario.stock(e.activo, e.ubicacion),
            ReglasInventario.disponible(e.activo, e.ubicacion, e.estadoTecnico, abiertos), abiertos, lista);
    }
    @Transactional(readOnly = true)
    public List<Ficha> listar(String q, boolean incluirBajas) {
        var lista = equipos.buscarCatalogo(texto(q), incluirBajas);
        if (lista.isEmpty()) return List.of();
        var porEquipo = pendientes.findByIdRubitecInOrderByFechaAperturaDesc(lista.stream().map(e -> e.idRubitec).toList())
            .stream().collect(Collectors.groupingBy(p -> p.idRubitec));
        return lista.stream().map(e -> ficha(e, porEquipo.getOrDefault(e.idRubitec, List.of()))).toList();
    }
    @Transactional(readOnly = true)
    public Resumen resumen() {
        var todas = listar("", true);
        var activas = todas.stream().filter(f -> f.equipo().activo).toList();
        return new Resumen(activas.size(), activas.stream().filter(f -> f.stock() == 1).count(),
            activas.stream().filter(f -> f.equipo().ubicacion == Ubicacion.CLIENTE).count(),
            activas.stream().filter(Ficha::disponible).count(),
            activas.stream().filter(f -> f.equipo().estadoTecnico == EstadoTecnico.PENDIENTE_REVISION).count(),
            activas.stream().filter(f -> f.equipo().estadoTecnico == EstadoTecnico.NO_LISTO).count(), todas.size() - activas.size());
    }
    public Ficha crear(CrearEquipo d, String usuario) {
        conflicto(equipos.existsById(d.idRubitec()), "El ID Rubitec ya existe.");
        validarSerial(serial(d.serial()), d.idRubitec());
        var e = new Equipo();
        e.idRubitec = d.idRubitec(); e.serial = serial(d.serial()); e.tipo = texto(d.tipo());
        e.marca = texto(d.marca()); e.modelo = texto(d.modelo()); e.procesador = texto(d.procesador());
        e.graficos = texto(d.graficos()); e.ramGb = d.ramGb(); e.almacenamiento = texto(d.almacenamiento());
        e.sistemaOperativo = texto(d.sistemaOperativo());
        equipos.saveAndFlush(e);
        var evento = new Evento(e.idRubitec, "REGISTRO", usuario, "Alta de equipo: " + configuracion(e));
        evento.cantidad = 1; evento.destino = "BODEGA";
        eventos.save(evento);
        return ficha(e);
    }
    public Ficha editar(String id, EditarEquipo d, String usuario) {
        Equipo e = buscar(id, true);
        conflicto(!e.activo, "El equipo está dado de baja.");
        conflicto(e.ubicacion != Ubicacion.BODEGA, "Actualiza la ficha cuando el equipo esté en bodega.");
        conflicto(!Objects.equals(e.version, d.version()), "La ficha cambió. Vuelve a cargarla antes de guardar.");
        validarSerial(serial(d.serial()), id);
        String antes = configuracion(e);
        e.serial = serial(d.serial()); e.tipo = texto(d.tipo()); e.marca = texto(d.marca()); e.modelo = texto(d.modelo());
        e.procesador = texto(d.procesador()); e.graficos = texto(d.graficos()); e.ramGb = d.ramGb();
        e.almacenamiento = texto(d.almacenamiento()); e.sistemaOperativo = texto(d.sistemaOperativo());
        // Un cambio en ficha exige comprobar nuevamente el equipo.
        e.estadoTecnico = EstadoTecnico.PENDIENTE_REVISION;
        eventos.save(new Evento(id, "CAMBIO_FICHA", usuario, "Antes: " + antes + ". Después: " + configuracion(e)));
        equipos.saveAndFlush(e);
        return ficha(e);
    }
    private String configuracion(Equipo e) {
        return e.serial + "; " + e.tipo + "; " + e.marca + " " + e.modelo + "; CPU " + e.procesador
            + "; GPU " + e.graficos + "; RAM " + e.ramGb + " GB; " + e.almacenamiento + "; " + e.sistemaOperativo;
    }
    public void darBaja(String id, String usuario) {
        Equipo e = buscar(id, true);
        conflicto(!e.activo, "El equipo ya está dado de baja.");
        conflicto(e.ubicacion == Ubicacion.CLIENTE, "Primero registra la devolución del equipo.");
        e.activo = false;
        eventos.save(new Evento(id, "BAJA", usuario, "Baja lógica del inventario. Se conserva la ficha y el historial."));
    }
    public Evento movimiento(Movimiento d, String usuario) {
        Equipo e = buscar(d.idRubitec(), true);
        long abiertos = pendientes.countByIdRubitecAndCerradoFalse(e.idRubitec);
        try {
            ReglasInventario.validarMovimiento(e.activo, e.ubicacion, e.estadoTecnico, abiertos, d.tipo(), d.cantidad());
        } catch (IllegalArgumentException ex) { throw new ResponseStatusException(HttpStatus.CONFLICT, ex.getMessage()); }
        boolean salida = d.tipo() == TipoMovimiento.SALIDA;
        if (!salida) conflicto(!texto(e.empresaActual).equalsIgnoreCase(texto(d.empresa())), "La empresa no coincide con el alquiler vigente.");
        var evento = new Evento(e.idRubitec, d.tipo().name(), usuario,
            (salida ? "Salida a alquiler. " : "Devolución: pendiente de revisión. ") + texto(d.observaciones()));
        evento.cantidad = d.cantidad(); evento.empresa = texto(d.empresa()); evento.entrega = texto(d.entrega());
        evento.recibe = texto(d.recibe()); evento.documento = texto(d.documento());
        evento.origen = salida ? "BODEGA" : "CLIENTE"; evento.destino = salida ? "CLIENTE" : "BODEGA";
        e.ubicacion = salida ? Ubicacion.CLIENTE : Ubicacion.BODEGA;
        e.empresaActual = salida ? texto(d.empresa()) : null;
        if (!salida) e.estadoTecnico = EstadoTecnico.PENDIENTE_REVISION;
        return eventos.save(evento);
    }
    public Evento revisar(String id, Revision d, String usuario) {
        Equipo e = buscar(id, true);
        try {
            ReglasInventario.validarRevision(e.activo, e.ubicacion, d.estado(), pendientes.countByIdRubitecAndCerradoFalse(id));
        } catch (IllegalArgumentException ex) { throw new ResponseStatusException(HttpStatus.CONFLICT, ex.getMessage()); }
        e.estadoTecnico = d.estado();
        return eventos.save(new Evento(id, "REVISION", usuario,
            "Resultado: " + d.estado() + ". Pruebas: " + texto(d.pruebas()) + ". Hallazgos: " + texto(d.hallazgos())));
    }
    public Pendiente abrirPendiente(String id, AbrirPendiente d, String usuario) {
        Equipo e = buscar(id, true);
        conflicto(!e.activo || e.ubicacion != Ubicacion.BODEGA, "Solo se abren pendientes de equipos activos en bodega.");
        var pendiente = pendientes.save(new Pendiente(id, texto(d.falla()), texto(d.accion()), texto(d.responsable())));
        e.estadoTecnico = EstadoTecnico.NO_LISTO;
        eventos.save(new Evento(id, "PENDIENTE_ABIERTO", usuario, pendiente.idPendiente + ": " + pendiente.falla + ". Acción: " + pendiente.accion + ". Responsable: " + pendiente.responsable));
        return pendiente;
    }
    public Pendiente cerrarPendiente(String id, CerrarPendiente d, String usuario) {
        // Leer solo para conocer el equipo. Todas las escrituras toman primero el bloqueo del equipo.
        Pendiente inicial = pendientes.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El pendiente no existe."));
        Equipo e = buscar(inicial.idRubitec, true);
        conflicto(!e.activo || e.ubicacion != Ubicacion.BODEGA, "El equipo debe estar activo y en bodega.");
        // Refrescar tras adquirir el bloqueo evita el cierre doble con peticiones concurrentes.
        entityManager.refresh(inicial);
        conflicto(inicial.cerrado, "El pendiente ya está cerrado.");
        inicial.cerrado = true; inicial.fechaCierre = Instant.now(); inicial.accionRealizada = texto(d.accionRealizada());
        e.estadoTecnico = pendientes.countByIdRubitecAndCerradoFalse(e.idRubitec) > 0
            ? EstadoTecnico.NO_LISTO : EstadoTecnico.PENDIENTE_REVISION;
        eventos.save(new Evento(e.idRubitec, "PENDIENTE_CERRADO", usuario, id + ": " + inicial.accionRealizada));
        return inicial;
    }
    @jakarta.persistence.PersistenceContext private jakarta.persistence.EntityManager entityManager;

    @Transactional(readOnly = true)
    public List<Evento> historial(String id) { buscar(id, false); return eventos.findByIdRubitecOrderByFechaDescIdEventoDesc(id); }
    @Transactional(readOnly = true)
    public List<Evento> movimientos() { return eventos.findTop200ByTipoInOrderByFechaDesc(List.of("SALIDA", "DEVOLUCION")); }
}
