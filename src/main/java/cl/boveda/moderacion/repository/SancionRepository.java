package cl.boveda.moderacion.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.boveda.moderacion.entity.Sancion;

public interface SancionRepository extends JpaRepository<Sancion, Long> {

    List<Sancion> findByUsuarioIdOrderByIdDesc(Long usuarioId);

    List<Sancion> findAllByOrderByIdDesc();

    List<Sancion> findByUsuarioIdAndActivaTrue(Long usuarioId);

    List<Sancion> findByActivaTrue();
}
