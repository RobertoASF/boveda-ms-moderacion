package cl.boveda.moderacion.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import cl.boveda.moderacion.entity.EstadoReporte;
import cl.boveda.moderacion.entity.Reporte;
import cl.boveda.moderacion.entity.TipoContenido;

public interface ReporteRepository extends JpaRepository<Reporte, Long> {

    List<Reporte> findByReportanteIdOrderByIdDesc(Long reportanteId);

    List<Reporte> findAllByOrderByIdDesc();

    List<Reporte> findByEstadoOrderByIdAsc(EstadoReporte estado);

    List<Reporte> findByTipoContenidoAndContenidoIdAndEstado(TipoContenido tipo, Long contenidoId, EstadoReporte estado);

    boolean existsByTipoContenidoAndContenidoIdAndReportanteIdAndEstado(TipoContenido tipo, Long contenidoId,
                                                                        Long reportanteId, EstadoReporte estado);

    long countByEstado(EstadoReporte estado);

    @Query("select r.norma.codigo as codigo, count(r) as cantidad from Reporte r group by r.norma.codigo order by count(r) desc")
    List<ConteoNorma> contarPorNorma();

    interface ConteoNorma {
        String getCodigo();

        Long getCantidad();
    }
}
