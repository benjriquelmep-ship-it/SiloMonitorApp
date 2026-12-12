package com.example.silomonitorapp.data

import android.content.SharedPreferences
import com.example.silomonitorapp.data.local.UsuarioDao
import com.example.silomonitorapp.data.local.UsuarioEntity
import com.example.silomonitorapp.data.local.aDominio
import com.example.silomonitorapp.data.sesion.DatosRegistro
import com.example.silomonitorapp.data.sesion.SesionRepository
import com.example.silomonitorapp.data.sesion.UsuariosDemo
import com.example.silomonitorapp.domain.Rol
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

// PRUEBAS UNITARIAS de SesionRepository: login, registro, recuperación de contraseña y perfil.
// Qué se mockea: UsuarioDao (Room) y SharedPreferences (sesión recordada).
// El DAO tiene funciones normales (no suspend), por eso se usa every/verify y no coEvery.
// Qué se prueba: los hashes, las reglas (usuario repetido, respuesta incorrecta...) y qué se guarda.
class SesionRepositoryTest {

    private lateinit var preferencias: SharedPreferences
    private lateinit var editor: SharedPreferences.Editor
    private lateinit var dao: UsuarioDao
    private lateinit var repository: SesionRepository

    // Cuenta registrada de ejemplo: clave "Clave2026", respuesta "melipilla".
    private val ana = UsuarioEntity(
        usuario = "ana.perez",
        nombre = "Ana Pérez",
        rol = "OPERARIO",
        granjas = "Granja El Paico",
        hashClave = UsuariosDemo.sha256("Clave2026"),
        preguntaSeguridad = "¿Ciudad donde naciste?",
        hashRespuesta = UsuariosDemo.sha256("melipilla"),
    )

    private val datos = DatosRegistro(
        usuario = " Pedro.Soto ", nombre = " Pedro Soto ", granja = "Granja Pomaire",
        clave = "Nueva2026", pregunta = "¿Nombre de tu primera mascota?", respuesta = " Firulais ",
    )

    @BeforeEach
    fun setUp() {
        preferencias = mockk(relaxed = true)
        editor = mockk(relaxed = true)
        dao = mockk(relaxed = true)
        every { preferencias.edit() } returns editor
        every { editor.putString(any(), any()) } returns editor
        every { editor.remove(any()) } returns editor
        every { dao.contar() } returns 5
        every { dao.buscar(any()) } returns null
        every { dao.buscar("ana.perez") } returns ana
        repository = SesionRepository(preferencias, dao)
    }

    // ---------- Login ----------

    @Test
    fun `login correcto normaliza el usuario y guarda la sesion`() = runTest {
        val usuario = repository.iniciarSesion("  Ana.Perez ", "Clave2026")

        usuario?.nombre shouldBe "Ana Pérez"
        usuario?.rol shouldBe Rol.OPERARIO
        verify { editor.putString("usuario", "ana.perez") }
    }

    @Test
    fun `login con clave incorrecta devuelve null y no guarda sesion`() = runTest {
        repository.iniciarSesion("ana.perez", "otra-clave") shouldBe null
        verify(exactly = 0) { editor.putString(any(), any()) }
    }

    @Test
    fun `login de un usuario inexistente devuelve null`() = runTest {
        repository.iniciarSesion("nadie", "Clave2026") shouldBe null
    }

    @Test
    fun `la primera vez carga las 4 cuentas de prueba`() = runTest {
        every { dao.contar() } returns 0

        repository.iniciarSesion("admin", "Admin2026!")

        verify { dao.insertarTodos(match { lista -> lista.size == 4 && lista.any { it.usuario == "admin" } }) }
    }

    @Test
    fun `si ya hay cuentas no vuelve a cargar las de prueba`() = runTest {
        repository.iniciarSesion("ana.perez", "Clave2026")

        verify(exactly = 0) { dao.insertarTodos(any()) }
    }

    // ---------- Registro ----------

    @Test
    fun `registrar crea un operario con clave y respuesta en hash y deja la sesion iniciada`() = runTest {
        val guardada = slot<UsuarioEntity>()
        every { dao.insertar(capture(guardada)) } returns Unit

        val resultado = repository.registrar(datos)

        resultado.getOrThrow().rol shouldBe Rol.OPERARIO
        resultado.getOrThrow().granjasPermitidas shouldBe setOf("Granja Pomaire")
        guardada.captured.usuario shouldBe "pedro.soto"
        guardada.captured.nombre shouldBe "Pedro Soto"
        guardada.captured.hashClave shouldBe UsuariosDemo.sha256("Nueva2026")
        guardada.captured.hashRespuesta shouldBe UsuariosDemo.sha256("firulais")
        verify { editor.putString("usuario", "pedro.soto") }
    }

