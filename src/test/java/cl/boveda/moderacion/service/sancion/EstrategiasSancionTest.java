package cl.boveda.moderacion.service.sancion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import cl.boveda.moderacion.cliente.ForoCliente;
import cl.boveda.moderacion.comun.ReglaNegocioException;
import cl.boveda.moderacion.entity.Sancion;
import cl.boveda.moderacion.entity.TipoSancion;
import cl.boveda.moderacion.soporte.Datos;

@ExtendWith(MockitoExtension.class)
class EstrategiasSancionTest {

    @Mock
    private ForoCliente foro;

    @Test
    void laAdvertenciaNoTocaElForo() {
        Advertencia advertencia = new Advertencia();
        Sancion sancion = Datos.sancion(1L, TipoSancion.ADVERTENCIA, null);
        sancion.setDias(3);

        advertencia.preparar(sancion);
        advertencia.aplicar(sancion);

        assertThat(sancion.getDias()).isNull();
        assertThat(sancion.getFin()).isNull();
        verify(foro, never()).restringir(anyLong(), any(), anyString(), anyBoolean());
    }

    @Test
    void laSuspensionCalculaElTerminoYRestringe() {
        Suspension suspension = new Suspension(foro);
        Sancion sancion = Datos.sancion(1L, TipoSancion.SUSPENSION, null);
        sancion.setDias(7);

        suspension.preparar(sancion);
        suspension.aplicar(sancion);

        assertThat(sancion.getFin()).isEqualTo(sancion.getInicio().plusDays(7));
        verify(foro).restringir(20L, sancion.getFin(), "Motivo 1", false);
    }

    @Test
    void laSuspensionValidaLosDias() {
        Suspension suspension = new Suspension(foro);
        for (Integer dias : new Integer[] {null, 0, Suspension.DIAS_MAXIMOS + 1}) {
            Sancion sancion = Datos.sancion(1L, TipoSancion.SUSPENSION, null);
            sancion.setDias(dias);
            assertThatThrownBy(() -> suspension.preparar(sancion)).isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("entre 1 y 90");
        }
    }

    @Test
    void elBaneoEsPermanenteYOcultaElContenido() {
        Baneo baneo = new Baneo(foro);
        Sancion sancion = Datos.sancion(1L, TipoSancion.BANEO, null);

        baneo.preparar(sancion);
        baneo.aplicar(sancion);

        assertThat(sancion.getFin()).isNull();
        verify(foro).restringir(20L, null, "Motivo 1", true);
    }

    @Test
    void elCatalogoEntregaCadaEstrategia() {
        CatalogoSanciones catalogo = new CatalogoSanciones(List.of(new Advertencia(), new Suspension(foro), new Baneo(foro)));

        assertThat(catalogo.para(TipoSancion.ADVERTENCIA)).isInstanceOf(Advertencia.class);
        assertThat(catalogo.para(TipoSancion.SUSPENSION)).isInstanceOf(Suspension.class);
        assertThat(catalogo.para(TipoSancion.BANEO)).isInstanceOf(Baneo.class);
        assertThatThrownBy(() -> new CatalogoSanciones(List.of()).para(TipoSancion.BANEO))
            .isInstanceOf(IllegalArgumentException.class);
    }
}
