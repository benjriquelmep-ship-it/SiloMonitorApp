package com.example.silomonitorapp.data.sesion

import android.content.Context
import android.content.SharedPreferences
import com.example.silomonitorapp.data.local.AppDatabase
import com.example.silomonitorapp.data.local.UsuarioDao
import com.example.silomonitorapp.data.local.UsuarioEntity
import com.example.silomonitorapp.data.local.aDominio
import com.example.silomonitorapp.domain.Rol
import com.example.silomonitorapp.domain.Usuario

/** Datos que llegan del formulario de registro. */
data class DatosRegistro(
    val usuario: String,
    val nombre: String,
    val granja: String,
    val clave: String,
    val pregunta: String,
    val respuesta: String,
)

/**
 * REPOSITORY de cuentas y sesión.
 *  - Las cuentas viven en Room (tabla 'usuarios'), con la clave y la respuesta en SHA-256.
 *  - La sesión abierta (solo el nombre de usuario) se recuerda en SharedPreferences.
 * Las dos fuentes llegan por constructor para reemplazarlas por mocks en las pruebas.
 */
class SesionRepository(
    private val preferencias: SharedPreferences,
    private val usuarioDao: UsuarioDao,
) {

    // Constructor que usa la app: abre el archivo de preferencias y la base Room.
    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE),
        AppDatabase.obtenerBaseDatos(context).usuarioDao(),
    )

    // La primera vez (tabla vacía) carga las 4 cuentas de prueba, una por rol.
    suspend fun asegurarCuentasDemo() {
        if (usuarioDao.contar() == 0) usuarioDao.insertarTodos(UsuariosDemo.cuentasIniciales())
    }

    // Al abrir la app: si había una sesión guardada, devuelve ese usuario.
    suspend fun usuarioGuardado(): Usuario? {
        val guardado = preferencias.getString(CLAVE_USUARIO, null) ?: return null
        asegurarCuentasDemo()
        return usuarioDao.buscar(guardado)?.aDominio()
    }

    // LOGIN: busca la cuenta y compara el hash de la contraseña.
    suspend fun iniciarSesion(usuario: String, clave: String): Usuario? {
        asegurarCuentasDemo()
        val cuenta = usuarioDao.buscar(normalizar(usuario)) ?: return null
        if (sha256(clave) != cuenta.hashClave) return null
        guardarSesion(cuenta.usuario)
        return cuenta.aDominio()
    }

    // REGISTRO: crea un OPERARIO de la granja elegida y deja la sesión iniciada.
    // Los roles con más privilegios (Supervisor, Jefatura, Admin) no se pueden auto-asignar.
    suspend fun registrar(datos: DatosRegistro): Result<Usuario> {
        asegurarCuentasDemo()
        val usuario = normalizar(datos.usuario)
        if (usuarioDao.buscar(usuario) != null) {
            return Result.failure(Exception("El usuario '$usuario' ya existe."))
        }
        val nueva = UsuarioEntity(
            usuario = usuario,
            nombre = datos.nombre.trim(),
            rol = Rol.OPERARIO.name,
            granjas = datos.granja,
            hashClave = sha256(datos.clave),
            preguntaSeguridad = datos.pregunta,
            hashRespuesta = sha256(normalizar(datos.respuesta)),
        )
        usuarioDao.insertar(nueva)
        guardarSesion(usuario)
        return Result.success(nueva.aDominio())
    }

    // RECUPERACIÓN paso 1: devuelve la pregunta de seguridad del usuario (null si no existe).
    suspend fun preguntaDe(usuario: String): String? {
        asegurarCuentasDemo()
        return usuarioDao.buscar(normalizar(usuario))?.preguntaSeguridad
    }

    // RECUPERACIÓN paso 2: si la respuesta coincide, guarda la contraseña nueva.
    suspend fun restablecerClave(usuario: String, respuesta: String, nuevaClave: String): Result<Unit> {
        val cuenta = usuarioDao.buscar(normalizar(usuario))
            ?: return Result.failure(Exception("No existe una cuenta con ese usuario."))
        if (sha256(normalizar(respuesta)) != cuenta.hashRespuesta) {
            return Result.failure(Exception("La respuesta de seguridad no es correcta."))
        }
        usuarioDao.actualizar(cuenta.copy(hashClave = sha256(nuevaClave)))
        return Result.success(Unit)
    }

    // PERFIL: cambia el nombre y, si viene, la contraseña. Siempre pide la contraseña actual.
    suspend fun actualizarPerfil(
        usuario: String,
        nombre: String,
        claveActual: String,
        nuevaClave: String?,
    ): Result<Usuario> {
        val cuenta = usuarioDao.buscar(usuario)
            ?: return Result.failure(Exception("La cuenta ya no existe."))
        if (sha256(claveActual) != cuenta.hashClave) {
            return Result.failure(Exception("La contraseña actual no es correcta."))
        }
        val actualizada = cuenta.copy(
            nombre = nombre.trim(),
            hashClave = if (nuevaClave.isNullOrBlank()) cuenta.hashClave else sha256(nuevaClave),
        )
        usuarioDao.actualizar(actualizada)
        return Result.success(actualizada.aDominio())
    }

    // Borra la sesión guardada (botón salir).
    fun cerrarSesion() {
        preferencias.edit().remove(CLAVE_USUARIO).apply()
    }

    private fun guardarSesion(usuario: String) {
        preferencias.edit().putString(CLAVE_USUARIO, usuario).apply()
    }

    private fun normalizar(texto: String) = texto.trim().lowercase()

    private fun sha256(texto: String) = UsuariosDemo.sha256(texto)

    companion object {
        const val ARCHIVO = "sesion_silomonitor"
        const val CLAVE_USUARIO = "usuario"
    }
}
