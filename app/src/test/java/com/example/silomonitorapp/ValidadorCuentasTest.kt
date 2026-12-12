package com.example.silomonitorapp

import com.example.silomonitorapp.domain.ValidadorCuentas
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

// PRUEBAS UNITARIAS de las reglas de los formularios de cuenta (registro, recuperación y perfil).
class ValidadorCuentasTest {

    @Test
    fun `nombre de usuario valido e invalido`() {
        ValidadorCuentas.validarNombreUsuario("ana.perez") shouldBe null
        ValidadorCuentas.validarNombreUsuario(" Ana_2 ") shouldBe null
        ValidadorCuentas.validarNombreUsuario("") shouldBe "El usuario es obligatorio"
        ValidadorCuentas.validarNombreUsuario("ana") shouldBe "Entre 4 y 20 caracteres: letras, números, punto o guion bajo"
        ValidadorCuentas.validarNombreUsuario("ana pérez") shouldBe "Entre 4 y 20 caracteres: letras, números, punto o guion bajo"
    }

    @Test
    fun `nombre obligatorio y con minimo 3 letras`() {
        ValidadorCuentas.validarNombre("Ana Pérez") shouldBe null
        ValidadorCuentas.validarNombre(" ") shouldBe "El nombre es obligatorio"
        ValidadorCuentas.validarNombre("Al") shouldBe "Escribe al menos 3 caracteres"
    }

    @Test
    fun `clave nueva exige 8 caracteres con letras y numeros`() {
        ValidadorCuentas.validarClaveNueva("Silo2026") shouldBe null
        ValidadorCuentas.validarClaveNueva("") shouldBe "La contraseña es obligatoria"
        ValidadorCuentas.validarClaveNueva("ab12") shouldBe "Mínimo 8 caracteres"
        ValidadorCuentas.validarClaveNueva("solamenteletras") shouldBe "Debe tener letras y números"
        ValidadorCuentas.validarClaveNueva("12345678") shouldBe "Debe tener letras y números"
    }

    @Test
    fun `confirmacion debe coincidir`() {
        ValidadorCuentas.validarConfirmacion("Silo2026", "Silo2026") shouldBe null
        ValidadorCuentas.validarConfirmacion("Silo2026", "") shouldBe "Repite la contraseña"
        ValidadorCuentas.validarConfirmacion("Silo2026", "Silo2027") shouldBe "Las contraseñas no coinciden"
    }

    @Test
    fun `granja pregunta y respuesta obligatorias`() {
        ValidadorCuentas.validarGranja(null) shouldBe "Elige tu granja"
        ValidadorCuentas.validarGranja("Granja Pomaire") shouldBe null
        ValidadorCuentas.validarPregunta("") shouldBe "Elige una pregunta de seguridad"
        ValidadorCuentas.validarPregunta(ValidadorCuentas.PREGUNTAS.first()) shouldBe null
        ValidadorCuentas.validarRespuesta(" a ") shouldBe "Escribe la respuesta"
        ValidadorCuentas.validarRespuesta("Talca") shouldBe null
    }
}
