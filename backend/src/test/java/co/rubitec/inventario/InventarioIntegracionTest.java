package co.rubitec.inventario;

import com.fasterxml.jackson.databind.*;
import co.rubitec.inventario.DatosApi.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InventarioIntegracionTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired InventarioService service;
    static final AtomicInteger secuencia = new AtomicInteger(10000);
    static final String CLAVE_ADMIN = UUID.randomUUID().toString();
    static final String CLAVE_TECNICO = UUID.randomUUID().toString();

    @DynamicPropertySource
    static void credencialesTemporales(DynamicPropertyRegistry propiedades) {
        propiedades.add("app.admin-password", () -> CLAVE_ADMIN);
        propiedades.add("app.tecnico-password", () -> CLAVE_TECNICO);
    }

    MockHttpServletRequestBuilder tecnico(MockHttpServletRequestBuilder req) { return req.with(httpBasic("tecnico", CLAVE_TECNICO)); }
    MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder req) { return req.with(httpBasic("admin", CLAVE_ADMIN)); }
    MockHttpServletRequestBuilder cuerpo(MockHttpServletRequestBuilder req, Object body) throws Exception {
        return req.contentType("application/json").content(json.writeValueAsString(body));
    }
    JsonNode leer(ResultActions resultado) throws Exception { return json.readTree(resultado.andReturn().getResponse().getContentAsString()); }
    String crear() throws Exception {
        String id = "RBT-" + secuencia.incrementAndGet();
        mvc.perform(tecnico(cuerpo(post("/api/equipos"), Map.of("idRubitec", id, "serial", "SN-" + id,
            "tipo", "Portátil", "marca", "Lenovo", "modelo", "T480", "ramGb", 16))))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.stock").value(1))
            .andExpect(jsonPath("$.disponible").value(false));
        return id;
    }
    void listo(String id) throws Exception {
        mvc.perform(tecnico(cuerpo(post("/api/equipos/" + id + "/revisiones"), Map.of("estado", "LISTO", "pruebas", "Batería y encendido", "hallazgos", "Sin novedades")))).andExpect(status().isCreated());
    }
    Map<String, Object> movimiento(String id, String tipo, int cantidad) {
        return Map.of("idRubitec", id, "tipo", tipo, "cantidad", cantidad, "empresa", "MAB", "entrega", "Ana", "recibe", "Jhonny");
    }

    @Test void accesoYPerfilesSeValidanEnServidor() throws Exception {
        mvc.perform(get("/api/health")).andExpect(status().isOk());
        mvc.perform(get("/api/equipos")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/sesion").with(httpBasic("tecnico", UUID.randomUUID().toString()))).andExpect(status().isUnauthorized());
        mvc.perform(admin(cuerpo(post("/api/equipos"), Map.of("idRubitec", "RBT-99999", "serial", "SN", "tipo", "Portátil", "marca", "HP", "modelo", "X")))).andExpect(status().isForbidden());
        mvc.perform(tecnico(cuerpo(post("/api/movimientos"), movimiento("RBT-99999", "SALIDA", 1)))).andExpect(status().isForbidden());
    }
    @Test void corsPermiteFrontendYRechazaOrigenesNoAutorizados() throws Exception {
        String origen = "http://localhost:5173";
        mvc.perform(options("/api/sesion")
            .header("Origin", origen)
            .header("Access-Control-Request-Method", "GET")
            .header("Access-Control-Request-Headers", "authorization,content-type"))
            .andExpect(status().isOk())
            .andExpect(header().string("Access-Control-Allow-Origin", origen))
            .andExpect(header().string("Access-Control-Allow-Headers",
                org.hamcrest.Matchers.containsStringIgnoringCase("authorization")))
            .andExpect(header().string("Access-Control-Allow-Headers",
                org.hamcrest.Matchers.containsStringIgnoringCase("content-type")));
        mvc.perform(admin(get("/api/sesion")).header("Origin", origen))
            .andExpect(status().isOk())
            .andExpect(header().string("Access-Control-Allow-Origin", origen));
        mvc.perform(get("/api/sesion").header("Origin", origen))
            .andExpect(status().isUnauthorized())
            .andExpect(header().string("Access-Control-Allow-Origin", origen));
        mvc.perform(options("/api/sesion")
            .header("Origin", "https://origen-no-autorizado.invalid")
            .header("Access-Control-Request-Method", "GET")
            .header("Access-Control-Request-Headers", "authorization"))
            .andExpect(status().isForbidden())
            .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }
    @Test void flujoCompletoConservaStockEHistorialYEvitaRepetidos() throws Exception {
        String id = crear(); listo(id);
        mvc.perform(admin(cuerpo(post("/api/movimientos"), movimiento(id, "SALIDA", 1)))).andExpect(status().isCreated());
        mvc.perform(admin(cuerpo(post("/api/movimientos"), movimiento(id, "SALIDA", 1)))).andExpect(status().isConflict());
        mvc.perform(admin(get("/api/equipos/" + id))).andExpect(jsonPath("$.stock").value(0)).andExpect(jsonPath("$.equipo.ubicacion").value("CLIENTE"));
        mvc.perform(admin(cuerpo(post("/api/movimientos"), movimiento(id, "DEVOLUCION", 1)))).andExpect(status().isCreated());
        mvc.perform(admin(cuerpo(post("/api/movimientos"), movimiento(id, "DEVOLUCION", 1)))).andExpect(status().isConflict());
        mvc.perform(admin(get("/api/equipos/" + id))).andExpect(jsonPath("$.stock").value(1)).andExpect(jsonPath("$.disponible").value(false)).andExpect(jsonPath("$.equipo.estadoTecnico").value("PENDIENTE_REVISION"));
        assertEquals(4, leer(mvc.perform(admin(get("/api/equipos/" + id + "/historial")))) .size());
    }
    @Test void cantidadesInvalidasYEquipoInexistenteNoModificanDatos() throws Exception {
        String id = crear(); listo(id);
        for (int cantidad : new int[]{-1, 0, 2})
            mvc.perform(admin(cuerpo(post("/api/movimientos"), movimiento(id, "SALIDA", cantidad)))).andExpect(status().isBadRequest());
        mvc.perform(admin(cuerpo(post("/api/movimientos"), movimiento("RBT-00000", "SALIDA", 1)))).andExpect(status().isNotFound());
        mvc.perform(admin(get("/api/productos/" + id))).andExpect(jsonPath("$.stock").value(1)).andExpect(jsonPath("$.disponible").value(true));
        assertEquals(2, service.historial(id).size());
    }
    @Test void fallaBloqueaAlquilerYCerrarPendienteExigeNuevaRevision() throws Exception {
        String id = crear(); listo(id);
        JsonNode p = leer(mvc.perform(tecnico(cuerpo(post("/api/equipos/" + id + "/pendientes"), Map.of("falla", "Batería defectuosa", "accion", "Reemplazar y probar", "responsable", "Técnico")))).andExpect(status().isCreated()));
        mvc.perform(admin(cuerpo(post("/api/movimientos"), movimiento(id, "SALIDA", 1)))).andExpect(status().isConflict());
        mvc.perform(tecnico(cuerpo(post("/api/equipos/" + id + "/revisiones"), Map.of("estado", "LISTO", "pruebas", "Batería", "hallazgos", "Revisión")))).andExpect(status().isConflict());
        String ruta = "/api/pendientes/" + p.get("idPendiente").asText();
        mvc.perform(tecnico(cuerpo(patch(ruta), Map.of("accionRealizada", "")))).andExpect(status().isBadRequest());
        mvc.perform(tecnico(cuerpo(patch(ruta), Map.of("accionRealizada", "Batería cambiada y probada")))).andExpect(status().isOk());
        mvc.perform(tecnico(cuerpo(patch(ruta), Map.of("accionRealizada", "Segundo cierre")))).andExpect(status().isConflict());
        assertFalse(service.ficha(id).disponible());
        listo(id); assertTrue(service.ficha(id).disponible());
    }
    @Test void serialUnicoYRamNoNegativa() throws Exception {
        String id = crear();
        var datos = new HashMap<String, Object>(Map.of("idRubitec", "RBT-" + secuencia.incrementAndGet(), "serial", "SN-" + id, "tipo", "Portátil", "marca", "HP", "modelo", "X"));
        mvc.perform(tecnico(cuerpo(post("/api/equipos"), datos))).andExpect(status().isConflict());
        datos.put("serial", "NUEVO-" + id); datos.put("ramGb", -1);
        mvc.perform(tecnico(cuerpo(post("/api/equipos"), datos))).andExpect(status().isBadRequest());
    }
    @Test void edicionDetectaFichaDesactualizadaYConservaAntesYDespues() throws Exception {
        String id = crear();
        Equipo e = service.ficha(id).equipo();
        var editar = new EditarEquipo(e.version, e.serial, e.tipo, e.marca, e.modelo, "i5", "Por verificar", 32, "SSD", "Windows");
        mvc.perform(tecnico(cuerpo(put("/api/equipos/" + id), editar))).andExpect(status().isOk()).andExpect(jsonPath("$.equipo.ramGb").value(32));
        mvc.perform(tecnico(cuerpo(put("/api/equipos/" + id), editar))).andExpect(status().isConflict());
        assertTrue(service.historial(id).stream().anyMatch(h -> h.tipo.equals("CAMBIO_FICHA") && h.detalle.contains("Antes:") && h.detalle.contains("Después:")));
    }
    @Test void falloAlGuardarHistorialRevierteCambioDeConfiguracion() throws Exception {
        String id = crear(); Equipo e = service.ficha(id).equipo();
        var editar = new EditarEquipo(e.version, e.serial, e.tipo, e.marca, e.modelo, "i5", "GPU", 64, "SSD", "Windows");
        // Supera el tamaño de la columna usuario e induce un fallo real de persistencia del evento.
        assertThrows(RuntimeException.class, () -> service.editar(id, editar, "x".repeat(101)));
        assertEquals(16, service.ficha(id).equipo().ramGb);
        assertEquals(1, service.historial(id).size());
    }
    @Test void bajaEsLogicaYNoEliminaHistorial() throws Exception {
        String id = crear();
        mvc.perform(tecnico(delete("/api/productos/" + id))).andExpect(status().isNoContent());
        mvc.perform(admin(get("/api/equipos/" + id))).andExpect(jsonPath("$.equipo.activo").value(false)).andExpect(jsonPath("$.stock").value(0));
        assertEquals(2, service.historial(id).size());
    }
    @Test void dosSalidasSimultaneasSoloRegistranUna() throws Exception {
        String id = crear(); listo(id);
        var inicio = new CountDownLatch(1); var pool = Executors.newFixedThreadPool(2);
        try {
            Callable<Integer> salida = () -> { inicio.await(5, TimeUnit.SECONDS); return mvc.perform(admin(cuerpo(post("/api/movimientos"), movimiento(id, "SALIDA", 1)))).andReturn().getResponse().getStatus(); };
            Future<Integer> a = pool.submit(salida); Future<Integer> b = pool.submit(salida); inicio.countDown();
            var codigos = new ArrayList<>(List.of(a.get(20, TimeUnit.SECONDS), b.get(20, TimeUnit.SECONDS))); Collections.sort(codigos);
            assertEquals(List.of(201, 409), codigos);
            assertEquals(1L, service.historial(id).stream().filter(h -> h.tipo.equals("SALIDA")).count());
        } finally { pool.shutdownNow(); }
    }
}
