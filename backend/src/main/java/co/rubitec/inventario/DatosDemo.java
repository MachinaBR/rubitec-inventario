package co.rubitec.inventario;

import co.rubitec.inventario.DatosApi.*;
import co.rubitec.inventario.ReglasInventario.*;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Datos ficticios y repetibles: nunca se cargan de forma predeterminada en producción. */
@Component
@ConditionalOnProperty(name = "app.demo-data", havingValue = "true")
public class DatosDemo implements ApplicationRunner {
    private final EquipoRepository equipos;
    private final InventarioService service;
    public DatosDemo(EquipoRepository equipos, InventarioService service) { this.equipos = equipos; this.service = service; }
    @Override @Transactional public void run(ApplicationArguments args) {
        if (equipos.count() > 0) return;
        crear("RBT-00001", "DEMO-DELL-001", "Dell", "Latitude 5420", "Intel Core i5", "Intel Iris Xe", 16, "SSD 512 GB");
        crear("RBT-00002", "DEMO-HP-002", "HP", "ProBook 440", "Intel Core i5", "Por verificar", 8, "SSD 256 GB");
        crear("RBT-00005", "DEMO-LENOVO-005", "Lenovo", "ThinkPad T480", "Intel Core i5", "Intel UHD 620", 16, "SSD 512 GB");
        crear("RBT-00008", "DEMO-ASUS-008", "Asus", "ExpertBook", "Intel Core i7", "Por verificar", 16, "SSD 512 GB");
        service.revisar("RBT-00001", new Revision(EstadoTecnico.LISTO, "Encendido, batería, teclado, pantalla y conectividad", "Sin novedades en las pruebas de demostración"), "tecnico-demo");
        service.revisar("RBT-00005", new Revision(EstadoTecnico.LISTO, "Pruebas previas a la entrega", "Sin novedades en la entrega de demostración"), "tecnico-demo");
        service.movimiento(new Movimiento("RBT-00005", TipoMovimiento.SALIDA, 1, "MAB", "Administración demo", "Cliente demo", "ACT-DEMO-001", "Caso de prueba del momento 2"), "admin-demo");
        service.abrirPendiente("RBT-00008", new AbrirPendiente("Teclado con una tecla que no responde", "Revisar o reemplazar teclado", "Técnico de demostración"), "tecnico-demo");
    }
    private void crear(String id, String serial, String marca, String modelo, String cpu, String gpu, int ram, String disco) {
        service.crear(new CrearEquipo(id, serial, "Portátil", marca, modelo, cpu, gpu, ram, disco, "Windows 11"), "tecnico-demo");
    }
}
