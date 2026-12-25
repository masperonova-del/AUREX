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
        if (name.isBlank() || !email.contains("@") || password.length < 10) {
            return RemoteAuthResult(message = "Vérifie ton nom, ton adresse e-mail et ton mot de passe.")
        }

        return try {
            NovaSupabase.client.auth.signUpWith(Email) {
                this.email = email.trim().lowercase()
                this.password = password
                data = buildJsonObject {
                    put("display_name", name.trim())
                    if (phone.isNotBlank()) put("phone", phone.trim())
                }
                redirectUrl = NovaSupabase.AUTH_REDIRECT_URL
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
        if (!email.contains("@") || password.isBlank()) {
            return RemoteAuthResult(message = "Adresse e-mail ou mot de passe invalide.")
        }

        return try {
            NovaSupabase.client.auth.signInWith(Email) {
                this.email = email.trim().lowercase()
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
            NovaSupabase.client.auth.modifyUser {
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

    private fun safeMessage(error: Exception): String {
        val detail = error.message.orEmpty().lowercase()
        return when {
            detail.contains("invalid login credentials") ->
                "Adresse e-mail ou mot de passe incorrect."
            detail.contains("email not confirmed") ->
                "Confirme ton adresse e-mail avant de te connecter."
            detail.contains("already registered") || detail.contains("user already exists") ->
                "Un compte existe déjà avec cette adresse e-mail."
            detail.contains("network") || detail.contains("connect") ||
                detail.contains("timeout") || detail.contains("host") ->
                "Connexion impossible. Vérifie Internet puis réessaie."
            else -> "Une erreur est survenue. Vérifie les informations et réessaie."
        }
    }
}
