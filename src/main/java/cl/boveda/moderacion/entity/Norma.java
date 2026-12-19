package cl.boveda.moderacion.entity;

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
@Table(name = "normas")
@Getter
@Setter
@NoArgsConstructor
public class Norma {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String codigo;

    @Column(nullable = false, length = 100)
    private String titulo;

    @Column(nullable = false, length = 500)
    private String descripcion;

    /** Sanción que se sugiere al moderador cuando un reporte por esta norma es válido. */
    @Enumerated(EnumType.STRING)
    @Column(name = "sancion_sugerida", nullable = false, length = 20)
    private TipoSancion sancionSugerida;

    @Column(nullable = false)
    private boolean activa = true;
}
