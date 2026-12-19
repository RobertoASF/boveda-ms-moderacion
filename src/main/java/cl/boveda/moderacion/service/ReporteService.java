package cl.boveda.moderacion.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.boveda.moderacion.cliente.ContenidoForo;
import cl.boveda.moderacion.cliente.ForoCliente;
import cl.boveda.moderacion.comun.RecursoNoEncontradoException;
import cl.boveda.moderacion.comun.ReglaNegocioException;
import cl.boveda.moderacion.dto.AccionReporte;
import cl.boveda.moderacion.dto.ReporteRequest;
import cl.boveda.moderacion.dto.ReporteResponse;
import cl.boveda.moderacion.dto.ResolucionRequest;
import cl.boveda.moderacion.dto.ResolucionResponse;
import cl.boveda.moderacion.dto.ResumenResponse;
import cl.boveda.moderacion.dto.SancionRequest;
import cl.boveda.moderacion.dto.SancionResponse;
import cl.boveda.moderacion.entity.EstadoReporte;
import cl.boveda.moderacion.entity.Norma;
import cl.boveda.moderacion.entity.Reporte;
import cl.boveda.moderacion.mapper.ModeracionMapper;
import cl.boveda.moderacion.repository.ReporteRepository;
import cl.boveda.moderacion.seguridad.UsuarioToken;

@Service
public class ReporteService {

    static final int LARGO_EXTRACTO = 200;

    private final ReporteRepository reportes;
    private final NormaService normas;
    private final SancionService sanciones;
    private final ForoCliente foro;

    public ReporteService(ReporteRepository reportes, NormaService normas, SancionService sanciones, ForoCliente foro) {
        this.reportes = reportes;
        this.normas = normas;
        this.sanciones = sanciones;
        this.foro = foro;
    }

    @Transactional
    public ReporteResponse reportar(ReporteRequest datos, UsuarioToken usuario) {
        Norma norma = normas.buscarActiva(datos.normaId());
        if (reportes.existsByTipoContenidoAndContenidoIdAndReportanteIdAndEstado(datos.tipoContenido(),
                datos.contenidoId(), usuario.id(), EstadoReporte.PENDIENTE)) {
            throw new ReglaNegocioException("Ya reportaste este contenido y está en revisión", HttpStatus.CONFLICT);
        }
        ContenidoForo contenido = foro.obtenerContenido(datos.tipoContenido(), datos.contenidoId());
        if (contenido.autorId().equals(usuario.id())) {
            throw new ReglaNegocioException("No puedes reportar tu propio contenido");
        }
        Reporte reporte = new Reporte();
        reporte.setTipoContenido(datos.tipoContenido());
        reporte.setContenidoId(datos.contenidoId());
        reporte.setTemaId(contenido.temaId());
        reporte.setTituloTema(contenido.titulo());
        reporte.setExtracto(recortar(contenido.extracto()));
        reporte.setAutorId(contenido.autorId());
        reporte.setAutorNombre(contenido.autorNombre());
        reporte.setReportanteId(usuario.id());
        reporte.setReportanteNombre(usuario.nombre());
        reporte.setNorma(norma);
        reporte.setDetalle(ModeracionMapper.limpiar(datos.detalle()));
        return ModeracionMapper.aRespuesta(reportes.save(reporte));
    }

    @Transactional(readOnly = true)
    public List<ReporteResponse> misReportes(Long usuarioId) {
        return reportes.findByReportanteIdOrderByIdDesc(usuarioId).stream().map(ModeracionMapper::aRespuesta).toList();
    }

    /** La cola de pendientes va de la más antigua a la más reciente para atender por orden de llegada. */
    @Transactional(readOnly = true)
    public List<ReporteResponse> listar(EstadoReporte estado) {
        List<Reporte> lista = estado == null ? reportes.findAllByOrderByIdDesc() : reportes.findByEstadoOrderByIdAsc(estado);
        return lista.stream().map(ModeracionMapper::aRespuesta).toList();
    }

    @Transactional(readOnly = true)
    public ReporteResponse obtener(Long id) {
        return ModeracionMapper.aRespuesta(buscar(id));
    }

    /**
     * Al ocultar, se cierran también los demás reportes pendientes sobre el mismo contenido.
     * La sanción, si se pide, recae sobre el autor del contenido.
     */
    @Transactional
    public ResolucionResponse resolver(Long id, ResolucionRequest datos, UsuarioToken moderador) {
        Reporte reporte = buscar(id);
        if (reporte.getEstado() != EstadoReporte.PENDIENTE) {
            throw new ReglaNegocioException("El reporte ya fue resuelto", HttpStatus.CONFLICT);
        }
        String comentario = datos.comentario().trim();
        if (datos.accion() == AccionReporte.DESCARTAR) {
            if (datos.sancion() != null) {
                throw new ReglaNegocioException("Un reporte descartado no lleva sanción");
            }
            reporte.cerrar(EstadoReporte.DESCARTADO, moderador.nombre(), comentario);
            return new ResolucionResponse(ModeracionMapper.aRespuesta(reporte), 1, null);
        }
        foro.ocultar(reporte.getTipoContenido(), reporte.getContenidoId());
        List<Reporte> relacionados = reportes.findByTipoContenidoAndContenidoIdAndEstado(
            reporte.getTipoContenido(), reporte.getContenidoId(), EstadoReporte.PENDIENTE);
        relacionados.forEach(pendiente -> pendiente.cerrar(EstadoReporte.RESUELTO, moderador.nombre(), comentario));
        SancionResponse sancion = null;
        if (datos.sancion() != null) {
            String motivo = reporte.getNorma().getCodigo() + " " + reporte.getNorma().getTitulo() + ": " + comentario;
            sancion = sanciones.sancionar(new SancionRequest(reporte.getAutorId(), reporte.getAutorNombre(),
                datos.sancion(), datos.dias(), motivo), moderador, reporte.getId());
        }
        return new ResolucionResponse(ModeracionMapper.aRespuesta(reporte), relacionados.size(), sancion);
    }

    @Transactional(readOnly = true)
    public ResumenResponse resumen() {
        List<ResumenResponse.ConteoNorma> porNorma = reportes.contarPorNorma().stream()
            .map(fila -> new ResumenResponse.ConteoNorma(fila.getCodigo(), fila.getCantidad()))
            .toList();
        return new ResumenResponse(reportes.countByEstado(EstadoReporte.PENDIENTE),
            reportes.countByEstado(EstadoReporte.RESUELTO), reportes.countByEstado(EstadoReporte.DESCARTADO),
            sanciones.vigentesPorTipo(), porNorma);
    }

    private Reporte buscar(Long id) {
        return reportes.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Reporte", id));
    }

    private static String recortar(String texto) {
        return texto.length() <= LARGO_EXTRACTO ? texto : texto.substring(0, LARGO_EXTRACTO);
    }
}
