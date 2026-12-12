package com.example.silomonitorapp.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.silomonitorapp.ui.screens.LoginScreen
import com.example.silomonitorapp.ui.screens.RecuperarClaveScreen
import com.example.silomonitorapp.ui.screens.RegistroScreen
import com.example.silomonitorapp.ui.viewmodel.SesionViewModel

// Rutas de las pantallas de acceso (antes de iniciar sesión).
private object RutasAcceso {
    const val LOGIN = "login"
    const val REGISTRO = "registro"
    const val RECUPERAR = "recuperar"
}

private const val DURACION_MS = 350

// NAVEGACIÓN de acceso: login, registro y recuperación de contraseña, con la misma
// animación de deslizamiento que el resto de la app. Cuando el ViewModel publica un usuario,
// MainActivity reemplaza todo esto por AppNavHost.
@Composable
fun AccesoNavHost(sesionViewModel: SesionViewModel) {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = RutasAcceso.LOGIN,
        enterTransition = { slideIntoContainer(SlideDirection.Start, tween(DURACION_MS)) },
        exitTransition = { slideOutOfContainer(SlideDirection.Start, tween(DURACION_MS)) },
        popEnterTransition = { slideIntoContainer(SlideDirection.End, tween(DURACION_MS)) },
        popExitTransition = { slideOutOfContainer(SlideDirection.End, tween(DURACION_MS)) },
    ) {
        composable(RutasAcceso.LOGIN) {
            LoginScreen(
                onIngresar = { usuario, clave -> sesionViewModel.iniciarSesion(usuario, clave) },
                onIrARegistro = { navController.navigate(RutasAcceso.REGISTRO) },
                onIrARecuperar = { navController.navigate(RutasAcceso.RECUPERAR) },
            )
        }
        composable(RutasAcceso.REGISTRO) {
            RegistroScreen(
                onRegistrar = { datos -> sesionViewModel.registrar(datos) },
                onVolver = { navController.popBackStack() },
            )
        }
        composable(RutasAcceso.RECUPERAR) {
            RecuperarClaveScreen(
                onBuscarPregunta = { usuario -> sesionViewModel.preguntaDe(usuario) },
                onRestablecer = { usuario, respuesta, clave -> sesionViewModel.restablecerClave(usuario, respuesta, clave) },
                onVolver = { navController.popBackStack() },
            )
        }
    }
}
