package com.example.silomonitorapp

import com.example.silomonitorapp.domain.CantidadInvalidaException
import com.example.silomonitorapp.domain.Carga
import com.example.silomonitorapp.domain.Consumo
import com.example.silomonitorapp.domain.ErrorReglaTerreno
import com.example.silomonitorapp.domain.OperacionStock
import com.example.silomonitorapp.domain.SaldoNegativoException
import com.example.silomonitorapp.domain.SobrellenadoException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.jupiter.api.Test

// PRUEBAS UNITARIAS de la jerarquía OperacionStock (herencia y polimorfismo)
// y de las excepciones propias ErrorReglaTerreno.
class OperacionStockTest {

    @Test
    fun `carga suma al stock y consumo resta`() {
        Carga(500.0).aplicar(stockActual = 1_000.0, capacidadMaxima = 2_000.0) shouldBe 1_500.0
        Consumo(300.0).aplicar(stockActual = 1_000.0, capacidadMaxima = 2_000.0) shouldBe 700.0
    }

    @Test
    fun `polimorfismo - la misma llamada se comporta distinto segun la subclase`() {
        val operaciones: List<OperacionStock> = listOf(Carga(1_000.0), Consumo(400.0), Carga(200.0))

        // Se aplican una tras otra sin preguntar de qué tipo es cada una.
        val stockFinal = operaciones.fold(500.0) { stock, op -> op.aplicar(stock, capacidadMaxima = 5_000.0) }

        stockFinal shouldBe 1_300.0
        operaciones.map { it.tipo } shouldBe listOf("CARGA", "CONSUMO", "CARGA")
    }

    @Test
    fun `la fabrica crea la subclase correcta`() {
        OperacionStock.crear(esCarga = true, cantidadKg = 10.0).shouldBeInstanceOf<Carga>()
        OperacionStock.crear(esCarga = false, cantidadKg = 10.0).shouldBeInstanceOf<Consumo>()
    }

    @Test
    fun `carga que supera la capacidad lanza SobrellenadoException con el exceso`() {
        val error = shouldThrow<SobrellenadoException> {
            Carga(600.0).aplicar(stockActual = 1_500.0, capacidadMaxima = 2_000.0)
        }
        error.excesoKg shouldBe 100.0
        error.message shouldBe "Bloqueo de Sobrellenado: Excede la capacidad por 100 kg."
    }

    @Test
    fun `consumo mayor al stock lanza SaldoNegativoException`() {
        val error = shouldThrow<SaldoNegativoException> {
            Consumo(1_200.0).aplicar(stockActual = 1_000.0, capacidadMaxima = 2_000.0)
        }
        error.disponibleKg shouldBe 1_000.0
    }

    @Test
    fun `cantidad cero o negativa lanza CantidadInvalidaException en cualquier subclase`() {
        shouldThrow<CantidadInvalidaException> { Carga(0.0).aplicar(100.0, 1_000.0) }
        shouldThrow<CantidadInvalidaException> { Consumo(-5.0).aplicar(100.0, 1_000.0) }
    }

    @Test
    fun `todas las excepciones heredan de ErrorReglaTerreno`() {
        val errores: List<ErrorReglaTerreno> = listOf(
            CantidadInvalidaException(), SobrellenadoException(1.0), SaldoNegativoException(1.0),
        )
        errores.forEach { it.shouldBeInstanceOf<Exception>() }
    }

    @Test
    fun `cada subclase describe la operacion a su manera`() {
        Carga(500.0).descripcion() shouldBe "Carga de 500 kg"
        Consumo(200.0).descripcion() shouldBe "Consumo de 200 kg consumidos por las aves"
        Carga(1.0).etiqueta shouldBe "Carga"
        Consumo(1.0).etiqueta shouldBe "Consumo"
    }
}
