package cl.boveda.moderacion.service.sancion;

import cl.boveda.moderacion.entity.Sancion;
import cl.boveda.moderacion.entity.TipoSancion;

/** Cada tipo de sanción define su duración y qué efecto tiene en el foro. */
public interface AplicacionSancion {

    TipoSancion tipo();

    /** Completa fechas y valida los datos de la sanción antes de guardarla. */
    void preparar(Sancion sancion);

    /** Aplica el efecto en ms-foro. */
    void aplicar(Sancion sancion);
}
