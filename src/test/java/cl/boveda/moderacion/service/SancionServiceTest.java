package cl.boveda.moderacion.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import cl.boveda.moderacion.cliente.ForoCliente;
import cl.boveda.moderacion.comun.RecursoNoEncontradoException;
import cl.boveda.moderacion.comun.ReglaNegocioException;
import cl.boveda.moderacion.dto.SancionRequest;
import cl.boveda.moderacion.entity.Sancion;
import cl.boveda.moderacion.entity.TipoSancion;
import cl.boveda.moderacion.repository.SancionRepository;
import cl.boveda.moderacion.service.sancion.Advertencia;
import cl.boveda.moderacion.service.sancion.Baneo;
import cl.boveda.moderacion.service.sancion.CatalogoSanciones;
import cl.boveda.moderacion.service.sancion.Suspension;
import cl.boveda.moderacion.soporte.Datos;

@ExtendWith(MockitoExtension.class)
class SancionServiceTest {

    @Mock
    private SancionRepository sanciones;
    @Mock
    private ForoCliente foro;

    private SancionService servicio;

    @BeforeEach
    void preparar() {
        CatalogoSanciones catalogo = new CatalogoSanciones(List.of(new Advertencia(), new Suspension(foro), new Baneo(foro)));
        servicio = new SancionService(sanciones, catalogo, foro);
    }

    private void guardarDevuelveLoMismo() {
        when(sanciones.save(any(Sancion.class))).thenAnswer(inv -> {
            Sancion sancion = inv.getArgument(0);
            sancion.setId(50L);
            return sancion;
        });
    }

    @Test
    void elModeradorSuspendeYElForoRestringe() {
        guardarDevuelveLoMismo();

        var sancion = servicio.sancionar(new SancionRequest(20L, " infractor ", TipoSancion.SUSPENSION, 7, " Insultos "),
            Datos.MODERADOR, 9L);

        assertThat(sancion.vigente()).isTrue();
        assertThat(sancion.reporteId()).isEqualTo(9L);
        assertThat(sancion.moderadorNombre()).isEqualTo("moderador");
        verify(foro).restringir(eq(20L), any(LocalDateTime.class), eq("Insultos"), eq(false));
    }

    @Test
    void unaAdvertenciaQuedaEnElHistorialSinBloquear() {
        guardarDevuelveLoMismo();

        var sancion = servicio.sancionar(new SancionRequest(20L, "infractor", TipoSancion.ADVERTENCIA, null, "Fuera de tema"),
            Datos.MODERADOR, null);

        assertThat(sancion.vigente()).isFalse();
        verify(foro, never()).restringir(any(), any(), anyString(), anyBoolean());
    }

    @Test
    void soloElAdminBanea() {
        var baneo = new SancionRequest(20L, "infractor", TipoSancion.BANEO, null, "Estafa");

        assertThatThrownBy(() -> servicio.sancionar(baneo, Datos.MODERADOR, null))
            .isInstanceOfSatisfying(ReglaNegocioException.class, ex -> assertThat(ex.getEstado()).isEqualTo(HttpStatus.FORBIDDEN));

        guardarDevuelveLoMismo();
        assertThat(servicio.sancionar(baneo, Datos.ADMIN, null).fin()).isNull();
        verify(foro).restringir(20L, null, "Estafa", true);
    }

    @Test
    void nadieSeSancionaASiMismo() {
        assertThatThrownBy(() -> servicio.sancionar(
            new SancionRequest(2L, "moderador", TipoSancion.ADVERTENCIA, null, "x"), Datos.MODERADOR, null))
            .hasMessageContaining("propia cuenta");
    }

    @Test
    void siElForoFallaLaExcepcionSubeParaRevertir() {
        guardarDevuelveLoMismo();
        doThrow(new ReglaNegocioException("El foro no está disponible", HttpStatus.SERVICE_UNAVAILABLE))
            .when(foro).restringir(any(), any(), anyString(), anyBoolean());

        assertThatThrownBy(() -> servicio.sancionar(
            new SancionRequest(20L, "infractor", TipoSancion.SUSPENSION, 3, "Spam"), Datos.MODERADOR, null))
            .hasMessageContaining("no está disponible");
    }

