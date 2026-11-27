package pe.upeu.vetandina.servicio

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty

/** Roles y privilegios (RN-02). */
enum class Rol(val privilegios: Set<String>) {
    RECEPCION(setOf("CITA_LISTAR", "CITA_CREAR")),
    VETERINARIO(setOf("CITA_LISTAR", "CITA_CREAR", "CITA_ATENDER")),
}

data class Usuario(val usuario: String, val clave: String, val rol: Rol)

/** Una cita tal como viaja en el JSON. El campo se llama fecha_hora. */
data class Cita(
    val id: Long,
    val mascota: String,
    val especie: String,
    val duenio: String,
    @get:JsonProperty("fecha_hora") val fechaHora: String,   // "2026-11-27T09:30"
    val motivo: String,
    val estado: String,                                    // PROGRAMADA | ATENDIDA
)

// ---- Cuerpos de las peticiones y respuestas ----

data class LoginPeticion(val usuario: String? = null, val clave: String? = null)

data class LoginRespuesta(val token: String, val rol: String, val expiraEn: Long)

data class NuevaCita(
    val mascota: String? = null,
    val especie: String? = null,
    val duenio: String? = null,
    @param:JsonProperty("fecha_hora") val fechaHora: String? = null,
    val motivo: String? = null,
)

data class Pagina(val contenido: List<Cita>, val pagina: Int, val total: Int)

/** Error con campo (400) o solo mensaje (401, 403, 404). Sin "campo" si es null. */
@JsonInclude(JsonInclude.Include.NON_NULL)
data class ErrorRespuesta(val mensaje: String, val campo: String? = null)
