package com.novapay.app

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

data class RemoteAuthResult(
    val user: AuthUser? = null,
    val message: String = ""
)

object SupabaseAuthRepository {

    suspend fun signUp(
        name: String,
        email: String,
        phone: String,
        password: String
    ): RemoteAuthResult {
        if (!NovaSupabase.isConfigured) {
            return RemoteAuthResult(message = "La connexion AUREX n'est pas encore configurée.")
        }
        AuthValidation.signUpError(name, email, password)?.let {
            return RemoteAuthResult(message = it)
        }

        return try {
            NovaSupabase.client.auth.signUpWith(Email, redirectUrl = NovaSupabase.AUTH_REDIRECT_URL) {
                this.email = AuthValidation.normalizeEmail(email)
                this.password = password
                data = buildJsonObject {
                    put("display_name", name.trim())
                    if (phone.isNotBlank()) put("phone", phone.trim())
                }
            }

            val user = NovaSupabase.currentUser()
            if (user != null) {
                RemoteAuthResult(user = user)
            } else {
                RemoteAuthResult(
                    message = "Compte créé. Consulte ta boîte e-mail pour confirmer l'adresse, puis connecte-toi."
                )
            }
        } catch (error: Exception) {
            RemoteAuthResult(message = safeMessage(error))
        }
    }

    suspend fun signIn(email: String, password: String): RemoteAuthResult {
        if (!NovaSupabase.isConfigured) {
            return RemoteAuthResult(message = "La connexion AUREX n'est pas encore configurée.")
        }
        AuthValidation.signInError(email, password)?.let {
            return RemoteAuthResult(message = it)
        }

        return try {
            NovaSupabase.client.auth.signInWith(Email) {
                this.email = AuthValidation.normalizeEmail(email)
                this.password = password
            }
            val user = NovaSupabase.currentUser()
            if (user != null) RemoteAuthResult(user = user)
            else RemoteAuthResult(message = "La session n'a pas pu être ouverte. Réessaie.")
        } catch (error: Exception) {
            RemoteAuthResult(message = safeMessage(error))
        }
    }

    suspend fun updateProfile(name: String, phone: String): RemoteAuthResult {
        if (!NovaSupabase.isConfigured) {
            return RemoteAuthResult(message = "La connexion AUREX n'est pas disponible.")
        }
        return try {
            NovaSupabase.client.auth.updateUser {
                data {
                    put("display_name", name.trim())
                    put("phone", phone.trim())
                }
            }
            val user = NovaSupabase.currentUser()
            if (user != null) RemoteAuthResult(user = user)
            else RemoteAuthResult(message = "Le profil n'a pas pu être actualisé.")
        } catch (error: Exception) {
            RemoteAuthResult(message = safeMessage(error))
        }
    }

    suspend fun signOut() {
        NovaSupabase.client.auth.signOut()
    }

    private fun safeMessage(error: Exception): String =
        AuthValidation.userFacingError(error.message.orEmpty())
}
