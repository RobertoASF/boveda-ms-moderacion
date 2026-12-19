package cl.boveda.moderacion.service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.boveda.moderacion.cliente.ForoCliente;
import cl.boveda.moderacion.comun.RecursoNoEncontradoException;
import cl.boveda.moderacion.comun.ReglaNegocioException;
import cl.boveda.moderacion.dto.SancionRequest;
import cl.boveda.moderacion.dto.SancionResponse;
import cl.boveda.moderacion.entity.Sancion;
import cl.boveda.moderacion.entity.TipoSancion;
import cl.boveda.moderacion.mapper.ModeracionMapper;
import cl.boveda.moderacion.repository.SancionRepository;
import cl.boveda.moderacion.seguridad.UsuarioToken;
import cl.boveda.moderacion.service.sancion.AplicacionSancion;
import cl.boveda.moderacion.service.sancion.CatalogoSanciones;

@Service
public class SancionService {

    static final String ADMIN = "ADMIN";

    private final SancionRepository sanciones;
    private final CatalogoSanciones estrategias;
    private final ForoCliente foro;

    public SancionService(SancionRepository sanciones, CatalogoSanciones estrategias, ForoCliente foro) {
        this.sanciones = sanciones;
        this.estrategias = estrategias;
        this.foro = foro;
    }

    /**
     * Guarda la sanción y aplica su efecto en ms-foro dentro de la misma transacción:
     * si el foro rechaza la restricción, la sanción no queda registrada.
     */
    @Transactional
    public SancionResponse sancionar(SancionRequest datos, UsuarioToken moderador, Long reporteId) {
        if (datos.usuarioId().equals(moderador.id())) {
            throw new ReglaNegocioException("No puedes sancionar tu propia cuenta");
        }
        if (datos.tipo() == TipoSancion.BANEO && !moderador.tieneRol(ADMIN)) {
            throw new ReglaNegocioException("Solo un administrador puede banear", HttpStatus.FORBIDDEN);
        }
        Sancion sancion = new Sancion();
        sancion.setUsuarioId(datos.usuarioId());
        sancion.setUsuarioNombre(datos.usuarioNombre().trim());
        sancion.setTipo(datos.tipo());
        sancion.setDias(datos.dias());
        sancion.setMotivo(datos.motivo().trim());
        sancion.setReporteId(reporteId);
        sancion.setModeradorNombre(moderador.nombre());
        AplicacionSancion estrategia = estrategias.para(datos.tipo());
        estrategia.preparar(sancion);
        Sancion guardada = sanciones.save(sancion);
        estrategia.aplicar(guardada);
        return ModeracionMapper.aRespuesta(guardada);
    }

    @Transactional(readOnly = true)
    public List<SancionResponse> listar(Long usuarioId) {
        List<Sancion> lista = usuarioId == null ? sanciones.findAllByOrderByIdDesc() : sanciones.findByUsuarioIdOrderByIdDesc(usuarioId);
        return lista.stream().map(ModeracionMapper::aRespuesta).toList();
    }

    @Transactional
    public SancionResponse levantar(Long id, UsuarioToken moderador) {
        Sancion sancion = sanciones.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Sanción", id));
        if (!sancion.isActiva()) {
            throw new ReglaNegocioException("La sanción ya fue levantada", HttpStatus.CONFLICT);
        }
        if (sancion.getTipo() == TipoSancion.BANEO && !moderador.tieneRol(ADMIN)) {
            throw new ReglaNegocioException("Solo un administrador puede levantar un baneo", HttpStatus.FORBIDDEN);
        }
        sancion.setActiva(false);
        sancion.setFechaLevantada(LocalDateTime.now());
        sanciones.flush();
        recalcularRestriccion(sancion.getUsuarioId());
        return ModeracionMapper.aRespuesta(sancion);
    }

    @Transactional(readOnly = true)
    public Map<TipoSancion, Long> vigentesPorTipo() {
        LocalDateTime ahora = LocalDateTime.now();
        Map<TipoSancion, Long> conteo = new EnumMap<>(TipoSancion.class);
        for (TipoSancion tipo : TipoSancion.values()) {
            conteo.put(tipo, 0L);
        }
        sanciones.findByActivaTrue().stream()
            .filter(sancion -> sancion.getTipo() == TipoSancion.ADVERTENCIA || sancion.bloqueaAhora(ahora))
            .forEach(sancion -> conteo.merge(sancion.getTipo(), 1L, Long::sum));
        return conteo;
    }

    /** Al levantar una sanción, el foro queda con la restricción más fuerte de las que siguen vigentes. */
    private void recalcularRestriccion(Long usuarioId) {
        LocalDateTime ahora = LocalDateTime.now();
        List<Sancion> vigentes = sanciones.findByUsuarioIdAndActivaTrue(usuarioId).stream()
            .filter(sancion -> sancion.bloqueaAhora(ahora))
            .toList();
        if (vigentes.isEmpty()) {
            foro.levantar(usuarioId);
            return;
        }
        Sancion masFuerte = vigentes.stream()
            .max(Comparator.comparing(Sancion::getFin, Comparator.nullsLast(Comparator.naturalOrder())))
            .orElseThrow();
        foro.restringir(usuarioId, masFuerte.getFin(), masFuerte.getMotivo(), false);
    }
}
