package cl.boveda.moderacion.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "sanciones")
@Getter
@Setter
@NoArgsConstructor
public class Sancion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(name = "usuario_nombre", nullable = false, length = 30)
    private String usuarioNombre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoSancion tipo;

    @Column(nullable = false, length = 500)
    private String motivo;

    private Integer dias;

    @Column(nullable = false)
    private LocalDateTime inicio;

    /** null en advertencias y baneos. */
    private LocalDateTime fin;

    @Column(name = "reporte_id")
    private Long reporteId;

    @Column(name = "moderador_nombre", nullable = false, length = 30)
    private String moderadorNombre;

    @Column(nullable = false)
    private boolean activa = true;

    @Column(name = "fecha_levantada")
    private LocalDateTime fechaLevantada;

    /** Una sanción bloquea mientras está activa y no ha vencido. Las advertencias nunca bloquean. */
    public boolean bloqueaAhora(LocalDateTime ahora) {
        return activa && tipo != TipoSancion.ADVERTENCIA && (fin == null || fin.isAfter(ahora));
    }
}
