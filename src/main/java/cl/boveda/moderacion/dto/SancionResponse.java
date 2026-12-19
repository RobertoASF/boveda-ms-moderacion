package cl.boveda.moderacion.dto;

import java.time.LocalDateTime;

import cl.boveda.moderacion.entity.TipoSancion;

public record SancionResponse(Long id, Long usuarioId, String usuarioNombre, TipoSancion tipo, String motivo,
                              Integer dias, LocalDateTime inicio, LocalDateTime fin, Long reporteId,
                              String moderadorNombre, boolean activa, boolean vigente, LocalDateTime fechaLevantada) {
}
