package pe.upeu.vetandina.servicio

import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeParseException
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicLong

/** Las citas viven en memoria: al reiniciar el servicio vuelven las de ejemplo. */
@Service
class AgendaCitas(@Value("\${app.zona-horaria}") zona: String) {

    private val zonaId = ZoneId.of(zona)
    private val secuencia = AtomicLong(40)
    private val citas = CopyOnWriteArrayList<Cita>()

    init {
        val hoy = hoy()
        listOf(
            Triple("Nuez", "GATO", "Rosa Mamani") to ("09:30" to "Vacuna anual"),
            Triple("Firulais", "PERRO", "Juan Quispe") to ("10:00" to "Control de peso"),
            Triple("Luna", "GATO", "Maria Condori") to ("11:15" to "Desparasitacion"),
            Triple("Rocky", "PERRO", "Luis Apaza") to ("15:00" to "Herida en la pata"),
            Triple("Copito", "CONEJO", "Ana Huanca") to ("16:30" to "Revision dental"),
        ).forEach { (m, h) ->
            citas += Cita(secuencia.incrementAndGet(), m.first, m.second, m.third, "${hoy}T${h.first}", h.second, "PROGRAMADA")
        }
    }

    fun hoy(): LocalDate = LocalDate.now(zonaId)

    fun listar(fecha: LocalDate): List<Cita> =
        citas.filter { it.fechaHora.startsWith(fecha.toString()) }.sortedBy { it.fechaHora }

    fun crear(nueva: NuevaCita): Cita {
        val mascota = obligatorio("mascota", nueva.mascota)
        val especie = obligatorio("especie", nueva.especie)
        val duenio = obligatorio("duenio", nueva.duenio)
        val motivo = obligatorio("motivo", nueva.motivo)
        val texto = obligatorio("fecha_hora", nueva.fechaHora)
        val fechaHora = try {
            LocalDateTime.parse(texto)
        } catch (e: DateTimeParseException) {
            throw DatoInvalido("fecha_hora", "Formato esperado: AAAA-MM-DDTHH:MM")
        }
        // RN-03: no se programa una cita en una fecha anterior a hoy.
        if (fechaHora.toLocalDate().isBefore(hoy())) {
            throw DatoInvalido("fecha_hora", "La cita no puede programarse en el pasado")
        }
        val cita = Cita(secuencia.incrementAndGet(), mascota, especie.uppercase(), duenio,
            fechaHora.toString().take(16), motivo, "PROGRAMADA")
        citas += cita
        return cita
    }

    fun atender(id: Long): Cita {
        val i = citas.indexOfFirst { it.id == id }
        if (i < 0) throw NoEncontrado("No existe la cita $id")
        val atendida = citas[i].copy(estado = "ATENDIDA")
        citas[i] = atendida
        return atendida
    }

    private fun obligatorio(campo: String, valor: String?): String =
        valor?.trim()?.takeIf { it.isNotEmpty() } ?: throw DatoInvalido(campo, "El campo $campo es obligatorio")
}
