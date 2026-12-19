package cl.boveda.moderacion.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import cl.boveda.moderacion.entity.TipoSancion;

public record SancionRequest(
    @NotNull(message = "Indica el usuario")
    @Positive(message = "El usuario no es válido")
    Long usuarioId,

    @NotBlank(message = "Indica el nombre de usuario")
    @Size(max = 30, message = "El nombre de usuario admite hasta 30 caracteres")
    String usuarioNombre,

    @NotNull(message = "Indica el tipo de sanción")
    TipoSancion tipo,

    Integer dias,

    @NotBlank(message = "El motivo es obligatorio")
    @Size(max = 500, message = "El motivo admite hasta 500 caracteres")
    String motivo) {
}
