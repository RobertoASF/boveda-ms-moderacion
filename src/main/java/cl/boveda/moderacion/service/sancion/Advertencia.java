package cl.boveda.moderacion.service.sancion;

import java.time.LocalDateTime;

import org.springframework.stereotype.Component;

import cl.boveda.moderacion.entity.Sancion;
import cl.boveda.moderacion.entity.TipoSancion;

@Component
public class Advertencia implements AplicacionSancion {

    @Override
    public TipoSancion tipo() {
        return TipoSancion.ADVERTENCIA;
    }

    @Override
    public void preparar(Sancion sancion) {
        sancion.setDias(null);
        sancion.setInicio(LocalDateTime.now());
        sancion.setFin(null);
    }

    @Override
    public void aplicar(Sancion sancion) {
        // Solo queda registrada en el historial del usuario.
    }
}
