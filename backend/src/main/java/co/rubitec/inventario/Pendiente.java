package co.rubitec.inventario;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "pendientes", indexes = @Index(name = "idx_pendiente_equipo", columnList = "equipo_id,cerrado"))
public class Pendiente {
    @Id @Column(length = 50) public String idPendiente;
    @Column(name = "equipo_id", nullable = false, length = 20) public String idRubitec;
    @com.fasterxml.jackson.annotation.JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equipo_id", insertable = false, updatable = false,
        foreignKey = @ForeignKey(name = "fk_pendiente_equipo"))
    private Equipo equipo;
    @Column(nullable = false, length = 500) public String falla;
    @Column(nullable = false, length = 500) public String accion;
    @Column(nullable = false, length = 100) public String responsable;
    public boolean cerrado;
    public Instant fechaApertura;
    public Instant fechaCierre;
    @Column(length = 1000) public String accionRealizada;
    public Pendiente() {}
    public Pendiente(String equipo, String falla, String accion, String responsable) {
        this.idPendiente = "PED-" + UUID.randomUUID();
        this.idRubitec = equipo;
        this.falla = falla;
        this.accion = accion;
        this.responsable = responsable;
        this.fechaApertura = Instant.now();
    }
}
