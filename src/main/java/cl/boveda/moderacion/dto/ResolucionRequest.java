package cl.boveda.moderacion.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import cl.boveda.moderacion.entity.TipoSancion;

/** sancion y dias son opcionales: solo aplican al ocultar el contenido. */
public record ResolucionRequest(
    @NotNull(message = "Indica la acción")
    AccionReporte accion,

    TipoSancion sancion,

    Integer dias,

    @NotBlank(message = "Explica la resolución")
    @Size(max = 500, message = "La resolución admite hasta 500 caracteres")
    String comentario) {
}
