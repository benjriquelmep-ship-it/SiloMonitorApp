package com.example.silomonitorapp.domain

/**
 * Validaciones de los formularios de cuenta (registro, recuperación y perfil).
 * Igual que ValidadorFormularios: no conoce la interfaz, solo devuelve el mensaje de error
 * del campo o null si el valor es válido.
 */
object ValidadorCuentas {

    const val LARGO_MINIMO_CLAVE = 8

    /** Granjas que puede elegir un usuario nuevo al registrarse. */
    val GRANJAS = listOf("Granja El Paico", "Granja Pomaire", "Granja Melipilla")

    /** Preguntas de seguridad para recuperar la contraseña. */
    val PREGUNTAS = listOf(
        "¿Nombre de tu primera mascota?",
        "¿Ciudad donde naciste?",
        "¿Nombre de tu escuela básica?",
    )

    // Usuario: 4 a 20 caracteres, letras minúsculas, números, punto o guion bajo.
    fun validarNombreUsuario(usuario: String): String? = when {
        usuario.isBlank() -> "El usuario es obligatorio"
        !Regex("^[a-z0-9._]{4,20}$").matches(usuario.trim().lowercase()) ->
            "Entre 4 y 20 caracteres: letras, números, punto o guion bajo"
        else -> null
    }

    fun validarNombre(nombre: String): String? = when {
        nombre.isBlank() -> "El nombre es obligatorio"
        nombre.trim().length < 3 -> "Escribe al menos 3 caracteres"
        else -> null
    }

    // Contraseña nueva: mínimo 8 caracteres, con letras y números.
    fun validarClaveNueva(clave: String): String? = when {
        clave.isBlank() -> "La contraseña es obligatoria"
        clave.length < LARGO_MINIMO_CLAVE -> "Mínimo $LARGO_MINIMO_CLAVE caracteres"
        !clave.any { it.isLetter() } || !clave.any { it.isDigit() } -> "Debe tener letras y números"
        else -> null
    }

    fun validarConfirmacion(clave: String, confirmacion: String): String? = when {
        confirmacion.isBlank() -> "Repite la contraseña"
        clave != confirmacion -> "Las contraseñas no coinciden"
        else -> null
    }

    fun validarGranja(granja: String?): String? =
        if (granja.isNullOrBlank()) "Elige tu granja" else null

    fun validarPregunta(pregunta: String?): String? =
        if (pregunta.isNullOrBlank()) "Elige una pregunta de seguridad" else null

    fun validarRespuesta(respuesta: String): String? =
        if (respuesta.trim().length < 2) "Escribe la respuesta" else null
}
