package cl.boveda.moderacion.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import cl.boveda.moderacion.entity.TipoContenido;

public record ReporteRequest(
    @NotNull(message = "Indica si reportas un tema o un comentario")
    TipoContenido tipoContenido,

    @NotNull(message = "Indica el contenido reportado")
    @Positive(message = "El contenido no es válido")
    Long contenidoId,

    @NotNull(message = "Elige la norma que se infringe")
    Long normaId,

    @Size(max = 500, message = "El detalle admite hasta 500 caracteres")
    String detalle) {
}
