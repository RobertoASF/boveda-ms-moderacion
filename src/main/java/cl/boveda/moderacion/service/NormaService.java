package cl.boveda.moderacion.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.boveda.moderacion.comun.RecursoNoEncontradoException;
import cl.boveda.moderacion.comun.ReglaNegocioException;
import cl.boveda.moderacion.dto.NormaRequest;
import cl.boveda.moderacion.dto.NormaResponse;
import cl.boveda.moderacion.entity.Norma;
import cl.boveda.moderacion.mapper.ModeracionMapper;
import cl.boveda.moderacion.repository.NormaRepository;

@Service
public class NormaService {

    private final NormaRepository normas;

    public NormaService(NormaRepository normas) {
        this.normas = normas;
    }

    @Transactional(readOnly = true)
    public List<NormaResponse> listar(boolean incluirInactivas) {
        List<Norma> lista = incluirInactivas ? normas.findAllByOrderByCodigoAsc() : normas.findByActivaTrueOrderByCodigoAsc();
        return lista.stream().map(ModeracionMapper::aRespuesta).toList();
    }

    @Transactional
    public NormaResponse crear(NormaRequest datos) {
        if (normas.existsByCodigo(datos.codigo())) {
            throw new ReglaNegocioException("Ya existe una norma con ese código", HttpStatus.CONFLICT);
        }
        Norma norma = new Norma();
        copiar(datos, norma);
        return ModeracionMapper.aRespuesta(normas.save(norma));
    }

    @Transactional
    public NormaResponse actualizar(Long id, NormaRequest datos) {
        Norma norma = normas.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Norma", id));
        if (normas.existsByCodigoAndIdNot(datos.codigo(), id)) {
            throw new ReglaNegocioException("Ya existe una norma con ese código", HttpStatus.CONFLICT);
        }
        copiar(datos, norma);
        return ModeracionMapper.aRespuesta(norma);
    }

    Norma buscarActiva(Long id) {
        return normas.findById(id)
            .filter(Norma::isActiva)
            .orElseThrow(() -> new ReglaNegocioException("La norma no existe o no está vigente"));
    }

    private static void copiar(NormaRequest datos, Norma destino) {
        destino.setCodigo(datos.codigo());
        destino.setTitulo(datos.titulo().trim());
        destino.setDescripcion(datos.descripcion().trim());
        destino.setSancionSugerida(datos.sancionSugerida());
        destino.setActiva(!Boolean.FALSE.equals(datos.activa()));
    }
}
