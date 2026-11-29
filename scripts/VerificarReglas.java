import co.rubitec.inventario.ReglasInventario;
import co.rubitec.inventario.ReglasInventario.*;

/** Comprobación aislada sin Maven. No sustituye las pruebas de API y base de datos. */
public class VerificarReglas {
    private static int comprobaciones;
    private static void comprobar(boolean condicion) {
        comprobaciones++;
        if (!condicion) throw new AssertionError("Falló la comprobación " + comprobaciones);
    }
    private static void rechaza(Runnable accion) {
        try { accion.run(); } catch (IllegalArgumentException esperado) { comprobar(true); return; }
        throw new AssertionError("La regla debía rechazar la operación.");
    }
    public static void main(String[] args) {
        for (boolean activo : new boolean[]{true, false})
            for (Ubicacion lugar : Ubicacion.values())
                for (EstadoTecnico estado : EstadoTecnico.values())
                    for (int pendientes : new int[]{0, 1, 3}) {
                        boolean disponible = activo && lugar == Ubicacion.BODEGA && estado == EstadoTecnico.LISTO && pendientes == 0;
                        comprobar(ReglasInventario.stock(activo, lugar) == (activo && lugar == Ubicacion.BODEGA ? 1 : 0));
                        comprobar(ReglasInventario.disponible(activo, lugar, estado, pendientes) == disponible);
                        Runnable salida = () -> ReglasInventario.validarMovimiento(activo, lugar, estado, pendientes, TipoMovimiento.SALIDA, 1);
                        if (disponible) { salida.run(); comprobar(true); } else rechaza(salida);
                        Runnable devolucion = () -> ReglasInventario.validarMovimiento(activo, lugar, estado, pendientes, TipoMovimiento.DEVOLUCION, 1);
                        if (activo && lugar == Ubicacion.CLIENTE) { devolucion.run(); comprobar(true); } else rechaza(devolucion);
                    }
        for (int cantidad : new int[]{-2, -1, 0, 2, 10}) rechaza(() -> ReglasInventario.validarMovimiento(true, Ubicacion.BODEGA, EstadoTecnico.LISTO, 0, TipoMovimiento.SALIDA, cantidad));
        rechaza(() -> ReglasInventario.validarRevision(true, Ubicacion.CLIENTE, EstadoTecnico.LISTO, 0));
        rechaza(() -> ReglasInventario.validarRevision(false, Ubicacion.BODEGA, EstadoTecnico.LISTO, 0));
        rechaza(() -> ReglasInventario.validarRevision(true, Ubicacion.BODEGA, EstadoTecnico.PENDIENTE_REVISION, 0));
        rechaza(() -> ReglasInventario.validarRevision(true, Ubicacion.BODEGA, EstadoTecnico.LISTO, 1));
        ReglasInventario.validarRevision(true, Ubicacion.BODEGA, EstadoTecnico.NO_LISTO, 1); comprobar(true);
        ReglasInventario.validarRevision(true, Ubicacion.BODEGA, EstadoTecnico.LISTO, 0); comprobar(true);
        System.out.println(comprobaciones + " comprobaciones de reglas completadas correctamente.");
    }
}
