package com.example.silomonitorapp.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.silomonitorapp.domain.Rol
import com.example.silomonitorapp.domain.Usuario

// ENTIDAD Room: tabla 'usuarios' con las cuentas que pueden iniciar sesión.
// La contraseña y la respuesta de seguridad se guardan como hash SHA-256, nunca en texto plano.
@Entity(tableName = "usuarios")
data class UsuarioEntity(
    @PrimaryKey val usuario: String,   // nombre de usuario en minúsculas (único)
    val nombre: String,                // nombre que se muestra en pantalla
    val rol: String,                   // OPERARIO, SUPERVISOR, JEFATURA o ADMIN
    val granjas: String? = null,       // granjas separadas por ";" (null = ve todas)
    val hashClave: String,
    val preguntaSeguridad: String,
    val hashRespuesta: String,
)

// Convierte la fila de Room al modelo de dominio que usa el resto de la app.
fun UsuarioEntity.aDominio() = Usuario(
    usuario = usuario,
    nombre = nombre,
    rol = Rol.valueOf(rol),
    granjasPermitidas = granjas?.split(";")?.filter { it.isNotBlank() }?.toSet(),
)
