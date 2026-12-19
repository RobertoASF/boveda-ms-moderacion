package cl.boveda.moderacion.cliente;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClient.RequestHeadersSpec;

import cl.boveda.moderacion.comun.ReglaNegocioException;
import cl.boveda.moderacion.entity.TipoContenido;

/** Llama a los endpoints internos de ms-foro para revisar contenido y aplicar sanciones. */
@Component
public class ForoCliente {

    static final String CABECERA = "X-Clave-Interna";
    private static final ParameterizedTypeReference<RespuestaRemota<ContenidoForo>> TIPO_CONTENIDO =
        new ParameterizedTypeReference<>() { };
    private static final ParameterizedTypeReference<RespuestaRemota<Object>> TIPO_SIMPLE =
        new ParameterizedTypeReference<>() { };

    private final RestClient cliente;
    private final String claveInterna;

    @Autowired
    public ForoCliente(@Value("${servicio.foro-url}") String url, @Value("${servicio.clave-interna}") String claveInterna) {
        this(RestClient.builder().baseUrl(url), claveInterna);
    }

    ForoCliente(RestClient.Builder constructor, String claveInterna) {
        this.cliente = constructor.build();
        this.claveInterna = claveInterna;
    }

    public ContenidoForo obtenerContenido(TipoContenido tipo, Long id) {
        return ejecutar(cliente.get().uri("/interno/foro/contenido/{tipo}/{id}", tipo, id), TIPO_CONTENIDO);
    }

    public void ocultar(TipoContenido tipo, Long id) {
        ejecutar(cliente.patch().uri("/interno/foro/contenido/{tipo}/{id}/visibilidad", tipo, id)
            .contentType(MediaType.APPLICATION_JSON)
            .body(Map.of("visibilidad", "OCULTO")), TIPO_SIMPLE);
    }

    /** hasta = null restringe de forma permanente. */
    public void restringir(Long usuarioId, LocalDateTime hasta, String motivo, boolean ocultarContenido) {
        Map<String, Object> cuerpo = new HashMap<>();
        cuerpo.put("hasta", hasta);
        cuerpo.put("motivo", motivo);
        cuerpo.put("ocultarContenido", ocultarContenido);
        ejecutar(cliente.put().uri("/interno/foro/restricciones/{usuarioId}", usuarioId)
            .contentType(MediaType.APPLICATION_JSON)
            .body(cuerpo), TIPO_SIMPLE);
    }

    public void levantar(Long usuarioId) {
        ejecutar(cliente.delete().uri("/interno/foro/restricciones/{usuarioId}", usuarioId), TIPO_SIMPLE);
    }

    private <T> T ejecutar(RequestHeadersSpec<?> peticion, ParameterizedTypeReference<RespuestaRemota<T>> tipo) {
        try {
            return peticion.header(CABECERA, claveInterna)
                .exchange((solicitud, respuesta) -> {
                    HttpStatus estado = HttpStatus.valueOf(respuesta.getStatusCode().value());
                    RespuestaRemota<T> cuerpo = respuesta.bodyTo(tipo);
                    if (estado.is2xxSuccessful() && cuerpo != null) {
                        return cuerpo.datos();
                    }
                    throw traducirError(estado, cuerpo);
                });
        } catch (ResourceAccessException ex) {
            throw new ReglaNegocioException("El foro no está disponible, intenta en unos minutos",
                HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    /** Los errores de negocio del foro (contenido inexistente, datos inválidos) llegan tal cual al cliente. */
    private static ReglaNegocioException traducirError(HttpStatus estado, RespuestaRemota<?> cuerpo) {
        boolean errorDeNegocio = estado == HttpStatus.NOT_FOUND || estado == HttpStatus.BAD_REQUEST
            || estado == HttpStatus.CONFLICT;
        if (errorDeNegocio && cuerpo != null && cuerpo.mensaje() != null) {
            return new ReglaNegocioException(cuerpo.mensaje(), estado);
        }
        return new ReglaNegocioException("El foro respondió con un error inesperado", HttpStatus.BAD_GATEWAY);
    }
}
