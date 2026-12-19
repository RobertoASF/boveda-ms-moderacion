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
import cl.boveda.moderacion.dto.ReporteRequest;
import cl.boveda.moderacion.dto.ReporteResponse;
import cl.boveda.moderacion.dto.ResolucionRequest;
import cl.boveda.moderacion.dto.ResolucionResponse;
import cl.boveda.moderacion.dto.ResumenResponse;
import cl.boveda.moderacion.entity.EstadoReporte;
import cl.boveda.moderacion.seguridad.UsuarioToken;
import cl.boveda.moderacion.service.ReporteService;

@RestController
@RequestMapping("/api/moderacion")
public class ReporteController {

    private final ReporteService servicio;

    public ReporteController(ReporteService servicio) {
        this.servicio = servicio;
    }

    @PostMapping("/reportes")
    @ResponseStatus(HttpStatus.CREATED)
    public RespuestaApi<ReporteResponse> reportar(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ReporteRequest datos) {
        return RespuestaApi.ok("Reporte enviado, el equipo de moderación lo revisará", servicio.reportar(datos, UsuarioToken.desde(jwt)));
    }

    @GetMapping("/reportes/mios")
    public RespuestaApi<List<ReporteResponse>> misReportes(@AuthenticationPrincipal Jwt jwt) {
        return RespuestaApi.ok(servicio.misReportes(UsuarioToken.desde(jwt).id()));
    }

    @GetMapping("/reportes")
    @PreAuthorize("hasAnyRole('MODERADOR', 'ADMIN')")
    public RespuestaApi<List<ReporteResponse>> listar(@RequestParam(required = false) EstadoReporte estado) {
        return RespuestaApi.ok(servicio.listar(estado));
    }

    @GetMapping("/reportes/{id}")
    @PreAuthorize("hasAnyRole('MODERADOR', 'ADMIN')")
    public RespuestaApi<ReporteResponse> obtener(@PathVariable Long id) {
        return RespuestaApi.ok(servicio.obtener(id));
    }

    @PostMapping("/reportes/{id}/resolver")
    @PreAuthorize("hasAnyRole('MODERADOR', 'ADMIN')")
    public RespuestaApi<ResolucionResponse> resolver(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                                     @Valid @RequestBody ResolucionRequest datos) {
        return RespuestaApi.ok("Reporte resuelto", servicio.resolver(id, datos, UsuarioToken.desde(jwt)));
    }

    @GetMapping("/resumen")
    @PreAuthorize("hasAnyRole('MODERADOR', 'ADMIN')")
    public RespuestaApi<ResumenResponse> resumen() {
        return RespuestaApi.ok(servicio.resumen());
    }
}
