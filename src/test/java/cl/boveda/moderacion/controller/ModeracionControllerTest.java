package cl.boveda.moderacion.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import cl.boveda.moderacion.config.SeguridadConfig;
import cl.boveda.moderacion.dto.NormaRequest;
import cl.boveda.moderacion.dto.ReporteRequest;
import cl.boveda.moderacion.dto.ResolucionRequest;
import cl.boveda.moderacion.dto.ResolucionResponse;
import cl.boveda.moderacion.dto.ResumenResponse;
import cl.boveda.moderacion.dto.SancionRequest;
import cl.boveda.moderacion.entity.EstadoReporte;
import cl.boveda.moderacion.entity.TipoSancion;
import cl.boveda.moderacion.mapper.ModeracionMapper;
import cl.boveda.moderacion.seguridad.UsuarioToken;
import cl.boveda.moderacion.service.NormaService;
import cl.boveda.moderacion.service.ReporteService;
import cl.boveda.moderacion.service.SancionService;
import cl.boveda.moderacion.soporte.Datos;
import cl.boveda.moderacion.soporte.Tokens;

@WebMvcTest({NormaController.class, ReporteController.class, SancionController.class})
@Import(SeguridadConfig.class)
@ActiveProfiles("test")
class ModeracionControllerTest {

    private static final String REPORTE = "{\"tipoContenido\":\"COMENTARIO\",\"contenidoId\":5,\"normaId\":1,\"detalle\":\"Insulto\"}";
    private static final String NORMA = "{\"codigo\":\"N-05\",\"titulo\":\"Sin spam\",\"descripcion\":\"Texto\",\"sancionSugerida\":\"ADVERTENCIA\"}";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private NormaService normas;
    @MockitoBean
    private ReporteService reportes;
    @MockitoBean
    private SancionService sanciones;

    private static UsuarioToken usuario(long id, String rol) {
        return new UsuarioToken(id, "usuario" + id, rol);
    }

    @Test
    void lasNormasSonPublicasYSoloElAdminVeLasInactivas() throws Exception {
        when(normas.listar(false)).thenReturn(List.of(ModeracionMapper.aRespuesta(Datos.norma(1L, "N-01"))));

        mvc.perform(get("/api/moderacion/normas")).andExpect(status().isOk())
            .andExpect(jsonPath("$.datos[0].codigo").value("N-01"));
        mvc.perform(get("/api/moderacion/normas").param("incluirInactivas", "true").with(Tokens.como(2, "MODERADOR")))
            .andExpect(status().isOk());
        mvc.perform(get("/api/moderacion/normas").param("incluirInactivas", "true").with(Tokens.como(1, "ADMIN")))
            .andExpect(status().isOk());
        verify(normas).listar(true);
    }

