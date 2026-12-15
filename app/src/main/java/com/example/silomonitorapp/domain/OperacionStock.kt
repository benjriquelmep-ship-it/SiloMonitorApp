package com.example.silomonitorapp.domain

// =====================================================================================
// PROGRAMACIÓN ORIENTADA A OBJETOS: operaciones sobre el stock de un silo.
//
//  - HERENCIA: Carga y Consumo heredan de la clase abstracta OperacionStock.
//  - POLIMORFISMO: quien usa una OperacionStock llama a aplicar() sin saber si es una
//    Carga o un Consumo; cada subclase sobrescribe (override) cómo cambia el stock y qué
//    regla valida.
//  - EXCEPCIONES PROPIAS: ErrorReglaTerreno es la clase base de los errores de negocio
//    (cantidad inválida, sobrellenado, saldo negativo).
// =====================================================================================

/** Clase base (sealed) de los errores de las reglas de terreno. */
sealed class ErrorReglaTerreno(mensaje: String) : Exception(mensaje)

/** La cantidad de kilos es 0 o negativa. */
class CantidadInvalidaException : ErrorReglaTerreno("La cantidad debe ser mayor a 0 kg.")

/** La carga dejaría el silo por sobre su capacidad máxima. */
class SobrellenadoException(val excesoKg: Double) :
    ErrorReglaTerreno("Bloqueo de Sobrellenado: Excede la capacidad por ${excesoKg.toInt()} kg.")

/** El consumo dejaría el stock en negativo. */
class SaldoNegativoException(val disponibleKg: Double) :
    ErrorReglaTerreno("Prevención de Saldo Negativo: Stock insuficiente (${disponibleKg.toInt()} kg disponibles).")

/**
 * CLASE ABSTRACTA: una operación que cambia el stock de un silo.
 * No se puede crear directamente; se crea una Carga o un Consumo.
 */
abstract class OperacionStock(val cantidadKg: Double) {

    /** Valor que se guarda en Room y se envía al microservicio ("CARGA" o "CONSUMO"). */
    abstract val tipo: String

    /** Nombre para mostrar en pantalla. */
    abstract val etiqueta: String

    /** Cada subclase define cómo cambia el stock (polimorfismo). */
    protected abstract fun calcular(stockActual: Double): Double

    /** Cada subclase define su propia regla de negocio; por defecto no valida nada. */
    protected open fun validar(nuevoStock: Double, stockActual: Double, capacidadMaxima: Double) {}

    /**
     * Pasos comunes a todas las operaciones (método plantilla):
     * 1) valida la cantidad, 2) calcula el stock nuevo, 3) aplica la regla de la subclase.
     * Lanza una ErrorReglaTerreno si alguna regla no se cumple.
     */
    fun aplicar(stockActual: Double, capacidadMaxima: Double): Double {
        if (cantidadKg <= 0.0) throw CantidadInvalidaException()
        val nuevoStock = calcular(stockActual)
        validar(nuevoStock, stockActual, capacidadMaxima)
        return nuevoStock
    }

    /** Texto corto de la operación; las subclases pueden sobrescribirlo. */
    open fun descripcion(): String = "$etiqueta de ${cantidadKg.toLong()} kg"

    companion object {
        /** Crea la subclase que corresponde (patrón fábrica). */
        fun crear(esCarga: Boolean, cantidadKg: Double): OperacionStock =
            if (esCarga) Carga(cantidadKg) else Consumo(cantidadKg)
    }
}

/** Ingreso de alimento al silo: suma al stock y no puede sobrepasar la capacidad. */
class Carga(cantidadKg: Double) : OperacionStock(cantidadKg) {
    override val tipo = "CARGA"
    override val etiqueta = "Carga"

    override fun calcular(stockActual: Double) = stockActual + cantidadKg

    override fun validar(nuevoStock: Double, stockActual: Double, capacidadMaxima: Double) {
        if (nuevoStock > capacidadMaxima) throw SobrellenadoException(nuevoStock - capacidadMaxima)
    }
}

/** Consumo de alimento por las aves: resta al stock y no puede dejarlo negativo. */
class Consumo(cantidadKg: Double) : OperacionStock(cantidadKg) {
    override val tipo = "CONSUMO"
    override val etiqueta = "Consumo"

    override fun calcular(stockActual: Double) = stockActual - cantidadKg

    override fun validar(nuevoStock: Double, stockActual: Double, capacidadMaxima: Double) {
        if (nuevoStock < 0.0) throw SaldoNegativoException(stockActual)
    }

    override fun descripcion(): String = "${super.descripcion()} consumidos por las aves"
}
