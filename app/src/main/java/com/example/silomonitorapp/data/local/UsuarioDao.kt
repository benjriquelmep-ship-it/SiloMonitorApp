package com.example.silomonitorapp.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

// DAO de la tabla 'usuarios'. Igual que los otros DAO del proyecto son funciones normales:
// el repositorio las llama dentro de withContext(Dispatchers.IO) para no bloquear la pantalla.
@Dao
interface UsuarioDao {

    @Query("SELECT * FROM usuarios WHERE usuario = :usuario LIMIT 1")
    fun buscar(usuario: String): UsuarioEntity?

    @Query("SELECT COUNT(*) FROM usuarios")
    fun contar(): Int

    // ABORT: si el usuario ya existe lanza un error en vez de sobrescribirlo.
    @Insert(onConflict = OnConflictStrategy.ABORT)
    fun insertar(usuario: UsuarioEntity)

    // Cuentas de prueba: si ya existen se dejan como están.
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertarTodos(usuarios: List<UsuarioEntity>)

    // Cambio de contraseña o de datos del perfil.
    @Update
    fun actualizar(usuario: UsuarioEntity): Int
}
