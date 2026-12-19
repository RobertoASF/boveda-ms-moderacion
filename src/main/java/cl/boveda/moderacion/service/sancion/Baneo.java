package cl.boveda.moderacion.service.sancion;

import java.time.LocalDateTime;

import org.springframework.stereotype.Component;

import cl.boveda.moderacion.cliente.ForoCliente;
import cl.boveda.moderacion.entity.Sancion;
import cl.boveda.moderacion.entity.TipoSancion;

@Component
public class Baneo implements AplicacionSancion {

    private final ForoCliente foro;

    public Baneo(ForoCliente foro) {
        this.foro = foro;
    }

    @Override
    public TipoSancion tipo() {
        return TipoSancion.BANEO;
    }

    @Override
    public void preparar(Sancion sancion) {
        sancion.setDias(null);
        sancion.setInicio(LocalDateTime.now());
        sancion.setFin(null);
    }

    @Override
    public void aplicar(Sancion sancion) {
        foro.restringir(sancion.getUsuarioId(), null, sancion.getMotivo(), true);
    }
}
