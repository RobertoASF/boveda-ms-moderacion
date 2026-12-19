package cl.boveda.moderacion.entity;

public enum TipoSancion {
    /** Queda en el historial del usuario, sin bloqueo. */
    ADVERTENCIA,
    /** Bloquea publicar en el foro durante una cantidad de días. */
    SUSPENSION,
    /** Bloquea publicar de forma permanente y oculta todo el contenido del usuario. */
    BANEO
}
