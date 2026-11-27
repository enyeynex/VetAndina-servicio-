package pe.upeu.vetandina.servicio

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

class NoAutenticado(mensaje: String) : RuntimeException(mensaje)                 // 401
class SinPrivilegio(mensaje: String) : RuntimeException(mensaje)                 // 403
class DatoInvalido(val campo: String, mensaje: String) : RuntimeException(mensaje) // 400
class NoEncontrado(mensaje: String) : RuntimeException(mensaje)                  // 404

/** Convierte cada excepcion en su codigo HTTP con un cuerpo JSON. */
@RestControllerAdvice
class ManejadorErrores {
    @ExceptionHandler(NoAutenticado::class)
    fun e401(e: NoAutenticado) = respuesta(HttpStatus.UNAUTHORIZED, ErrorRespuesta(e.message!!))

    @ExceptionHandler(SinPrivilegio::class)
    fun e403(e: SinPrivilegio) = respuesta(HttpStatus.FORBIDDEN, ErrorRespuesta(e.message!!))

    @ExceptionHandler(DatoInvalido::class)
    fun e400(e: DatoInvalido) = respuesta(HttpStatus.BAD_REQUEST, ErrorRespuesta(e.message!!, e.campo))

    @ExceptionHandler(NoEncontrado::class)
    fun e404(e: NoEncontrado) = respuesta(HttpStatus.NOT_FOUND, ErrorRespuesta(e.message!!))

    private fun respuesta(estado: HttpStatus, cuerpo: ErrorRespuesta) =
        ResponseEntity.status(estado).body(cuerpo)
}
