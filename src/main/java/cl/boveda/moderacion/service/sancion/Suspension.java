package cl.boveda.moderacion.service.sancion;

import java.time.LocalDateTime;

import org.springframework.stereotype.Component;

import cl.boveda.moderacion.cliente.ForoCliente;
import cl.boveda.moderacion.comun.ReglaNegocioException;
import cl.boveda.moderacion.entity.Sancion;
import cl.boveda.moderacion.entity.TipoSancion;

@Component
public class Suspension implements AplicacionSancion {

    static final int DIAS_MAXIMOS = 90;

    private final ForoCliente foro;

    public Suspension(ForoCliente foro) {
        this.foro = foro;
    }

    @Override
    public TipoSancion tipo() {
        return TipoSancion.SUSPENSION;
    }

    @Override
    public void preparar(Sancion sancion) {
        Integer dias = sancion.getDias();
        if (dias == null || dias < 1 || dias > DIAS_MAXIMOS) {
            throw new ReglaNegocioException("La suspensión debe durar entre 1 y " + DIAS_MAXIMOS + " días");
        }
        LocalDateTime inicio = LocalDateTime.now();
        sancion.setInicio(inicio);
        sancion.setFin(inicio.plusDays(dias));
    }

    @Override
    public void aplicar(Sancion sancion) {
        foro.restringir(sancion.getUsuarioId(), sancion.getFin(), sancion.getMotivo(), false);
    }
}
