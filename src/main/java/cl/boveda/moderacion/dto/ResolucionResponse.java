package cl.boveda.moderacion.dto;

public record ResolucionResponse(ReporteResponse reporte, int reportesCerrados, SancionResponse sancion) {
}