    @Test
    fun `registrar un usuario que ya existe falla y no inserta`() = runTest {
        val resultado = repository.registrar(datos.copy(usuario = "ana.perez"))

        resultado.exceptionOrNull()?.message shouldContain "ya existe"
        verify(exactly = 0) { dao.insertar(any()) }
    }

    // ---------- Recuperación de contraseña ----------

    @Test
    fun `preguntaDe devuelve la pregunta o null si no existe`() = runTest {
        repository.preguntaDe(" ANA.PEREZ ") shouldBe "¿Ciudad donde naciste?"
        repository.preguntaDe("nadie") shouldBe null
    }

    @Test
    fun `restablecer con la respuesta correcta guarda la clave nueva`() = runTest {
        val actualizada = slot<UsuarioEntity>()
        every { dao.actualizar(capture(actualizada)) } returns 1

        repository.restablecerClave("ana.perez", "  Melipilla ", "Otra2026").isSuccess shouldBe true

        actualizada.captured.hashClave shouldBe UsuariosDemo.sha256("Otra2026")
    }

    @Test
    fun `restablecer con respuesta incorrecta falla y no cambia nada`() = runTest {
        repository.restablecerClave("ana.perez", "santiago", "Otra2026")
            .exceptionOrNull()?.message shouldContain "no es correcta"
        verify(exactly = 0) { dao.actualizar(any()) }
    }

    @Test
    fun `restablecer para un usuario inexistente falla`() = runTest {
        repository.restablecerClave("nadie", "x", "Otra2026").isFailure shouldBe true
    }

    // ---------- Perfil ----------

    @Test
    fun `actualizar perfil cambia nombre y clave`() = runTest {
        val actualizada = slot<UsuarioEntity>()
        every { dao.actualizar(capture(actualizada)) } returns 1

        val resultado = repository.actualizarPerfil("ana.perez", " Ana María Pérez ", "Clave2026", "Nueva2027")

        resultado.getOrThrow().nombre shouldBe "Ana María Pérez"
        actualizada.captured.hashClave shouldBe UsuariosDemo.sha256("Nueva2027")
    }

    @Test
    fun `actualizar perfil sin clave nueva conserva la clave anterior`() = runTest {
        val actualizada = slot<UsuarioEntity>()
        every { dao.actualizar(capture(actualizada)) } returns 1

        repository.actualizarPerfil("ana.perez", "Ana", "Clave2026", null).isSuccess shouldBe true

        actualizada.captured.hashClave shouldBe ana.hashClave
    }

    @Test
    fun `actualizar perfil con la clave actual incorrecta falla`() = runTest {
        repository.actualizarPerfil("ana.perez", "Ana", "mala", null)
            .exceptionOrNull()?.message shouldContain "contraseña actual"
        verify(exactly = 0) { dao.actualizar(any()) }
    }

    @Test
    fun `actualizar perfil de una cuenta borrada falla`() = runTest {
        repository.actualizarPerfil("nadie", "X", "Clave2026", null).isFailure shouldBe true
    }

    // ---------- Sesión guardada ----------

    @Test
    fun `usuarioGuardado restaura la cuenta de la sesion recordada`() = runTest {
        every { preferencias.getString("usuario", null) } returns "ana.perez"

        repository.usuarioGuardado()?.usuario shouldBe "ana.perez"
    }

    @Test
    fun `sin sesion recordada usuarioGuardado es null`() = runTest {
        every { preferencias.getString("usuario", null) } returns null

        repository.usuarioGuardado() shouldBe null
    }

    @Test
    fun `cerrar sesion borra la sesion recordada`() {
        repository.cerrarSesion()

        verify { editor.remove("usuario") }
    }

    // ---------- Conversión a dominio ----------

    @Test
    fun `las cuentas de prueba se convierten con su rol y alcance`() {
        val cuentas = UsuariosDemo.cuentasIniciales().associateBy { it.usuario }

        cuentas.getValue("supervisor").aDominio().granjasPermitidas shouldBe setOf("Granja El Paico", "Granja Pomaire")
        cuentas.getValue("jefatura").aDominio().granjasPermitidas shouldBe null
        cuentas.getValue("admin").aDominio().rol shouldBe Rol.ADMIN
        cuentas.getValue("operario").hashRespuesta shouldBe UsuariosDemo.sha256("ariztia")
    }
}
