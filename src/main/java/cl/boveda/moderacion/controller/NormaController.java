package cl.boveda.moderacion.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import cl.boveda.moderacion.comun.RespuestaApi;
import cl.boveda.moderacion.dto.NormaRequest;
import cl.boveda.moderacion.dto.NormaResponse;
import cl.boveda.moderacion.seguridad.UsuarioToken;
import cl.boveda.moderacion.service.NormaService;

@RestController
@RequestMapping("/api/moderacion/normas")
public class NormaController {

    private final NormaService servicio;

    public NormaController(NormaService servicio) {
        this.servicio = servicio;
    }

    /** Público: las normas se muestran en el foro y en el formulario de reporte. */
    @GetMapping
    public RespuestaApi<List<NormaResponse>> listar(@RequestParam(defaultValue = "false") boolean incluirInactivas,
                                                    Authentication autenticacion) {
        boolean esAdmin = autenticacion != null && autenticacion.getPrincipal() instanceof Jwt jwt
            && UsuarioToken.desde(jwt).tieneRol("ADMIN");
        return RespuestaApi.ok(servicio.listar(incluirInactivas && esAdmin));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public RespuestaApi<NormaResponse> crear(@Valid @RequestBody NormaRequest datos) {
        return RespuestaApi.ok("Norma creada", servicio.crear(datos));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public RespuestaApi<NormaResponse> actualizar(@PathVariable Long id, @Valid @RequestBody NormaRequest datos) {
        return RespuestaApi.ok("Norma actualizada", servicio.actualizar(id, datos));
    }
}
