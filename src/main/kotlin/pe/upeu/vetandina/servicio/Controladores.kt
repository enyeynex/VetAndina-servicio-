package pe.upeu.vetandina.servicio

import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate
import java.time.format.DateTimeParseException

@RestController
class AuthController(private val sesiones: Sesiones) {

    /** POST /auth/login — no requiere token. */
    @PostMapping("/auth/login")
    fun login(@RequestBody peticion: LoginPeticion): LoginRespuesta = sesiones.iniciar(peticion)
}

@RestController
class CitaController(private val sesiones: Sesiones, private val agenda: AgendaCitas) {

    /** GET /api/citas?fecha=YYYY-MM-DD — sin fecha devuelve las de hoy. */
    @GetMapping("/api/citas")
    fun listar(
        @RequestHeader(HttpHeaders.AUTHORIZATION, required = false) auth: String?,
        @RequestParam(required = false) fecha: String?,
    ): Pagina {
        sesiones.exigir(auth, "CITA_LISTAR")
        val dia = try {
            fecha?.let(LocalDate::parse) ?: agenda.hoy()
        } catch (e: DateTimeParseException) {
            throw DatoInvalido("fecha", "Formato esperado: AAAA-MM-DD")
        }
        val citas = agenda.listar(dia)
        return Pagina(citas, pagina = 1, total = citas.size)
    }

    /** POST /api/citas — requiere CITA_CREAR. 400 si la fecha ya paso. */
    @PostMapping("/api/citas")
    @ResponseStatus(HttpStatus.CREATED)
    fun crear(
        @RequestHeader(HttpHeaders.AUTHORIZATION, required = false) auth: String?,
        @RequestBody nueva: NuevaCita,
    ): Cita {
        sesiones.exigir(auth, "CITA_CREAR")
        return agenda.crear(nueva)
    }

    /** PUT /api/citas/{id}/atender — requiere CITA_ATENDER (403 para RECEPCION). */
    @PutMapping("/api/citas/{id}/atender")
    fun atender(
        @RequestHeader(HttpHeaders.AUTHORIZATION, required = false) auth: String?,
        @PathVariable id: Long,
    ): Cita {
        sesiones.exigir(auth, "CITA_ATENDER")
        return agenda.atender(id)
    }
}
