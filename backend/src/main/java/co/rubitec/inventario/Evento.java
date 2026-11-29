package co.rubitec.inventario;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "eventos", indexes = @Index(name = "idx_evento_equipo_fecha", columnList = "equipo_id,fecha"))
public class Evento {
    @Id @Column(length = 50) public String idEvento;
    @Column(name = "equipo_id", nullable = false, length = 20) public String idRubitec;
    @com.fasterxml.jackson.annotation.JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equipo_id", insertable = false, updatable = false,
        foreignKey = @ForeignKey(name = "fk_evento_equipo"))
    private Equipo equipo;
    @Column(nullable = false) public Instant fecha;
    @Column(nullable = false, length = 40) public String tipo;
    @Column(nullable = false, length = 100) public String usuario;
    @Column(nullable = false, length = 3000) public String detalle;
    public Integer cantidad;
    @Column(length = 120) public String empresa;
    @Column(length = 120) public String entrega;
    @Column(length = 120) public String recibe;
    @Column(length = 120) public String documento;
    @Column(length = 60) public String origen;
    @Column(length = 60) public String destino;
    public Evento() {}
    public Evento(String equipo, String tipo, String usuario, String detalle) {
        this.idEvento = "EVT-" + UUID.randomUUID();
        this.idRubitec = equipo;
        this.fecha = Instant.now();
        this.tipo = tipo;
        this.usuario = usuario;
        this.detalle = detalle;
    }
}
