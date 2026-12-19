package cl.boveda.moderacion.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.boveda.moderacion.entity.Norma;

public interface NormaRepository extends JpaRepository<Norma, Long> {

    List<Norma> findByActivaTrueOrderByCodigoAsc();

    List<Norma> findAllByOrderByCodigoAsc();

    boolean existsByCodigo(String codigo);

    boolean existsByCodigoAndIdNot(String codigo, Long id);
}
