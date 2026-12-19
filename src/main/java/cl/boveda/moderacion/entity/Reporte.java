package cl.boveda.moderacion.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Guarda una copia del contenido reportado para revisarlo aunque luego se edite o elimine. */
@Entity
@Table(name = "reportes")
@Getter
@Setter
@NoArgsConstructor
public class Reporte {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_contenido", nullable = false, length = 20)
    private TipoContenido tipoContenido;

    @Column(name = "contenido_id", nullable = false)
    private Long contenidoId;

    @Column(name = "tema_id", nullable = false)
    private Long temaId;

    @Column(name = "titulo_tema", nullable = false, length = 150)
    private String tituloTema;

    @Column(nullable = false, length = 200)
    private String extracto;

    @Column(name = "autor_id", nullable = false)
    private Long autorId;

    @Column(name = "autor_nombre", nullable = false, length = 30)
    private String autorNombre;

    @Column(name = "reportante_id", nullable = false)
    private Long reportanteId;

    @Column(name = "reportante_nombre", nullable = false, length = 30)
    private String reportanteNombre;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "norma_id", nullable = false)
    private Norma norma;

    @Column(length = 500)
    private String detalle;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoReporte estado = EstadoReporte.PENDIENTE;

    @Column(name = "moderador_nombre", length = 30)
    private String moderadorNombre;

    @Column(length = 500)
    private String resolucion;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_resolucion")
    private LocalDateTime fechaResolucion;

    @PrePersist
    void alCrear() {
        if (fechaCreacion == null) {
            fechaCreacion = LocalDateTime.now();
        }
    }

    public void cerrar(EstadoReporte nuevo, String moderador, String texto) {
        estado = nuevo;
        moderadorNombre = moderador;
        resolucion = texto;
        fechaResolucion = LocalDateTime.now();
    }
}
