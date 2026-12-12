package com.example.silomonitorapp.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.silomonitorapp.data.sesion.DatosRegistro
import com.example.silomonitorapp.data.sesion.SesionRepository
import com.example.silomonitorapp.domain.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// VIEWMODEL de sesión y cuentas: login, registro, recuperación de contraseña y perfil.
// MainActivity lo observa: si 'usuario' es null muestra las pantallas de acceso; si no, la app.
// Cada función devuelve el mensaje de error para la pantalla, o null si salió bien.
class SesionViewModel(
    application: Application,
    // Inyectable para las pruebas unitarias; en la app usa Room + SharedPreferences.
    private val repository: SesionRepository = SesionRepository(application),
) : AndroidViewModel(application) {

    private val _usuario = MutableStateFlow<Usuario?>(null)
    val usuario: StateFlow<Usuario?> = _usuario.asStateFlow()

    // false mientras se revisa si había una sesión guardada (así no aparece el login un instante).
    private val _listo = MutableStateFlow(false)
    val listo: StateFlow<Boolean> = _listo.asStateFlow()

    init {
        viewModelScope.launch {
            _usuario.value = runCatching { repository.usuarioGuardado() }.getOrNull()
            _listo.value = true
        }
    }

    suspend fun iniciarSesion(usuario: String, clave: String): String? {
        if (usuario.isBlank() || clave.isBlank()) return "Ingresa tu usuario y contraseña."
        val autenticado = repository.iniciarSesion(usuario, clave)
            ?: return "Usuario o contraseña incorrectos."
        _usuario.value = autenticado
        return null
    }

    // Si el registro sale bien, la sesión queda iniciada con la cuenta nueva.
    suspend fun registrar(datos: DatosRegistro): String? =
        repository.registrar(datos).fold(
            onSuccess = { nuevo ->
                _usuario.value = nuevo
                null
            },
            onFailure = { it.message ?: "No se pudo crear la cuenta." },
        )

    /** Pregunta de seguridad del usuario, o null si no existe la cuenta. */
    suspend fun preguntaDe(usuario: String): String? = repository.preguntaDe(usuario)

    suspend fun restablecerClave(usuario: String, respuesta: String, nuevaClave: String): String? =
        repository.restablecerClave(usuario, respuesta, nuevaClave)
            .exceptionOrNull()
            ?.let { it.message ?: "No se pudo cambiar la contraseña." }

    // Perfil del usuario conectado. Si sale bien, la app muestra el nombre nuevo al instante.
    suspend fun actualizarPerfil(nombre: String, claveActual: String, nuevaClave: String?): String? {
        val actual = _usuario.value ?: return "No hay una sesión iniciada."
        return repository.actualizarPerfil(actual.usuario, nombre, claveActual, nuevaClave).fold(
            onSuccess = { actualizado ->
                _usuario.value = actualizado
                null
            },
            onFailure = { it.message ?: "No se pudo actualizar el perfil." },
        )
    }

    // Al quedar 'usuario' en null, la UI vuelve sola al inicio de sesión.
    fun cerrarSesion() {
        repository.cerrarSesion()
        _usuario.value = null
    }

    // Factory: le dice a Android cómo crear este ViewModel (necesita el Application).
    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(SesionViewModel::class.java)) {
                return SesionViewModel(application) as T
            }
            throw IllegalArgumentException("Clase ViewModel desconocida")
        }
    }
}
