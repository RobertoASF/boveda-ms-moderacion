package cl.boveda.moderacion.dto;

import cl.boveda.moderacion.entity.TipoSancion;

public record NormaResponse(Long id, String codigo, String titulo, String descripcion, TipoSancion sancionSugerida,
                            boolean activa) {
}
