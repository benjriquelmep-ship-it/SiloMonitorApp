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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.silomonitorapp.domain.ValidadorCuentas
import com.example.silomonitorapp.domain.ValidadorFormularios
import com.example.silomonitorapp.ui.components.AriztiaTopBar
import com.example.silomonitorapp.ui.components.CampoFormulario
import com.example.silomonitorapp.ui.theme.SemaforoNormal
import com.example.silomonitorapp.ui.theme.SiloMonitorAppTheme
import kotlinx.coroutines.launch

// PANTALLA de recuperación de contraseña en dos pasos:
// 1) el usuario escribe su nombre de usuario y se muestra su pregunta de seguridad;
// 2) responde la pregunta y elige una contraseña nueva.
@Composable
fun RecuperarClaveScreen(
    onBuscarPregunta: suspend (usuario: String) -> String?,              // null: no existe la cuenta
    onRestablecer: suspend (usuario: String, respuesta: String, nuevaClave: String) -> String?, // error o null
    onVolver: () -> Unit,
) {
    val scope = rememberCoroutineScope()

    var usuario by rememberSaveable { mutableStateOf("") }
    var pregunta by rememberSaveable { mutableStateOf<String?>(null) } // null = todavía en el paso 1
    var respuesta by remember { mutableStateOf("") }
    var clave by remember { mutableStateOf("") }
    var confirmacion by remember { mutableStateOf("") }
    var listo by rememberSaveable { mutableStateOf(false) }

    var errorUsuario by remember { mutableStateOf<String?>(null) }
    var errorRespuesta by remember { mutableStateOf<String?>(null) }
    var errorClave by remember { mutableStateOf<String?>(null) }
    var errorConfirmacion by remember { mutableStateOf<String?>(null) }
    var errorGeneral by remember { mutableStateOf<String?>(null) }
    var cargando by remember { mutableStateOf(false) }

    // Paso 1: busca la pregunta de seguridad del usuario.
    fun buscar() {
        errorUsuario = ValidadorFormularios.validarUsuario(usuario)
        if (errorUsuario != null) return
        scope.launch {
            cargando = true
            val encontrada = onBuscarPregunta(usuario)
            cargando = false
            if (encontrada == null) errorUsuario = "No existe una cuenta con ese usuario" else pregunta = encontrada
        }
    }

    // Paso 2: valida la respuesta y la contraseña nueva, y la guarda.
    fun restablecer() {
        errorRespuesta = ValidadorCuentas.validarRespuesta(respuesta)
        errorClave = ValidadorCuentas.validarClaveNueva(clave)
        errorConfirmacion = ValidadorCuentas.validarConfirmacion(clave, confirmacion)
        if (errorRespuesta != null || errorClave != null || errorConfirmacion != null) return
        scope.launch {
            cargando = true
            errorGeneral = onRestablecer(usuario, respuesta, clave)
            cargando = false
            if (errorGeneral == null) listo = true
        }
    }

    Scaffold(topBar = { AriztiaTopBar(titulo = "Recuperar contraseña", onVolver = onVolver) }) { padding ->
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
                    // Resultado final: contraseña cambiada.
                    AnimatedVisibility(visible = listo) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SemaforoNormal, modifier = Modifier.size(48.dp))
                            Text("Contraseña actualizada", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("Ya puedes iniciar sesión con tu contraseña nueva.")
                            Button(onClick = onVolver, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                                Text("Volver al inicio de sesión")
                            }
                        }
                    }

                    AnimatedVisibility(visible = !listo) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Paso 1: tu usuario", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            CampoFormulario(
                                valor = usuario,
                                onCambio = {
                                    usuario = it
                                    errorUsuario = null
                                    pregunta = null // si cambia el usuario, se vuelve al paso 1
                                },
                                etiqueta = "Usuario",
                                icono = Icons.Filled.Person,
                                error = errorUsuario,
                                imeAction = ImeAction.Done,
                                onListo = ::buscar,
                            )
                            if (pregunta == null) {
                                OutlinedButton(
                                    onClick = ::buscar,
                                    enabled = !cargando,
                                    modifier = Modifier.fillMaxWidth().height(52.dp),
                                ) { Text("Continuar") }
                            }

                            // ANIMACIÓN: el paso 2 aparece cuando se encuentra la pregunta.
                            AnimatedVisibility(visible = pregunta != null) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Paso 2: responde y elige una contraseña nueva", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(pregunta.orEmpty(), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                                    CampoFormulario(
                                        valor = respuesta,
                                        onCambio = { respuesta = it; errorRespuesta = null; errorGeneral = null },
                                        etiqueta = "Respuesta",
                                        icono = Icons.Filled.QuestionAnswer,
                                        error = errorRespuesta,
                                    )
                                    CampoFormulario(
                                        valor = clave,
                                        onCambio = { clave = it; errorClave = null },
                                        etiqueta = "Contraseña nueva",
                                        icono = Icons.Filled.Lock,
                                        error = errorClave,
                                        esClave = true,
                                    )
                                    CampoFormulario(
                                        valor = confirmacion,
                                        onCambio = { confirmacion = it; errorConfirmacion = null },
                                        etiqueta = "Repetir contraseña nueva",
                                        icono = Icons.Filled.Lock,
                                        error = errorConfirmacion,
                                        esClave = true,
                                        imeAction = ImeAction.Done,
                                        onListo = ::restablecer,
                                    )
                                    AnimatedVisibility(visible = errorGeneral != null) {
                                        Text(errorGeneral.orEmpty(), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                                    }
                                    Button(
                                        onClick = ::restablecer,
                                        enabled = !cargando,
                                        modifier = Modifier.fillMaxWidth().height(52.dp),
                                        shape = MaterialTheme.shapes.medium,
                                    ) {
                                        if (cargando) {
                                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                                        } else {
                                            Icon(Icons.Filled.LockReset, contentDescription = null)
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Text("Cambiar contraseña")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RecuperarClaveScreenPreview() {
    SiloMonitorAppTheme {
        RecuperarClaveScreen(onBuscarPregunta = { "¿Ciudad donde naciste?" }, onRestablecer = { _, _, _ -> null }, onVolver = {})
    }
}
