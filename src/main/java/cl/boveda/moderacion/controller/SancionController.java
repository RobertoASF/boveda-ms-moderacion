package cl.boveda.moderacion.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import cl.boveda.moderacion.comun.RespuestaApi;
import cl.boveda.moderacion.dto.SancionRequest;
import cl.boveda.moderacion.dto.SancionResponse;
import cl.boveda.moderacion.seguridad.UsuarioToken;
import cl.boveda.moderacion.service.SancionService;

@RestController
@RequestMapping("/api/moderacion/sanciones")
public class SancionController {

    private final SancionService servicio;

    public SancionController(SancionService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/mias")
    public RespuestaApi<List<SancionResponse>> misSanciones(@AuthenticationPrincipal Jwt jwt) {
        return RespuestaApi.ok(servicio.listar(UsuarioToken.desde(jwt).id()));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('MODERADOR', 'ADMIN')")
    public RespuestaApi<List<SancionResponse>> listar(@RequestParam(required = false) Long usuarioId) {
        return RespuestaApi.ok(servicio.listar(usuarioId));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('MODERADOR', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public RespuestaApi<SancionResponse> sancionar(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody SancionRequest datos) {
        return RespuestaApi.ok("Sanción aplicada", servicio.sancionar(datos, UsuarioToken.desde(jwt), null));
    }

    @PostMapping("/{id}/levantar")
    @PreAuthorize("hasAnyRole('MODERADOR', 'ADMIN')")
    public RespuestaApi<SancionResponse> levantar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return RespuestaApi.ok("Sanción levantada", servicio.levantar(id, UsuarioToken.desde(jwt)));
    }
}
