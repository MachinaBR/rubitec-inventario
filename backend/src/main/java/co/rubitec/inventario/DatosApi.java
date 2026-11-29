package co.rubitec.inventario;

import jakarta.validation.constraints.*;
import co.rubitec.inventario.ReglasInventario.*;
import java.util.List;

public final class DatosApi {
    private DatosApi() {}
    public record CrearEquipo(
        @NotBlank @Pattern(regexp = "RBT-[0-9]{5,8}") String idRubitec,
        @NotBlank @Size(max = 100) String serial,
        @NotBlank @Size(max = 60) String tipo,
        @NotBlank @Size(max = 80) String marca,
        @NotBlank @Size(max = 100) String modelo,
        @Size(max = 160) String procesador, @Size(max = 160) String graficos,
        @Min(0) @Max(2048) Integer ramGb,
        @Size(max = 160) String almacenamiento, @Size(max = 100) String sistemaOperativo) {}

    public record EditarEquipo(
        @NotNull @PositiveOrZero Long version,
        @NotBlank @Size(max = 100) String serial,
        @NotBlank @Size(max = 60) String tipo,
        @NotBlank @Size(max = 80) String marca,
        @NotBlank @Size(max = 100) String modelo,
        @Size(max = 160) String procesador, @Size(max = 160) String graficos,
        @Min(0) @Max(2048) Integer ramGb,
        @Size(max = 160) String almacenamiento, @Size(max = 100) String sistemaOperativo) {}

    public record Movimiento(
        @NotBlank String idRubitec, @NotNull TipoMovimiento tipo,
        @NotNull @Min(1) @Max(1) Integer cantidad,
        @NotBlank @Size(max = 120) String empresa,
        @NotBlank @Size(max = 120) String entrega,
        @NotBlank @Size(max = 120) String recibe,
        @Size(max = 120) String documento,
        @Size(max = 1000) String observaciones) {}

    public record Revision(@NotNull EstadoTecnico estado,
                           @NotBlank @Size(max = 1800) String pruebas,
                           @NotBlank @Size(max = 1000) String hallazgos) {}
    public record AbrirPendiente(@NotBlank @Size(max = 500) String falla,
                                 @NotBlank @Size(max = 500) String accion,
                                 @NotBlank @Size(max = 100) String responsable) {}
    public record CerrarPendiente(@NotBlank @Size(max = 1000) String accionRealizada) {}
    public record Ficha(Equipo equipo, int stock, boolean disponible,
                        long pendientesAbiertos, List<Pendiente> pendientes) {}
    public record Resumen(long total, long enBodega, long alquilados,
                          long disponibles, long pendientesRevision, long conFalla, long dadosDeBaja) {}
}
