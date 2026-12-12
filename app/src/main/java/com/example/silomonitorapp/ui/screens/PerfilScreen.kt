package com.example.silomonitorapp.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Save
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.silomonitorapp.domain.Rol
import com.example.silomonitorapp.domain.Usuario
import com.example.silomonitorapp.domain.ValidadorCuentas
import com.example.silomonitorapp.domain.ValidadorFormularios
import com.example.silomonitorapp.ui.components.AriztiaTopBar
import com.example.silomonitorapp.ui.components.CampoFormulario
import com.example.silomonitorapp.ui.theme.SemaforoNormal
import com.example.silomonitorapp.ui.theme.SiloMonitorAppTheme
import kotlinx.coroutines.launch

// PANTALLA de perfil: muestra los datos de la cuenta y permite cambiar el nombre y la contraseña.
// El rol y las granjas no se editan aquí (los define la empresa).
@Composable
fun PerfilScreen(
    usuario: Usuario,
    onGuardar: suspend (nombre: String, claveActual: String, nuevaClave: String?) -> String?, // error o null
    onVolver: () -> Unit,
) {
    val scope = rememberCoroutineScope()

    var nombre by rememberSaveable { mutableStateOf(usuario.nombre) }
    var claveActual by remember { mutableStateOf("") }
    var nuevaClave by remember { mutableStateOf("") }
    var confirmacion by remember { mutableStateOf("") }

    var errorNombre by remember { mutableStateOf<String?>(null) }
    var errorActual by remember { mutableStateOf<String?>(null) }
    var errorNueva by remember { mutableStateOf<String?>(null) }
    var errorConfirmacion by remember { mutableStateOf<String?>(null) }
    var errorGeneral by remember { mutableStateOf<String?>(null) }
    var guardado by remember { mutableStateOf(false) }
    var guardando by remember { mutableStateOf(false) }

    // La contraseña nueva es opcional: solo se valida si se escribió algo.
    fun guardar() {
        errorNombre = ValidadorCuentas.validarNombre(nombre)
        errorActual = ValidadorFormularios.validarPassword(claveActual)
        val cambiaClave = nuevaClave.isNotBlank()
        errorNueva = if (cambiaClave) ValidadorCuentas.validarClaveNueva(nuevaClave) else null
        errorConfirmacion = if (cambiaClave) ValidadorCuentas.validarConfirmacion(nuevaClave, confirmacion) else null
        if (listOf(errorNombre, errorActual, errorNueva, errorConfirmacion).any { it != null }) return

        scope.launch {
            guardando = true
            errorGeneral = onGuardar(nombre, claveActual, nuevaClave.takeIf { cambiaClave })
            guardando = false
            guardado = errorGeneral == null
            if (guardado) {
                claveActual = ""
                nuevaClave = ""
                confirmacion = ""
            }
        }
    }

    Scaffold(topBar = { AriztiaTopBar(titulo = "Mi perfil", onVolver = onVolver) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Datos de solo lectura de la cuenta.
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            ) {
                Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(56.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            usuario.nombre.take(1).uppercase(),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(usuario.nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("@${usuario.usuario} · ${usuario.rol.etiqueta}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(usuario.alcance, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Editar perfil", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    CampoFormulario(
                        valor = nombre,
                        onCambio = { nombre = it; errorNombre = null; guardado = false },
                        etiqueta = "Nombre",
                        icono = Icons.Filled.Badge,
                        error = errorNombre,
                    )
                    CampoFormulario(
                        valor = nuevaClave,
                        onCambio = { nuevaClave = it; errorNueva = null; guardado = false },
                        etiqueta = "Contraseña nueva (opcional)",
                        icono = Icons.Filled.Lock,
                        error = errorNueva,
                        esClave = true,
                    )
                    // ANIMACIÓN: la confirmación solo aparece si se está cambiando la contraseña.
                    AnimatedVisibility(visible = nuevaClave.isNotBlank()) {
                        CampoFormulario(
                            valor = confirmacion,
                            onCambio = { confirmacion = it; errorConfirmacion = null },
                            etiqueta = "Repetir contraseña nueva",
                            icono = Icons.Filled.Lock,
                            error = errorConfirmacion,
                            esClave = true,
                        )
                    }
                    CampoFormulario(
                        valor = claveActual,
                        onCambio = { claveActual = it; errorActual = null; errorGeneral = null },
                        etiqueta = "Contraseña actual (para confirmar)",
                        icono = Icons.Filled.Lock,
                        error = errorActual,
                        esClave = true,
                        imeAction = ImeAction.Done,
                        onListo = ::guardar,
                    )

                    AnimatedVisibility(visible = errorGeneral != null) {
                        Text(errorGeneral.orEmpty(), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                    }
                    AnimatedVisibility(visible = guardado) {
                        Text("Perfil actualizado", color = SemaforoNormal, fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = ::guardar,
                        enabled = !guardando,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        if (guardando) {
                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.Save, contentDescription = null)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("Guardar cambios")
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PerfilScreenPreview() {
    SiloMonitorAppTheme {
        PerfilScreen(
            usuario = Usuario("operario", "Operario El Paico", Rol.OPERARIO, setOf("Granja El Paico")),
            onGuardar = { _, _, _ -> null },
            onVolver = {},
        )
    }
}
