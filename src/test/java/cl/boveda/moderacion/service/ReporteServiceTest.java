package cl.boveda.moderacion.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import cl.boveda.moderacion.cliente.ContenidoForo;
import cl.boveda.moderacion.cliente.ForoCliente;
import cl.boveda.moderacion.comun.RecursoNoEncontradoException;
import cl.boveda.moderacion.dto.AccionReporte;
import cl.boveda.moderacion.dto.ReporteRequest;
import cl.boveda.moderacion.dto.ResolucionRequest;
import cl.boveda.moderacion.dto.SancionRequest;
import cl.boveda.moderacion.dto.SancionResponse;
import cl.boveda.moderacion.entity.EstadoReporte;
import cl.boveda.moderacion.entity.Reporte;
import cl.boveda.moderacion.entity.TipoContenido;
import cl.boveda.moderacion.entity.TipoSancion;
import cl.boveda.moderacion.repository.ReporteRepository;
import cl.boveda.moderacion.repository.ReporteRepository.ConteoNorma;
import cl.boveda.moderacion.soporte.Datos;

@ExtendWith(MockitoExtension.class)
class ReporteServiceTest {

    private static final ReporteRequest DATOS = new ReporteRequest(TipoContenido.COMENTARIO, 5L, 1L, "  Me insultó  ");

    @Mock
    private ReporteRepository reportes;
    @Mock
    private NormaService normas;
    @Mock
    private SancionService sanciones;
    @Mock
    private ForoCliente foro;
    @InjectMocks
    private ReporteService servicio;

    @Test
    void reportaGuardandoUnaCopiaDelContenido() {
        when(normas.buscarActiva(1L)).thenReturn(Datos.norma(1L, "N-01"));
        when(foro.obtenerContenido(TipoContenido.COMENTARIO, 5L)).thenReturn(Datos.contenido(20L));
        when(reportes.save(any(Reporte.class))).thenAnswer(inv -> inv.getArgument(0));

        var reporte = servicio.reportar(DATOS, Datos.REPORTANTE);

        assertThat(reporte.estado()).isEqualTo(EstadoReporte.PENDIENTE);
        assertThat(reporte.autorId()).isEqualTo(20L);
        assertThat(reporte.tituloTema()).isEqualTo("Mazo de Imperio");
        assertThat(reporte.detalle()).isEqualTo("Me insultó");
        assertThat(reporte.reportanteNombre()).isEqualTo("cliente");
    }

