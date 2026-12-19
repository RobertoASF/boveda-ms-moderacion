package cl.boveda.moderacion.service.sancion;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import cl.boveda.moderacion.entity.TipoSancion;

/** Entrega la estrategia que corresponde a cada tipo de sanción. */
@Component
public class CatalogoSanciones {

    private final Map<TipoSancion, AplicacionSancion> porTipo = new EnumMap<>(TipoSancion.class);

    public CatalogoSanciones(List<AplicacionSancion> estrategias) {
        estrategias.forEach(estrategia -> porTipo.put(estrategia.tipo(), estrategia));
    }

    public AplicacionSancion para(TipoSancion tipo) {
        AplicacionSancion estrategia = porTipo.get(tipo);
        if (estrategia == null) {
            throw new IllegalArgumentException("Sin estrategia para la sanción " + tipo);
        }
        return estrategia;
    }
}
