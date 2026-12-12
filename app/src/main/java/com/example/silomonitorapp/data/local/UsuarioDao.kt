package com.example.silomonitorapp.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

// DAO de la tabla 'usuarios'. Las funciones 'suspend' corren fuera del hilo principal.
@Dao
interface UsuarioDao {

    @Query("SELECT * FROM usuarios WHERE usuario = :usuario LIMIT 1")
    suspend fun buscar(usuario: String): UsuarioEntity?

    @Query("SELECT COUNT(*) FROM usuarios")
    suspend fun contar(): Int

    // ABORT: si el usuario ya existe lanza un error en vez de sobrescribirlo.
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertar(usuario: UsuarioEntity)

    // Cuentas de prueba: si ya existen se dejan como están.
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarTodos(usuarios: List<UsuarioEntity>)

    // Cambio de contraseña o de datos del perfil.
    @Update
    suspend fun actualizar(usuario: UsuarioEntity): Int
}
