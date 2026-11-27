package pe.upeu.vetandina.servicio

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put
import java.time.LocalDate

@SpringBootTest
@AutoConfigureMockMvc
class CitasApiTest(@Autowired val mvc: MockMvc) {

    private fun token(usuario: String, clave: String): String {
        val json = mvc.post("/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"usuario":"$usuario","clave":"$clave"}"""
        }.andExpect { status { isOk() } }.andReturn().response.contentAsString
        return Regex("\"token\":\"([^\"]+)\"").find(json)!!.groupValues[1]
    }

    @Test
    fun `login devuelve token, rol y expiraEn`() {
        mvc.post("/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"usuario":"recepcion","clave":"Recepcion123"}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.token") { exists() }
            jsonPath("$.rol") { value("RECEPCION") }
            jsonPath("$.expiraEn") { value(3600) }
        }
    }

    @Test
    fun `clave incorrecta responde 401`() {
        mvc.post("/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"usuario":"recepcion","clave":"mala"}"""
        }.andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `RN-01 sin token la lista responde 401`() {
        mvc.get("/api/citas").andExpect {
            status { isUnauthorized() }
            jsonPath("$.mensaje") { exists() }
        }
    }

    @Test
    fun `la lista de hoy usa fecha_hora y viene paginada`() {
        val t = token("recepcion", "Recepcion123")
        mvc.get("/api/citas") { header("Authorization", "Bearer $t") }.andExpect {
            status { isOk() }
            jsonPath("$.contenido[0].fecha_hora") { exists() }
            jsonPath("$.pagina") { value(1) }
            jsonPath("$.total") { value(5) }
        }
    }

    @Test
    fun `RN-03 una cita en el pasado responde 400 con el campo`() {
        val t = token("recepcion", "Recepcion123")
        mvc.post("/api/citas") {
            header("Authorization", "Bearer $t")
            contentType = MediaType.APPLICATION_JSON
            content = """{"mascota":"Toby","especie":"PERRO","duenio":"Carla","fecha_hora":"2020-01-01T10:00","motivo":"Vacuna"}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.campo") { value("fecha_hora") }
            jsonPath("$.mensaje") { value("La cita no puede programarse en el pasado") }
        }
    }

    @Test
    fun `una cita futura se registra con 201`() {
        val t = token("recepcion", "Recepcion123")
        val manana = LocalDate.now().plusDays(1)
        mvc.post("/api/citas") {
            header("Authorization", "Bearer $t")
            contentType = MediaType.APPLICATION_JSON
            content = """{"mascota":"Toby","especie":"PERRO","duenio":"Carla","fecha_hora":"${manana}T10:00","motivo":"Vacuna"}"""
        }.andExpect {
            status { isCreated() }
            jsonPath("$.estado") { value("PROGRAMADA") }
        }
    }

    @Test
    fun `RN-02 recepcion no puede atender y recibe 403`() {
        val t = token("recepcion", "Recepcion123")
        mvc.put("/api/citas/41/atender") { header("Authorization", "Bearer $t") }.andExpect {
            status { isForbidden() }
            jsonPath("$.mensaje") { value("El rol no tiene el privilegio CITA_ATENDER") }
        }
    }

    @Test
    fun `RN-02 veterinario atiende la cita`() {
        val t = token("veterinario", "Veterinario123")
        mvc.put("/api/citas/42/atender") { header("Authorization", "Bearer $t") }.andExpect {
            status { isOk() }
            jsonPath("$.estado") { value("ATENDIDA") }
        }
    }
}
