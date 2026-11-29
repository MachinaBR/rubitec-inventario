package co.rubitec.inventario;

import jakarta.persistence.*;
import co.rubitec.inventario.ReglasInventario.*;

@Entity
@Table(name = "equipos", uniqueConstraints = @UniqueConstraint(name = "uk_equipo_serial", columnNames = "serial"))
public class Equipo {
    @Id @Column(length = 20) public String idRubitec;
    @Version public Long version;
    @Column(nullable = false, length = 100) public String serial;
    @Column(nullable = false, length = 60) public String tipo;
    @Column(nullable = false, length = 80) public String marca;
    @Column(nullable = false, length = 100) public String modelo;
    @Column(length = 160) public String procesador;
    @Column(length = 160) public String graficos;
    public Integer ramGb;
    @Column(length = 160) public String almacenamiento;
    @Column(length = 100) public String sistemaOperativo;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30)
    public Ubicacion ubicacion = Ubicacion.BODEGA;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30)
    public EstadoTecnico estadoTecnico = EstadoTecnico.PENDIENTE_REVISION;
    @Column(nullable = false) public boolean activo = true;
    @Column(length = 120) public String empresaActual;
    public Equipo() {}
}
