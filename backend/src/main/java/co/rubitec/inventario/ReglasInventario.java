package co.rubitec.inventario;

/** Reglas puras: no dependen de Spring, HTTP ni de la base de datos. */
public final class ReglasInventario {
    private ReglasInventario() {}
    public enum Ubicacion { BODEGA, CLIENTE }
    public enum EstadoTecnico { PENDIENTE_REVISION, LISTO, NO_LISTO }
    public enum TipoMovimiento { SALIDA, DEVOLUCION }

    public static int stock(boolean activo, Ubicacion ubicacion) {
        return activo && ubicacion == Ubicacion.BODEGA ? 1 : 0;
    }

    public static boolean disponible(boolean activo, Ubicacion ubicacion,
                                     EstadoTecnico estado, long pendientesAbiertos) {
        return stock(activo, ubicacion) == 1 && estado == EstadoTecnico.LISTO && pendientesAbiertos == 0;
    }

    public static void validarMovimiento(boolean activo, Ubicacion ubicacion,
                                         EstadoTecnico estado, long pendientesAbiertos,
                                         TipoMovimiento tipo, int cantidad) {
        if (cantidad != 1) throw new IllegalArgumentException("Cada ID Rubitec representa una unidad: la cantidad debe ser 1.");
        if (!activo) throw new IllegalArgumentException("El equipo está dado de baja.");
        if (tipo == TipoMovimiento.SALIDA && !disponible(activo, ubicacion, estado, pendientesAbiertos))
            throw new IllegalArgumentException("Stock disponible insuficiente: el equipo debe estar en bodega, listo y sin pendientes abiertos.");
        if (tipo == TipoMovimiento.DEVOLUCION && ubicacion != Ubicacion.CLIENTE)
            throw new IllegalArgumentException("No se puede devolver un equipo que ya está en bodega.");
    }

    public static void validarRevision(boolean activo, Ubicacion ubicacion,
                                       EstadoTecnico resultado, long pendientesAbiertos) {
        if (!activo || ubicacion != Ubicacion.BODEGA)
            throw new IllegalArgumentException("Solo se revisan equipos activos que estén en bodega.");
        if (resultado == EstadoTecnico.PENDIENTE_REVISION)
            throw new IllegalArgumentException("La revisión debe concluir como Listo o No listo.");
        if (resultado == EstadoTecnico.LISTO && pendientesAbiertos > 0)
            throw new IllegalArgumentException("Cierra los pendientes abiertos antes de marcar el equipo como listo.");
    }
}
