package cl.boveda.moderacion.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import cl.boveda.moderacion.entity.EstadoReporte;
import cl.boveda.moderacion.entity.Norma;
import cl.boveda.moderacion.entity.Reporte;
import cl.boveda.moderacion.entity.Sancion;
import cl.boveda.moderacion.entity.TipoContenido;
import cl.boveda.moderacion.entity.TipoSancion;
import cl.boveda.moderacion.soporte.Datos;

@DataJpaTest
@ActiveProfiles("test")
class ModeracionRepositoryTest {

    @Autowired
    private NormaRepository normas;
    @Autowired
    private ReporteRepository reportes;
    @Autowired
    private SancionRepository sanciones;

    @BeforeEach
    void preparar() {
        Norma respeto = normas.save(Datos.norma(null, "N-01"));
        Norma spam = Datos.norma(null, "N-02");
        spam.setActiva(false);
        normas.save(spam);

        guardarReporte(respeto, 3L, EstadoReporte.PENDIENTE);
        guardarReporte(respeto, 4L, EstadoReporte.PENDIENTE);
        guardarReporte(spam, 3L, EstadoReporte.DESCARTADO);

        Sancion activa = Datos.sancion(null, TipoSancion.SUSPENSION, LocalDateTime.now().plusDays(3));
        sanciones.save(activa);
        Sancion levantada = Datos.sancion(null, TipoSancion.ADVERTENCIA, null);
        levantada.setActiva(false);
        sanciones.save(levantada);
    }

    private void guardarReporte(Norma norma, Long reportanteId, EstadoReporte estado) {
        Reporte reporte = Datos.reporte(null, reportanteId);
        reporte.setNorma(norma);
        reporte.setEstado(estado);
        reporte.setFechaCreacion(null);
        reportes.save(reporte);
    }

    @Test
    void consultaNormas() {
        assertThat(normas.findByActivaTrueOrderByCodigoAsc()).extracting(Norma::getCodigo).containsExactly("N-01");
        assertThat(normas.findAllByOrderByCodigoAsc()).extracting(Norma::getCodigo).containsExactly("N-01", "N-02");
        assertThat(normas.existsByCodigo("N-02")).isTrue();
    }

    @Test
    void consultaReportesPorContenidoReportanteYEstado() {
        assertThat(reportes.findByTipoContenidoAndContenidoIdAndEstado(TipoContenido.COMENTARIO, 5L, EstadoReporte.PENDIENTE))
            .hasSize(2);
        assertThat(reportes.existsByTipoContenidoAndContenidoIdAndReportanteIdAndEstado(TipoContenido.COMENTARIO, 5L, 3L,
            EstadoReporte.PENDIENTE)).isTrue();
        assertThat(reportes.findByReportanteIdOrderByIdDesc(3L)).hasSize(2);
        assertThat(reportes.countByEstado(EstadoReporte.DESCARTADO)).isEqualTo(1);
        assertThat(reportes.findByEstadoOrderByIdAsc(EstadoReporte.PENDIENTE).getFirst().getFechaCreacion()).isNotNull();
    }

    @Test
    void cuentaReportesPorNorma() {
        assertThat(reportes.contarPorNorma()).first().satisfies(fila -> {
            assertThat(fila.getCodigo()).isEqualTo("N-01");
            assertThat(fila.getCantidad()).isEqualTo(2);
        });
    }

    @Test
    void consultaSancionesActivas() {
        assertThat(sanciones.findByActivaTrue()).hasSize(1);
        assertThat(sanciones.findByUsuarioIdAndActivaTrue(20L)).hasSize(1);
        assertThat(sanciones.findByUsuarioIdOrderByIdDesc(20L)).hasSize(2);
        assertThat(sanciones.findAllByOrderByIdDesc()).hasSize(2);
    }
}
