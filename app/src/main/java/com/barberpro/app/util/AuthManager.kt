package com.barberpro.app.util

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.authDataStore by preferencesDataStore(name = "auth_prefs")

/**
 * Autenticación local de la app.
 *
 * Reglas de negocio:
 * - Restablece las credenciales de fábrica sin exponerlas en la UI ni en mensajes.
 * - Las credenciales se guardan como hash SHA-256 con sal; nunca en texto claro.
 * - Cambiar/restablecer credenciales exige la contraseña maestra del desarrollador.
 * - Si se desinstala la app, el almacenamiento se borra y vuelven las credenciales de fábrica.
 */
object AuthManager {
    private const val DEFAULT_USER = "nato"
    private const val DEFAULT_PASS = "1208"
    private const val MASTER_PASS = "1208"
    private const val SALT = "BarberPro#SecureSalt#2026"

    private val KEY_USER = stringPreferencesKey("username")
    private val KEY_HASH = stringPreferencesKey("pass_hash")
    private val KEY_SESSION = booleanPreferencesKey("session_active")
    private val KEY_REMEMBER = booleanPreferencesKey("remember_credentials")
    private val KEY_SAVED_USER = stringPreferencesKey("saved_user")
    private val KEY_SAVED_PASS = stringPreferencesKey("saved_pass_encrypted")

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest((SALT + input).toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private val DEFAULT_HASH = sha256(DEFAULT_PASS)
    private val MASTER_HASH = sha256(MASTER_PASS)

    /** Flujo de sesión activa. */
    fun sessionFlow(context: Context): Flow<Boolean> =
        context.authDataStore.data.map { it[KEY_SESSION] ?: false }

    /** Flujo del usuario configurado (no expone la clave). */
    fun usernameFlow(context: Context): Flow<String> =
        context.authDataStore.data.map { it[KEY_USER] ?: DEFAULT_USER }

    /** Verifica credenciales contra las guardadas (o las de fábrica). */
    suspend fun verify(context: Context, username: String, password: String): Boolean {
        val data = context.authDataStore.data.first()
        val expectedUser = data[KEY_USER] ?: DEFAULT_USER
        val expectedHash = data[KEY_HASH] ?: DEFAULT_HASH
        return username.trim() == expectedUser && sha256(password) == expectedHash
    }

    suspend fun login(context: Context, username: String, password: String): Boolean {
        if (!verify(context, username, password)) return false
        context.authDataStore.edit { it[KEY_SESSION] = true }
        return true
    }

    suspend fun logout(context: Context) {
        context.authDataStore.edit { it[KEY_SESSION] = false }
    }

    // ---------- Recordar usuario y contraseña ----------

    /**
     * Credenciales guardadas para precargar el formulario de acceso.
     * Devuelve null si el usuario no las recordó o si ya no son válidas.
     */
    suspend fun rememberedCredentials(context: Context): Pair<String, String>? {
        val data = context.authDataStore.data.first()
        if (data[KEY_REMEMBER] != true) return null
        val user = data[KEY_SAVED_USER] ?: return null
        val pass = CredentialCipher.decrypt(data[KEY_SAVED_PASS]) ?: run {
            clearRememberedCredentials(context)
            return null
        }
        // Si las credenciales cambiaron, no precargar datos obsoletos.
        if (!verify(context, user, pass)) {
            clearRememberedCredentials(context)
            return null
        }
        return user to pass
    }

    /** Guarda usuario y contraseña cifrada tras un inicio de sesión correcto. */
    suspend fun rememberCredentials(context: Context, username: String, password: String): Boolean {
        val encrypted = CredentialCipher.encrypt(password) ?: return false
        context.authDataStore.edit {
            it[KEY_REMEMBER] = true
            it[KEY_SAVED_USER] = username.trim()
            it[KEY_SAVED_PASS] = encrypted
        }
        return true
    }

    /** Deja de recordar las credenciales (casilla desmarcada). */
    suspend fun clearRememberedCredentials(context: Context) {
        context.authDataStore.edit {
            it.remove(KEY_REMEMBER)
            it.remove(KEY_SAVED_USER)
            it.remove(KEY_SAVED_PASS)
        }
    }

    /** La contraseña maestra es solo para el desarrollador. */
    fun verifyMaster(password: String): Boolean = sha256(password) == MASTER_HASH

    /** Cambia usuario y contraseña. Requiere la clave maestra. */
    suspend fun changeCredentials(
        context: Context,
        masterPassword: String,
        newUsername: String,
        newPassword: String
    ): Boolean {
        if (!verifyMaster(masterPassword)) return false
        val user = newUsername.trim()
        if (user.length < 3 || newPassword.length < 4) return false
        context.authDataStore.edit {
            it[KEY_USER] = user
            it[KEY_HASH] = sha256(newPassword)
            it[KEY_SESSION] = true
            it.remove(KEY_REMEMBER)
            it.remove(KEY_SAVED_USER)
            it.remove(KEY_SAVED_PASS)
        }
        return true
    }

    /** Restaura las credenciales de fábrica. Requiere la clave maestra. */
    suspend fun resetToDefault(context: Context, masterPassword: String): Boolean {
        if (!verifyMaster(masterPassword)) return false
        context.authDataStore.edit {
            it.remove(KEY_USER)
            it.remove(KEY_HASH)
            it[KEY_SESSION] = true
            it.remove(KEY_REMEMBER)
            it.remove(KEY_SAVED_USER)
            it.remove(KEY_SAVED_PASS)
        }
        return true
    }
}
