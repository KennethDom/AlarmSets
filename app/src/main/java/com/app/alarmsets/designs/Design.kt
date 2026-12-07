package com.app.alarmsets.designs

/**
 * Diseños de la app. El id es un texto estable que se guarda en Ajustes; uno desconocido usa [CLASSIC].
 * Las piezas de pantalla de cada diseño viven en `ui/` (usan la paleta y los ayudantes de allí); aquí solo la identidad.
 */
enum class Design(val id: String, val gestureGameId: String) {
    /** Tarjetas salvia: el diseño de siempre y el de respaldo. */
    CLASSIC("classic", "gesture_slide"),
    /** Mucho aire: título grande, grupo en píldora, alarmas en una sola tarjeta y fondo propio al sonar. */
    WIDE("wide", "gesture_slide"),
    /** Lista sobre el fondo con líneas finas, grupos como secciones, editor con barra de cerrar y guardar, y al sonar solo la hora. */
    PLAIN("plain", "gesture_slide");

    companion object {
        fun of(id: String?): Design = entries.firstOrNull { it.id == id } ?: CLASSIC
    }
}
