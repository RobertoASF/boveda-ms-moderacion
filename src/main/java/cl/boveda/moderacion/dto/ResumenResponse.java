package cl.boveda.moderacion.dto;

import java.util.List;
import java.util.Map;

import cl.boveda.moderacion.entity.TipoSancion;

public record ResumenResponse(long reportesPendientes, long reportesResueltos, long reportesDescartados,
                              Map<TipoSancion, Long> sancionesVigentes, List<ConteoNorma> reportesPorNorma) {

    public record ConteoNorma(String codigo, long cantidad) {
    }
}