    @Test
    void elAdminGestionaNormas() throws Exception {
        var respuesta = ModeracionMapper.aRespuesta(Datos.norma(5L, "N-05"));
        when(normas.crear(any(NormaRequest.class))).thenReturn(respuesta);
        when(normas.actualizar(eq(5L), any(NormaRequest.class))).thenReturn(respuesta);

        mvc.perform(post("/api/moderacion/normas").with(Tokens.como(1, "ADMIN")).contentType(MediaType.APPLICATION_JSON).content(NORMA))
            .andExpect(status().isCreated());
        mvc.perform(put("/api/moderacion/normas/5").with(Tokens.como(1, "ADMIN")).contentType(MediaType.APPLICATION_JSON).content(NORMA))
            .andExpect(status().isOk());
        mvc.perform(post("/api/moderacion/normas").with(Tokens.como(2, "MODERADOR")).contentType(MediaType.APPLICATION_JSON).content(NORMA))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/moderacion/normas").with(Tokens.como(1, "ADMIN")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"codigo\":\"n 5\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.datos.codigo").exists())
            .andExpect(jsonPath("$.datos.sancionSugerida").exists());
    }

    @Test
    void unUsuarioReportaYVeSusReportes() throws Exception {
        var respuesta = ModeracionMapper.aRespuesta(Datos.reporte(1L, 3L));
        when(reportes.reportar(any(ReporteRequest.class), eq(usuario(3, "CLIENTE")))).thenReturn(respuesta);
        when(reportes.misReportes(3L)).thenReturn(List.of(respuesta));

        mvc.perform(post("/api/moderacion/reportes").contentType(MediaType.APPLICATION_JSON).content(REPORTE))
            .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/moderacion/reportes").with(Tokens.como(3, "CLIENTE")).contentType(MediaType.APPLICATION_JSON).content(REPORTE))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.datos.estado").value("PENDIENTE"));
        mvc.perform(get("/api/moderacion/reportes/mios").with(Tokens.como(3, "CLIENTE")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.datos[0].norma.codigo").value("N-01"));
        mvc.perform(post("/api/moderacion/reportes").with(Tokens.como(3, "CLIENTE")).contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.datos.tipoContenido").exists())
            .andExpect(jsonPath("$.datos.normaId").exists());
    }

    @Test
    void laModeracionRevisaYResuelve() throws Exception {
        var reporte = ModeracionMapper.aRespuesta(Datos.reporte(1L, 3L));
        when(reportes.listar(EstadoReporte.PENDIENTE)).thenReturn(List.of(reporte));
        when(reportes.obtener(1L)).thenReturn(reporte);
        when(reportes.resolver(eq(1L), any(ResolucionRequest.class), eq(usuario(2, "MODERADOR"))))
            .thenReturn(new ResolucionResponse(reporte, 2, null));
        when(reportes.resumen()).thenReturn(new ResumenResponse(1, 2, 0, Map.of(TipoSancion.SUSPENSION, 1L), List.of()));

        mvc.perform(get("/api/moderacion/reportes").param("estado", "PENDIENTE").with(Tokens.como(2, "MODERADOR")))
            .andExpect(status().isOk());
        mvc.perform(get("/api/moderacion/reportes/1").with(Tokens.como(2, "MODERADOR"))).andExpect(status().isOk());
        mvc.perform(post("/api/moderacion/reportes/1/resolver").with(Tokens.como(2, "MODERADOR"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"accion\":\"OCULTAR\",\"sancion\":\"SUSPENSION\",\"dias\":7,\"comentario\":\"Insultos\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.datos.reportesCerrados").value(2));
        mvc.perform(get("/api/moderacion/resumen").with(Tokens.como(1, "ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.datos.sancionesVigentes.SUSPENSION").value(1));
    }

    @Test
    void unClienteNoModera() throws Exception {
        mvc.perform(get("/api/moderacion/reportes").with(Tokens.como(3, "CLIENTE"))).andExpect(status().isForbidden());
        mvc.perform(post("/api/moderacion/reportes/1/resolver").with(Tokens.como(3, "CLIENTE"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"accion\":\"DESCARTAR\",\"comentario\":\"x\"}"))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/moderacion/sanciones").with(Tokens.como(3, "CLIENTE")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"usuarioId\":20,\"usuarioNombre\":\"infractor\",\"tipo\":\"ADVERTENCIA\",\"motivo\":\"x\"}"))
            .andExpect(status().isForbidden());
    }

    @Test
    void resolverValidaElCuerpo() throws Exception {
        mvc.perform(post("/api/moderacion/reportes/1/resolver").with(Tokens.como(2, "MODERADOR"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"accion\":\"OTRA\"}"))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/moderacion/reportes/1/resolver").with(Tokens.como(2, "MODERADOR"))
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.datos.accion").exists())
            .andExpect(jsonPath("$.datos.comentario").exists());
    }

    @Test
    void gestionDeSanciones() throws Exception {
        var sancion = ModeracionMapper.aRespuesta(Datos.sancion(1L, TipoSancion.ADVERTENCIA, null));
        when(sanciones.listar(3L)).thenReturn(List.of(sancion));
        when(sanciones.listar(20L)).thenReturn(List.of(sancion));
        when(sanciones.sancionar(any(SancionRequest.class), eq(usuario(2, "MODERADOR")), isNull())).thenReturn(sancion);
        when(sanciones.levantar(1L, usuario(2, "MODERADOR"))).thenReturn(sancion);

        mvc.perform(get("/api/moderacion/sanciones/mias").with(Tokens.como(3, "CLIENTE"))).andExpect(status().isOk());
        mvc.perform(get("/api/moderacion/sanciones").param("usuarioId", "20").with(Tokens.como(2, "MODERADOR")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.datos[0].tipo").value("ADVERTENCIA"));
        mvc.perform(post("/api/moderacion/sanciones").with(Tokens.como(2, "MODERADOR")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"usuarioId\":20,\"usuarioNombre\":\"infractor\",\"tipo\":\"ADVERTENCIA\",\"motivo\":\"Fuera de tema\"}"))
            .andExpect(status().isCreated());
        mvc.perform(post("/api/moderacion/sanciones/1/levantar").with(Tokens.como(2, "MODERADOR"))).andExpect(status().isOk());
        mvc.perform(post("/api/moderacion/sanciones").with(Tokens.como(2, "MODERADOR")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"usuarioId\":-1}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.datos.usuarioId").exists())
            .andExpect(jsonPath("$.datos.motivo").exists());
    }
}
