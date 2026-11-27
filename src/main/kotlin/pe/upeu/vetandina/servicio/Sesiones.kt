package pe.upeu.vetandina.servicio

import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.time.Instant
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Usuarios de prueba y tokens en memoria. El token es un UUID aleatorio
 * que vence a los N segundos (app.token.expira-segundos).
 */
@Service
class Sesiones(@Value("\${app.token.expira-segundos}") private val expiraSegundos: Long) {

    private val usuarios = listOf(
        Usuario("recepcion", "Recepcion123", Rol.RECEPCION),
        Usuario("veterinario", "Veterinario123", Rol.VETERINARIO),
    )

    private data class Token(val usuario: Usuario, val vence: Instant)
    private val tokens = ConcurrentHashMap<String, Token>()

    fun iniciar(peticion: LoginPeticion): LoginRespuesta {
        val u = usuarios.find { it.usuario == peticion.usuario && it.clave == peticion.clave }
            ?: throw NoAutenticado("Usuario o clave incorrectos")
        val token = UUID.randomUUID().toString()
        tokens[token] = Token(u, Instant.now().plusSeconds(expiraSegundos))
        return LoginRespuesta(token, u.rol.name, expiraSegundos)
    }

    /**
     * RN-01 y RN-02: sin token valido -> 401; sin el privilegio -> 403.
     * [cabecera] es el valor de "Authorization: Bearer <token>".
     */
    fun exigir(cabecera: String?, privilegio: String): Usuario {
        val token = cabecera?.removePrefix("Bearer ")?.trim()
        val sesion = token?.let { tokens[it] } ?: throw NoAutenticado("Debe iniciar sesion")
        if (Instant.now().isAfter(sesion.vence)) {
            tokens.remove(token)
            throw NoAutenticado("El token vencio")
        }
        if (privilegio !in sesion.usuario.rol.privilegios) {
            throw SinPrivilegio("El rol no tiene el privilegio $privilegio")
        }
        return sesion.usuario
    }
}
