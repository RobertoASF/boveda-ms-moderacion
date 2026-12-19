package cl.boveda.moderacion.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import cl.boveda.moderacion.soporte.Datos;

class SancionTest {

    private static final LocalDateTime AHORA = LocalDateTime.now();

    @Test
    void soloBloqueanSuspensionesVigentesYBaneosActivos() {
        assertThat(Datos.sancion(1L, TipoSancion.SUSPENSION, AHORA.plusDays(1)).bloqueaAhora(AHORA)).isTrue();
        assertThat(Datos.sancion(2L, TipoSancion.SUSPENSION, AHORA.minusDays(1)).bloqueaAhora(AHORA)).isFalse();
        assertThat(Datos.sancion(3L, TipoSancion.BANEO, null).bloqueaAhora(AHORA)).isTrue();
        assertThat(Datos.sancion(4L, TipoSancion.ADVERTENCIA, null).bloqueaAhora(AHORA)).isFalse();

        Sancion levantada = Datos.sancion(5L, TipoSancion.BANEO, null);
        levantada.setActiva(false);
        assertThat(levantada.bloqueaAhora(AHORA)).isFalse();
    }
}
