package cl.boveda.moderacion.dto;

import java.time.LocalDateTime;

import cl.boveda.moderacion.entity.EstadoReporte;
import cl.boveda.moderacion.entity.TipoContenido;

public record ReporteResponse(Long id, TipoContenido tipoContenido, Long contenidoId, Long temaId, String tituloTema,
                              String extracto, Long autorId, String autorNombre, String reportanteNombre,
                              NormaResponse norma, String detalle, EstadoReporte estado, String moderadorNombre,
                              String resolucion, LocalDateTime fechaCreacion, LocalDateTime fechaResolucion) {
}
