package com.example.silomonitorapp.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.silomonitorapp.data.sesion.DatosRegistro
import com.example.silomonitorapp.domain.ValidadorCuentas
import com.example.silomonitorapp.ui.components.AriztiaTopBar
import com.example.silomonitorapp.ui.components.CampoFormulario
import com.example.silomonitorapp.ui.components.OpcionesSeleccion
import com.example.silomonitorapp.ui.theme.SiloMonitorAppTheme
import kotlinx.coroutines.launch

// PANTALLA de registro de usuarios. La cuenta nueva queda como Operario de la granja elegida;
// los roles con más privilegios los define la empresa (cuentas de Supervisor, Jefatura y Admin).
@Composable
fun RegistroScreen(
    onRegistrar: suspend (DatosRegistro) -> String?, // devuelve el error o null si se creó
    onVolver: () -> Unit,
) {
    val scope = rememberCoroutineScope()

    var usuario by rememberSaveable { mutableStateOf("") }
    var nombre by rememberSaveable { mutableStateOf("") }
    var granja by rememberSaveable { mutableStateOf<String?>(null) }
    var clave by remember { mutableStateOf("") }
    var confirmacion by remember { mutableStateOf("") }
    var pregunta by rememberSaveable { mutableStateOf<String?>(null) }
    var respuesta by remember { mutableStateOf("") }

    var errorUsuario by remember { mutableStateOf<String?>(null) }
    var errorNombre by remember { mutableStateOf<String?>(null) }
    var errorGranja by remember { mutableStateOf<String?>(null) }
    var errorClave by remember { mutableStateOf<String?>(null) }
    var errorConfirmacion by remember { mutableStateOf<String?>(null) }
    var errorPregunta by remember { mutableStateOf<String?>(null) }
    var errorRespuesta by remember { mutableStateOf<String?>(null) }
    var errorGeneral by remember { mutableStateOf<String?>(null) }
    var guardando by remember { mutableStateOf(false) }

    // Valida todos los campos con ValidadorCuentas; si están bien, crea la cuenta.
    fun crearCuenta() {
        errorUsuario = ValidadorCuentas.validarNombreUsuario(usuario)
        errorNombre = ValidadorCuentas.validarNombre(nombre)
        errorGranja = ValidadorCuentas.validarGranja(granja)
        errorClave = ValidadorCuentas.validarClaveNueva(clave)
        errorConfirmacion = ValidadorCuentas.validarConfirmacion(clave, confirmacion)
        errorPregunta = ValidadorCuentas.validarPregunta(pregunta)
        errorRespuesta = ValidadorCuentas.validarRespuesta(respuesta)
        val hayErrores = listOf(
            errorUsuario, errorNombre, errorGranja, errorClave, errorConfirmacion, errorPregunta, errorRespuesta,
        ).any { it != null }
        if (hayErrores) return

        scope.launch {
            guardando = true
            errorGeneral = onRegistrar(
                DatosRegistro(usuario, nombre, granja.orEmpty(), clave, pregunta.orEmpty(), respuesta)
            )
            guardando = false
        }
    }

    Scaffold(topBar = { AriztiaTopBar(titulo = "Crear cuenta", onVolver = onVolver) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(16.dp),
        ) {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Datos de la cuenta", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "Las cuentas nuevas quedan como Operario de la granja que elijas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    CampoFormulario(
                        valor = usuario,
                        onCambio = { usuario = it; errorUsuario = null; errorGeneral = null },
                        etiqueta = "Usuario",
                        icono = Icons.Filled.Person,
                        error = errorUsuario,
                    )
                    CampoFormulario(
                        valor = nombre,
                        onCambio = { nombre = it; errorNombre = null },
                        etiqueta = "Nombre completo",
                        icono = Icons.Filled.Badge,
                        error = errorNombre,
                    )
                    OpcionesSeleccion(
                        titulo = "Granja",
                        opciones = ValidadorCuentas.GRANJAS,
                        seleccionada = granja,
                        onSeleccionar = { granja = it; errorGranja = null },
                        error = errorGranja,
                    )
                    CampoFormulario(
                        valor = clave,
                        onCambio = { clave = it; errorClave = null },
                        etiqueta = "Contraseña (mín. 8, letras y números)",
                        icono = Icons.Filled.Lock,
                        error = errorClave,
                        esClave = true,
                    )
                    CampoFormulario(
                        valor = confirmacion,
                        onCambio = { confirmacion = it; errorConfirmacion = null },
                        etiqueta = "Repetir contraseña",
                        icono = Icons.Filled.Lock,
                        error = errorConfirmacion,
                        esClave = true,
                    )
                    OpcionesSeleccion(
                        titulo = "Pregunta de seguridad (para recuperar la contraseña)",
                        opciones = ValidadorCuentas.PREGUNTAS,
                        seleccionada = pregunta,
                        onSeleccionar = { pregunta = it; errorPregunta = null },
                        error = errorPregunta,
                    )
                    CampoFormulario(
                        valor = respuesta,
                        onCambio = { respuesta = it; errorRespuesta = null },
                        etiqueta = "Respuesta",
                        icono = Icons.Filled.QuestionAnswer,
                        error = errorRespuesta,
                        imeAction = ImeAction.Done,
                        onListo = ::crearCuenta,
                    )

                    // ANIMACIÓN: el error del servidor local (ej: usuario repetido) aparece suavemente.
                    AnimatedVisibility(visible = errorGeneral != null) {
                        Text(errorGeneral.orEmpty(), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = ::crearCuenta,
                        enabled = !guardando,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        if (guardando) {
                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.PersonAdd, contentDescription = null)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("Crear cuenta")
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RegistroScreenPreview() {
    SiloMonitorAppTheme { RegistroScreen(onRegistrar = { null }, onVolver = {}) }
}