    @Test
    void listaPorUsuarioOTodas() {
        when(sanciones.findAllByOrderByIdDesc()).thenReturn(List.of(Datos.sancion(1L, TipoSancion.ADVERTENCIA, null)));
        when(sanciones.findByUsuarioIdOrderByIdDesc(20L)).thenReturn(List.of());

        assertThat(servicio.listar(null)).hasSize(1);
        assertThat(servicio.listar(20L)).isEmpty();
    }

    @Test
    void alLevantarLaUnicaSuspensionElForoLevantaLaRestriccion() {
        Sancion suspension = Datos.sancion(1L, TipoSancion.SUSPENSION, LocalDateTime.now().plusDays(3));
        when(sanciones.findById(1L)).thenReturn(Optional.of(suspension));
        when(sanciones.findByUsuarioIdAndActivaTrue(20L)).thenReturn(List.of());

        var levantada = servicio.levantar(1L, Datos.MODERADOR);

        assertThat(levantada.activa()).isFalse();
        assertThat(levantada.fechaLevantada()).isNotNull();
        verify(foro).levantar(20L);
    }

    @Test
    void alLevantarUnaSeMantieneLaMasFuerteQueSigueVigente() {
        Sancion corta = Datos.sancion(1L, TipoSancion.SUSPENSION, LocalDateTime.now().plusDays(1));
        Sancion larga = Datos.sancion(2L, TipoSancion.SUSPENSION, LocalDateTime.now().plusDays(30));
        Sancion vencida = Datos.sancion(3L, TipoSancion.SUSPENSION, LocalDateTime.now().minusDays(1));
        Sancion advertencia = Datos.sancion(4L, TipoSancion.ADVERTENCIA, null);
        when(sanciones.findById(5L)).thenReturn(Optional.of(Datos.sancion(5L, TipoSancion.SUSPENSION, LocalDateTime.now().plusDays(2))));
        when(sanciones.findByUsuarioIdAndActivaTrue(20L)).thenReturn(List.of(corta, larga, vencida, advertencia));

        servicio.levantar(5L, Datos.MODERADOR);

        verify(foro).restringir(20L, larga.getFin(), "Motivo 2", false);
    }

    @Test
    void unBaneoVigentePrevaleceAlLevantarOtraSancion() {
        when(sanciones.findById(5L)).thenReturn(Optional.of(Datos.sancion(5L, TipoSancion.SUSPENSION, LocalDateTime.now().plusDays(2))));
        when(sanciones.findByUsuarioIdAndActivaTrue(20L)).thenReturn(List.of(
            Datos.sancion(1L, TipoSancion.SUSPENSION, LocalDateTime.now().plusDays(10)), Datos.sancion(2L, TipoSancion.BANEO, null)));

        servicio.levantar(5L, Datos.MODERADOR);

        verify(foro).restringir(eq(20L), isNull(), eq("Motivo 2"), eq(false));
    }

    @Test
    void levantarValidaEstadoYPermisos() {
        Sancion inactiva = Datos.sancion(1L, TipoSancion.SUSPENSION, null);
        inactiva.setActiva(false);
        when(sanciones.findById(1L)).thenReturn(Optional.of(inactiva));
        when(sanciones.findById(2L)).thenReturn(Optional.of(Datos.sancion(2L, TipoSancion.BANEO, null)));
        when(sanciones.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.levantar(1L, Datos.ADMIN)).hasMessageContaining("ya fue levantada");
        assertThatThrownBy(() -> servicio.levantar(2L, Datos.MODERADOR)).hasMessageContaining("Solo un administrador");
        assertThatThrownBy(() -> servicio.levantar(9L, Datos.ADMIN)).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void cuentaLasSancionesVigentesPorTipo() {
        when(sanciones.findByActivaTrue()).thenReturn(List.of(
            Datos.sancion(1L, TipoSancion.ADVERTENCIA, null),
            Datos.sancion(2L, TipoSancion.SUSPENSION, LocalDateTime.now().plusDays(1)),
            Datos.sancion(3L, TipoSancion.SUSPENSION, LocalDateTime.now().minusDays(1)),
            Datos.sancion(4L, TipoSancion.BANEO, null)));

        assertThat(servicio.vigentesPorTipo())
            .containsEntry(TipoSancion.ADVERTENCIA, 1L)
            .containsEntry(TipoSancion.SUSPENSION, 1L)
            .containsEntry(TipoSancion.BANEO, 1L);
    }
}