    @Test
    void recortaExtractosLargos() {
        when(normas.buscarActiva(1L)).thenReturn(Datos.norma(1L, "N-01"));
        when(foro.obtenerContenido(TipoContenido.COMENTARIO, 5L)).thenReturn(new ContenidoForo(TipoContenido.COMENTARIO,
            5L, 1L, "Tema", "x".repeat(300), 20L, "infractor", "VISIBLE"));
        when(reportes.save(any(Reporte.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThat(servicio.reportar(DATOS, Datos.REPORTANTE).extracto()).hasSize(ReporteService.LARGO_EXTRACTO);
    }

    @Test
    void noSeReportaElPropioContenidoNiDosVeces() {
        when(normas.buscarActiva(1L)).thenReturn(Datos.norma(1L, "N-01"));
        when(foro.obtenerContenido(TipoContenido.COMENTARIO, 5L)).thenReturn(Datos.contenido(3L));
        assertThatThrownBy(() -> servicio.reportar(DATOS, Datos.REPORTANTE)).hasMessageContaining("propio contenido");

        when(reportes.existsByTipoContenidoAndContenidoIdAndReportanteIdAndEstado(TipoContenido.COMENTARIO, 5L, 3L,
            EstadoReporte.PENDIENTE)).thenReturn(true);
        assertThatThrownBy(() -> servicio.reportar(DATOS, Datos.REPORTANTE)).hasMessageContaining("Ya reportaste");
        verify(reportes, never()).save(any());
    }

    @Test
    void listaReportes() {
        when(reportes.findByReportanteIdOrderByIdDesc(3L)).thenReturn(List.of(Datos.reporte(1L, 3L)));
        when(reportes.findAllByOrderByIdDesc()).thenReturn(List.of(Datos.reporte(1L, 3L), Datos.reporte(2L, 4L)));
        when(reportes.findByEstadoOrderByIdAsc(EstadoReporte.PENDIENTE)).thenReturn(List.of());
        when(reportes.findById(1L)).thenReturn(Optional.of(Datos.reporte(1L, 3L)));

        assertThat(servicio.misReportes(3L)).hasSize(1);
        assertThat(servicio.listar(null)).hasSize(2);
        assertThat(servicio.listar(EstadoReporte.PENDIENTE)).isEmpty();
        assertThat(servicio.obtener(1L).norma().codigo()).isEqualTo("N-01");
    }

    @Test
    void descartarCierraSoloEseReporte() {
        Reporte reporte = Datos.reporte(1L, 3L);
        when(reportes.findById(1L)).thenReturn(Optional.of(reporte));

        var resultado = servicio.resolver(1L, new ResolucionRequest(AccionReporte.DESCARTAR, null, null, " No infringe "),
            Datos.MODERADOR);

        assertThat(resultado.reporte().estado()).isEqualTo(EstadoReporte.DESCARTADO);
        assertThat(resultado.reporte().resolucion()).isEqualTo("No infringe");
        assertThat(resultado.sancion()).isNull();
        verify(foro, never()).ocultar(any(), any());
    }

    @Test
    void unDescarteNoLlevaSancion() {
        when(reportes.findById(1L)).thenReturn(Optional.of(Datos.reporte(1L, 3L)));

        assertThatThrownBy(() -> servicio.resolver(1L,
            new ResolucionRequest(AccionReporte.DESCARTAR, TipoSancion.ADVERTENCIA, null, "x"), Datos.MODERADOR))
            .hasMessageContaining("no lleva sanción");
    }

    @Test
    void ocultarCierraLosReportesDelMismoContenidoYSancionaAlAutor() {
        Reporte reporte = Datos.reporte(1L, 3L);
        Reporte otro = Datos.reporte(2L, 4L);
        when(reportes.findById(1L)).thenReturn(Optional.of(reporte));
        when(reportes.findByTipoContenidoAndContenidoIdAndEstado(TipoContenido.COMENTARIO, 5L, EstadoReporte.PENDIENTE))
            .thenReturn(List.of(reporte, otro));
        SancionResponse sancion = new SancionResponse(50L, 20L, "infractor", TipoSancion.SUSPENSION, "m", 7, null, null,
            1L, "moderador", true, true, null);
        when(sanciones.sancionar(any(SancionRequest.class), eq(Datos.MODERADOR), eq(1L))).thenReturn(sancion);

        var resultado = servicio.resolver(1L,
            new ResolucionRequest(AccionReporte.OCULTAR, TipoSancion.SUSPENSION, 7, "Insultos reiterados"), Datos.MODERADOR);

        verify(foro).ocultar(TipoContenido.COMENTARIO, 5L);
        verify(sanciones).sancionar(new SancionRequest(20L, "infractor", TipoSancion.SUSPENSION, 7,
            "N-01 Respeto entre jugadores: Insultos reiterados"), Datos.MODERADOR, 1L);
        assertThat(resultado.reportesCerrados()).isEqualTo(2);
        assertThat(otro.getEstado()).isEqualTo(EstadoReporte.RESUELTO);
        assertThat(resultado.sancion().id()).isEqualTo(50L);
    }

    @Test
    void ocultarSinSancion() {
        Reporte reporte = Datos.reporte(1L, 3L);
        when(reportes.findById(1L)).thenReturn(Optional.of(reporte));
        when(reportes.findByTipoContenidoAndContenidoIdAndEstado(TipoContenido.COMENTARIO, 5L, EstadoReporte.PENDIENTE))
            .thenReturn(List.of(reporte));

        var resultado = servicio.resolver(1L, new ResolucionRequest(AccionReporte.OCULTAR, null, null, "Spam"), Datos.MODERADOR);

        assertThat(resultado.sancion()).isNull();
        verify(sanciones, never()).sancionar(any(), any(), any());
    }

    @Test
    void noSeResuelveDosVecesNiUnoInexistente() {
        Reporte resuelto = Datos.reporte(1L, 3L);
        resuelto.setEstado(EstadoReporte.RESUELTO);
        when(reportes.findById(1L)).thenReturn(Optional.of(resuelto));
        when(reportes.findById(9L)).thenReturn(Optional.empty());
        ResolucionRequest datos = new ResolucionRequest(AccionReporte.OCULTAR, null, null, "x");

        assertThatThrownBy(() -> servicio.resolver(1L, datos, Datos.MODERADOR)).hasMessageContaining("ya fue resuelto");
        assertThatThrownBy(() -> servicio.resolver(9L, datos, Datos.MODERADOR)).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void resumeReportesYSanciones() {
        ConteoNorma fila = new ConteoNorma() {
            public String getCodigo() {
                return "N-01";
            }

            public Long getCantidad() {
                return 4L;
            }
        };
        when(reportes.countByEstado(EstadoReporte.PENDIENTE)).thenReturn(2L);
        when(reportes.countByEstado(EstadoReporte.RESUELTO)).thenReturn(3L);
        when(reportes.countByEstado(EstadoReporte.DESCARTADO)).thenReturn(1L);
        when(reportes.contarPorNorma()).thenReturn(List.of(fila));
        when(sanciones.vigentesPorTipo()).thenReturn(Map.of(TipoSancion.BANEO, 1L));

        var resumen = servicio.resumen();

        assertThat(resumen.reportesPendientes()).isEqualTo(2);
        assertThat(resumen.reportesPorNorma()).singleElement().satisfies(c -> assertThat(c.cantidad()).isEqualTo(4));
        assertThat(resumen.sancionesVigentes()).containsEntry(TipoSancion.BANEO, 1L);
    }
}
