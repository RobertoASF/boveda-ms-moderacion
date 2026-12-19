package cl.boveda.moderacion.mapper;

import java.time.LocalDateTime;

import cl.boveda.moderacion.dto.NormaResponse;
import cl.boveda.moderacion.dto.ReporteResponse;
import cl.boveda.moderacion.dto.SancionResponse;
import cl.boveda.moderacion.entity.Norma;
import cl.boveda.moderacion.entity.Reporte;
import cl.boveda.moderacion.entity.Sancion;

public final class ModeracionMapper {

    private ModeracionMapper() {
    }

    public static NormaResponse aRespuesta(Norma norma) {
        return new NormaResponse(norma.getId(), norma.getCodigo(), norma.getTitulo(), norma.getDescripcion(),
            norma.getSancionSugerida(), norma.isActiva());
    }

    public static ReporteResponse aRespuesta(Reporte reporte) {
        return new ReporteResponse(reporte.getId(), reporte.getTipoContenido(), reporte.getContenidoId(),
            reporte.getTemaId(), reporte.getTituloTema(), reporte.getExtracto(), reporte.getAutorId(),
            reporte.getAutorNombre(), reporte.getReportanteNombre(), aRespuesta(reporte.getNorma()),
            reporte.getDetalle(), reporte.getEstado(), reporte.getModeradorNombre(), reporte.getResolucion(),
            reporte.getFechaCreacion(), reporte.getFechaResolucion());
    }

    public static SancionResponse aRespuesta(Sancion sancion) {
        return new SancionResponse(sancion.getId(), sancion.getUsuarioId(), sancion.getUsuarioNombre(),
            sancion.getTipo(), sancion.getMotivo(), sancion.getDias(), sancion.getInicio(), sancion.getFin(),
            sancion.getReporteId(), sancion.getModeradorNombre(), sancion.isActiva(),
            sancion.bloqueaAhora(LocalDateTime.now()), sancion.getFechaLevantada());
    }

    public static String limpiar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
