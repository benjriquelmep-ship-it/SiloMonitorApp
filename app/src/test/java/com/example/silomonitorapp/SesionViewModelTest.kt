package com.example.silomonitorapp

import android.app.Application
import com.example.silomonitorapp.data.sesion.DatosRegistro
import com.example.silomonitorapp.data.sesion.SesionRepository
import com.example.silomonitorapp.domain.Rol
import com.example.silomonitorapp.domain.Usuario
import com.example.silomonitorapp.ui.viewmodel.SesionViewModel
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

// PRUEBAS UNITARIAS de SesionViewModel: qué mensaje devuelve a cada pantalla y cuándo
// publica (o borra) el usuario conectado. El repositorio se reemplaza por un mock de MockK.
@OptIn(ExperimentalCoroutinesApi::class)
class SesionViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var application: Application
    private lateinit var repository: SesionRepository

    private val operario = Usuario("operario", "Operario El Paico", Rol.OPERARIO, setOf("Granja El Paico"))
    private val datos = DatosRegistro("pedro.soto", "Pedro Soto", "Granja Pomaire", "Nueva2026", "¿Ciudad donde naciste?", "talca")

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        application = mockk(relaxed = true)
        repository = mockk(relaxed = true)
        coEvery { repository.usuarioGuardado() } returns null
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun crear() = SesionViewModel(application, repository)

    // ---------- Sesión guardada ----------

    @Test
    fun `al abrir restaura la sesion guardada y queda listo`() = runTest(testDispatcher) {
        coEvery { repository.usuarioGuardado() } returns operario

        val viewModel = crear()
        viewModel.listo.value shouldBe false
        advanceUntilIdle()

        viewModel.usuario.value shouldBe operario
        viewModel.listo.value shouldBe true
    }

    @Test
    fun `sin sesion guardada el usuario es null`() = runTest(testDispatcher) {
        val viewModel = crear()
        advanceUntilIdle()

        viewModel.usuario.value shouldBe null
        viewModel.listo.value shouldBe true
    }

    @Test
    fun `si falla la lectura de la sesion igual queda listo`() = runTest(testDispatcher) {
        coEvery { repository.usuarioGuardado() } throws IllegalStateException("base no disponible")

        val viewModel = crear()
        advanceUntilIdle()

        viewModel.usuario.value shouldBe null
        viewModel.listo.value shouldBe true
    }

    // ---------- Login ----------

    @Test
    fun `campos vacios devuelven mensaje sin consultar el repositorio`() = runTest(testDispatcher) {
        val viewModel = crear()

        viewModel.iniciarSesion("", "clave") shouldBe "Ingresa tu usuario y contraseña."
        viewModel.iniciarSesion("admin", " ") shouldBe "Ingresa tu usuario y contraseña."
        coVerify(exactly = 0) { repository.iniciarSesion(any(), any()) }
    }

    @Test
    fun `credenciales incorrectas devuelven error`() = runTest(testDispatcher) {
        coEvery { repository.iniciarSesion("operario", "mala") } returns null
        val viewModel = crear()
        advanceUntilIdle()

        viewModel.iniciarSesion("operario", "mala") shouldBe "Usuario o contraseña incorrectos."
        viewModel.usuario.value shouldBe null
    }

    @Test
    fun `login correcto publica el usuario`() = runTest(testDispatcher) {
        coEvery { repository.iniciarSesion("operario", "Operario2026!") } returns operario
        val viewModel = crear()
        advanceUntilIdle()

        viewModel.iniciarSesion("operario", "Operario2026!") shouldBe null
        viewModel.usuario.value shouldBe operario
    }

    // ---------- Registro ----------

    @Test
    fun `registro correcto deja la sesion iniciada con la cuenta nueva`() = runTest(testDispatcher) {
        val nuevo = Usuario("pedro.soto", "Pedro Soto", Rol.OPERARIO, setOf("Granja Pomaire"))
        coEvery { repository.registrar(datos) } returns Result.success(nuevo)
        val viewModel = crear()
        advanceUntilIdle()

        viewModel.registrar(datos) shouldBe null
        viewModel.usuario.value shouldBe nuevo
    }

    @Test
    fun `registro rechazado devuelve el mensaje y no inicia sesion`() = runTest(testDispatcher) {
        coEvery { repository.registrar(datos) } returns Result.failure(Exception("El usuario 'pedro.soto' ya existe."))
        val viewModel = crear()
        advanceUntilIdle()

        viewModel.registrar(datos) shouldBe "El usuario 'pedro.soto' ya existe."
        viewModel.usuario.value shouldBe null
    }

    // ---------- Recuperación de contraseña ----------

    @Test
    fun `preguntaDe devuelve la pregunta del repositorio`() = runTest(testDispatcher) {
        coEvery { repository.preguntaDe("ana") } returns "¿Ciudad donde naciste?"

        crear().preguntaDe("ana") shouldBe "¿Ciudad donde naciste?"
    }

    @Test
    fun `restablecer correcto devuelve null y con error devuelve el mensaje`() = runTest(testDispatcher) {
        coEvery { repository.restablecerClave("ana", "melipilla", "Otra2026") } returns Result.success(Unit)
        coEvery { repository.restablecerClave("ana", "otra", "Otra2026") } returns
                Result.failure(Exception("La respuesta de seguridad no es correcta."))
        val viewModel = crear()

        viewModel.restablecerClave("ana", "melipilla", "Otra2026") shouldBe null
        viewModel.restablecerClave("ana", "otra", "Otra2026") shouldBe "La respuesta de seguridad no es correcta."
    }

    // ---------- Perfil ----------

    @Test
    fun `actualizar perfil sin sesion devuelve mensaje`() = runTest(testDispatcher) {
        val viewModel = crear()
        advanceUntilIdle()

        viewModel.actualizarPerfil("Nuevo", "clave", null) shouldBe "No hay una sesión iniciada."
    }

    @Test
    fun `actualizar perfil correcto publica el nombre nuevo`() = runTest(testDispatcher) {
        coEvery { repository.usuarioGuardado() } returns operario
        val actualizado = operario.copy(nombre = "Juan Operario")
        coEvery { repository.actualizarPerfil("operario", "Juan Operario", "Operario2026!", null) } returns Result.success(actualizado)
        val viewModel = crear()
        advanceUntilIdle()

        viewModel.actualizarPerfil("Juan Operario", "Operario2026!", null) shouldBe null
        viewModel.usuario.value?.nombre shouldBe "Juan Operario"
    }

    @Test
    fun `actualizar perfil con clave incorrecta devuelve el error`() = runTest(testDispatcher) {
        coEvery { repository.usuarioGuardado() } returns operario
        coEvery { repository.actualizarPerfil(any(), any(), any(), any()) } returns
                Result.failure(Exception("La contraseña actual no es correcta."))
        val viewModel = crear()
        advanceUntilIdle()

        viewModel.actualizarPerfil("X", "mala", null) shouldBe "La contraseña actual no es correcta."
        viewModel.usuario.value shouldBe operario
    }

    // ---------- Cerrar sesión ----------

    @Test
    fun `cerrar sesion borra el usuario`() = runTest(testDispatcher) {
        coEvery { repository.usuarioGuardado() } returns operario
        val viewModel = crear()
        advanceUntilIdle()

        viewModel.cerrarSesion()

        viewModel.usuario.value shouldBe null
        verify { repository.cerrarSesion() }
    }
}
