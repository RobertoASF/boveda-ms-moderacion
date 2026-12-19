package cl.boveda.moderacion.cliente;

import cl.boveda.moderacion.entity.TipoContenido;

public record ContenidoForo(TipoContenido tipo, Long id, Long temaId, String titulo, String extracto,
                            Long autorId, String autorNombre, String visibilidad) {
}
