package cl.boveda.moderacion.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import cl.boveda.moderacion.entity.TipoSancion;

public record NormaRequest(
    @NotBlank(message = "El código es obligatorio")
    @Pattern(regexp = "^[A-Z0-9-]{2,20}$", message = "Usa de 2 a 20 mayúsculas, números o guiones")
    String codigo,

    @NotBlank(message = "El título es obligatorio")
    @Size(min = 3, max = 100, message = "El título debe tener entre 3 y 100 caracteres")
    String titulo,

    @NotBlank(message = "La descripción es obligatoria")
    @Size(max = 500, message = "La descripción admite hasta 500 caracteres")
    String descripcion,

    @NotNull(message = "Indica la sanción sugerida")
    TipoSancion sancionSugerida,

    Boolean activa) {
}
