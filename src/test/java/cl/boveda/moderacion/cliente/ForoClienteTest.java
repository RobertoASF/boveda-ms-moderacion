package cl.boveda.moderacion.cliente;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.io.IOException;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import cl.boveda.moderacion.comun.ReglaNegocioException;
import cl.boveda.moderacion.entity.TipoContenido;

class ForoClienteTest {

    private static final String OK = "{\"exito\":true,\"mensaje\":\"ok\",\"datos\":null}";

    private MockRestServiceServer servidor;
    private ForoCliente cliente;

    @BeforeEach
    void preparar() {
        RestClient.Builder constructor = RestClient.builder().baseUrl("http://foro");
        servidor = MockRestServiceServer.bindTo(constructor).build();
        cliente = new ForoCliente(constructor, "clave-de-prueba");
    }

    @Test
    void obtieneElContenidoReportado() {
        servidor.expect(requestTo("http://foro/interno/foro/contenido/COMENTARIO/5"))
            .andExpect(method(HttpMethod.GET))
            .andExpect(header(ForoCliente.CABECERA, "clave-de-prueba"))
            .andRespond(withSuccess("""
                {"exito":true,"mensaje":"ok","datos":{"tipo":"COMENTARIO","id":5,"temaId":1,"titulo":"Mazo",
                 "extracto":"texto","autorId":20,"autorNombre":"infractor","visibilidad":"VISIBLE"}}
                """, MediaType.APPLICATION_JSON));

        ContenidoForo contenido = cliente.obtenerContenido(TipoContenido.COMENTARIO, 5L);

        assertThat(contenido.autorId()).isEqualTo(20L);
        assertThat(contenido.temaId()).isEqualTo(1L);
    }

    @Test
    void ocultaRestringeYLevanta() {
        servidor.expect(requestTo("http://foro/interno/foro/contenido/TEMA/1/visibilidad"))
            .andExpect(method(HttpMethod.PATCH))
            .andExpect(content().json("{\"visibilidad\":\"OCULTO\"}"))
            .andRespond(withSuccess(OK, MediaType.APPLICATION_JSON));
        servidor.expect(requestTo("http://foro/interno/foro/restricciones/20"))
            .andExpect(method(HttpMethod.PUT))
            .andExpect(content().json("{\"hasta\":\"2099-01-31T18:00:00\",\"motivo\":\"Spam\",\"ocultarContenido\":false}"))
            .andRespond(withSuccess(OK, MediaType.APPLICATION_JSON));
        servidor.expect(requestTo("http://foro/interno/foro/restricciones/20"))
            .andExpect(method(HttpMethod.DELETE))
            .andRespond(withSuccess(OK, MediaType.APPLICATION_JSON));

        cliente.ocultar(TipoContenido.TEMA, 1L);
        cliente.restringir(20L, LocalDateTime.of(2099, 1, 31, 18, 0), "Spam", false);
        cliente.levantar(20L);

        servidor.verify();
    }

    @Test
    void unContenidoInexistenteConservaElMensajeDelForo() {
        servidor.expect(requestTo("http://foro/interno/foro/contenido/TEMA/9"))
            .andRespond(withStatus(HttpStatus.NOT_FOUND).contentType(MediaType.APPLICATION_JSON)
                .body("{\"exito\":false,\"mensaje\":\"Tema con id 9 no existe\",\"datos\":null}"));

        assertThatThrownBy(() -> cliente.obtenerContenido(TipoContenido.TEMA, 9L))
            .isInstanceOfSatisfying(ReglaNegocioException.class, ex -> {
                assertThat(ex.getEstado()).isEqualTo(HttpStatus.NOT_FOUND);
                assertThat(ex.getMessage()).isEqualTo("Tema con id 9 no existe");
            });
    }

    @Test
    void unErrorDelForoOSinMensajeEs502() {
        servidor.expect(requestTo("http://foro/interno/foro/restricciones/20"))
            .andRespond(withServerError().contentType(MediaType.APPLICATION_JSON).body("{\"exito\":false,\"mensaje\":\"x\",\"datos\":null}"));
        servidor.expect(requestTo("http://foro/interno/foro/restricciones/20"))
            .andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON)
                .body("{\"exito\":false,\"mensaje\":null,\"datos\":null}"));

        assertThatThrownBy(() -> cliente.levantar(20L)).isInstanceOfSatisfying(ReglaNegocioException.class,
            ex -> assertThat(ex.getEstado()).isEqualTo(HttpStatus.BAD_GATEWAY));
        assertThatThrownBy(() -> cliente.levantar(20L)).isInstanceOfSatisfying(ReglaNegocioException.class,
            ex -> assertThat(ex.getEstado()).isEqualTo(HttpStatus.BAD_GATEWAY));
    }

    @Test
    void siElForoNoRespondeEs503() {
        servidor.expect(requestTo("http://foro/interno/foro/restricciones/20"))
            .andRespond(request -> {
                throw new IOException("sin conexión");
            });

        assertThatThrownBy(() -> cliente.levantar(20L)).isInstanceOfSatisfying(ReglaNegocioException.class,
            ex -> assertThat(ex.getEstado()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
    }

    @Test
    void elConstructorDeProduccionUsaLaUrl() {
        assertThat(new ForoCliente("http://localhost:8084", "clave")).isNotNull();
    }
}
