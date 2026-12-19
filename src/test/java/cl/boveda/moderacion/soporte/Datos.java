package cl.boveda.moderacion.soporte;

import java.time.LocalDateTime;

import cl.boveda.moderacion.cliente.ContenidoForo;
import cl.boveda.moderacion.entity.Norma;
import cl.boveda.moderacion.entity.Reporte;
import cl.boveda.moderacion.entity.Sancion;
import cl.boveda.moderacion.entity.TipoContenido;
import cl.boveda.moderacion.entity.TipoSancion;
import cl.boveda.moderacion.seguridad.UsuarioToken;

/** Datos sintéticos de moderación para las pruebas. */
public final class Datos {

    public static final UsuarioToken REPORTANTE = new UsuarioToken(3L, "cliente", "CLIENTE");
    public static final UsuarioToken MODERADOR = new UsuarioToken(2L, "moderador", "MODERADOR");
    public static final UsuarioToken ADMIN = new UsuarioToken(1L, "admin", "ADMIN");

    private Datos() {
    }

    public static Norma norma(Long id, String codigo) {
        Norma norma = new Norma();
        norma.setId(id);
        norma.setCodigo(codigo);
        norma.setTitulo("Respeto entre jugadores");
        norma.setDescripcion("Sin insultos ni ataques personales.");
        norma.setSancionSugerida(TipoSancion.SUSPENSION);
        return norma;
    }

    public static ContenidoForo contenido(Long autorId) {
        return new ContenidoForo(TipoContenido.COMENTARIO, 5L, 1L, "Mazo de Imperio", "Texto ofensivo", autorId,
            "infractor", "VISIBLE");
    }

    public static Reporte reporte(Long id, Long reportanteId) {
        Reporte reporte = new Reporte();
        reporte.setId(id);
        reporte.setTipoContenido(TipoContenido.COMENTARIO);
        reporte.setContenidoId(5L);
        reporte.setTemaId(1L);
        reporte.setTituloTema("Mazo de Imperio");
        reporte.setExtracto("Texto ofensivo");
        reporte.setAutorId(20L);
        reporte.setAutorNombre("infractor");
        reporte.setReportanteId(reportanteId);
        reporte.setReportanteNombre("reportante" + reportanteId);
        reporte.setNorma(norma(1L, "N-01"));
        reporte.setFechaCreacion(LocalDateTime.now());
        return reporte;
    }

    public static Sancion sancion(Long id, TipoSancion tipo, LocalDateTime fin) {
        Sancion sancion = new Sancion();
        sancion.setId(id);
        sancion.setUsuarioId(20L);
        sancion.setUsuarioNombre("infractor");
        sancion.setTipo(tipo);
        sancion.setMotivo("Motivo " + id);
        sancion.setInicio(LocalDateTime.now().minusDays(1));
        sancion.setFin(fin);
        sancion.setModeradorNombre("moderador");
        return sancion;
    }
}
