package com.example.silomonitorapp.domain

/**
 * Reglas de negocio de terreno (Ariztía), sin dependencias de Android
 * para poder probarlas con tests unitarios.
 */
object ReglasTerreno {

    /**
     * Calcula el nuevo nivel del silo tras una carga o un consumo.
     * Usa POLIMORFISMO: crea una Carga o un Consumo (subclases de OperacionStock) y llama a
     * aplicar(), que cada una resuelve a su manera. Las excepciones de negocio
     * (ErrorReglaTerreno) se capturan y se devuelven como Result.failure con su mensaje.
     */
    fun calcularNuevoNivel(
        nivelActual: Double,
        capacidadMaxima: Double,
        cantidadKg: Double,
        esCarga: Boolean
    ): Result<Double> =
        try {
            Result.success(OperacionStock.crear(esCarga, cantidadKg).aplicar(nivelActual, capacidadMaxima))
        } catch (e: ErrorReglaTerreno) {
            Result.failure(e)
        }

    /**
     * Valida los datos maestros de un silo antes de darlo de alta o editarlo.
     * Devuelve el mensaje de error, o null si los datos son válidos.
     */
    fun validarSilo(
        codigo: String,
        nombre: String,
        granja: String,
        capacidadMaxima: Double,
        stockActual: Double,
        consumoPromedioDiario: Double,
        latitud: Double,
        longitud: Double
    ): String? = when {
        codigo.isBlank() -> "El código del silo es obligatorio."
        // Sin espacios ni símbolos: el mismo código va impreso en el QR del silo
        !Regex("^[A-Z0-9-]{1,20}$").matches(codigo) -> "El código solo puede tener letras, números y guiones (máx. 20)."
        nombre.isBlank() -> "El nombre del silo es obligatorio."
        granja.isBlank() -> "La granja es obligatoria."
        capacidadMaxima <= 0 -> "La capacidad máxima debe ser mayor a 0 kg."
        stockActual < 0 -> "El stock no puede ser negativo."
        stockActual > capacidadMaxima -> "El stock no puede superar la capacidad máxima."
        consumoPromedioDiario < 0 -> "El consumo diario no puede ser negativo."
        latitud !in -90.0..90.0 || longitud !in -180.0..180.0 -> "Las coordenadas no son válidas."
        else -> null
    }

    /** Kilos sugeridos para un camión de reposición: lo que falta para llenar el silo. */
    fun kgSugeridosReposicion(stockActual: Double, capacidadMaxima: Double): Double =
        (capacidadMaxima - stockActual).coerceAtLeast(0.0)

    /**
     * Valida una solicitud de camión: la carga pedida debe caber en el silo.
     * Devuelve el mensaje de error, o null si es válida.
     */
    fun validarSolicitudCamion(stockActual: Double, capacidadMaxima: Double, kgSolicitados: Double): String? {
        val espacioLibre = kgSugeridosReposicion(stockActual, capacidadMaxima)
        return when {
            kgSolicitados <= 0 -> "La cantidad debe ser mayor a 0 kg."
            kgSolicitados > espacioLibre -> "Solo caben ${espacioLibre.toInt()} kg en el silo."
            else -> null
        }
    }

    /** Horas de autonomía = (Stock actual / Consumo promedio diario) * 24 */
    fun horasAutonomia(stockActualKg: Double, consumoPromedioDiarioKg: Double): Double? =
        if (consumoPromedioDiarioKg > 0.0) stockActualKg / consumoPromedioDiarioKg * 24 else null
}
