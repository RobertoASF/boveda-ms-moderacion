package cl.boveda.moderacion.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import cl.boveda.moderacion.comun.RecursoNoEncontradoException;
import cl.boveda.moderacion.comun.ReglaNegocioException;
import cl.boveda.moderacion.dto.NormaRequest;
import cl.boveda.moderacion.entity.Norma;
import cl.boveda.moderacion.entity.TipoSancion;
import cl.boveda.moderacion.repository.NormaRepository;
import cl.boveda.moderacion.soporte.Datos;

@ExtendWith(MockitoExtension.class)
class NormaServiceTest {

    private static final NormaRequest DATOS =
        new NormaRequest("N-05", " Sin spam ", " No publiques publicidad ", TipoSancion.ADVERTENCIA, null);

    @Mock
    private NormaRepository normas;
    @InjectMocks
    private NormaService servicio;

    @Test
    void listaActivasOTodas() {
        when(normas.findByActivaTrueOrderByCodigoAsc()).thenReturn(List.of(Datos.norma(1L, "N-01")));
        when(normas.findAllByOrderByCodigoAsc()).thenReturn(List.of());

        assertThat(servicio.listar(false)).hasSize(1);
        assertThat(servicio.listar(true)).isEmpty();
    }

    @Test
    void creaYValidaElCodigo() {
        when(normas.existsByCodigo("N-05")).thenReturn(false, true);
        when(normas.save(any(Norma.class))).thenAnswer(inv -> inv.getArgument(0));

        var creada = servicio.crear(DATOS);
        assertThat(creada.titulo()).isEqualTo("Sin spam");
        assertThat(creada.activa()).isTrue();
        assertThatThrownBy(() -> servicio.crear(DATOS)).isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    void actualizaYDesactiva() {
        when(normas.findById(1L)).thenReturn(Optional.of(Datos.norma(1L, "N-01")));
        when(normas.existsByCodigoAndIdNot("N-05", 1L)).thenReturn(false);

        var actualizada = servicio.actualizar(1L,
            new NormaRequest("N-05", "Sin spam", "Texto", TipoSancion.SUSPENSION, false));

        assertThat(actualizada.codigo()).isEqualTo("N-05");
        assertThat(actualizada.activa()).isFalse();
    }

    @Test
    void actualizarValidaExistenciaYCodigo() {
        when(normas.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> servicio.actualizar(9L, DATOS)).isInstanceOf(RecursoNoEncontradoException.class);

        when(normas.findById(1L)).thenReturn(Optional.of(Datos.norma(1L, "N-01")));
        when(normas.existsByCodigoAndIdNot("N-05", 1L)).thenReturn(true);
        assertThatThrownBy(() -> servicio.actualizar(1L, DATOS)).isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    void soloEntregaNormasVigentes() {
        Norma inactiva = Datos.norma(2L, "N-02");
        inactiva.setActiva(false);
        when(normas.findById(1L)).thenReturn(Optional.of(Datos.norma(1L, "N-01")));
        when(normas.findById(2L)).thenReturn(Optional.of(inactiva));

        assertThat(servicio.buscarActiva(1L).getCodigo()).isEqualTo("N-01");
        assertThatThrownBy(() -> servicio.buscarActiva(2L)).hasMessageContaining("no está vigente");
    }
}
