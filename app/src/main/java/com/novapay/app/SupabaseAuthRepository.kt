package com.novapay.app

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

data class RemoteAuthResult(
    val user: AuthUser? = null,
    val message: String = "",
    val success: Boolean = false
)

@Serializable
data class DemoTransactionRecord(
    val id: String,
    @SerialName("user_id") val userId: String,
    val label: String,
    val amount: Long,
    val currency: String,
    val direction: String,
    val status: String,
    @SerialName("created_at") val createdAt: String
)

@Serializable
private data class ProfileRecord(
    val id: String,
    @SerialName("display_name") val displayName: String,
    val phone: String? = null
)

@Serializable
private data class DemoTransactionInsert(
    @SerialName("user_id") val userId: String,
    val label: String,
    val amount: Long,
    val currency: String = "XAF",
    val direction: String = "debit",
    val status: String = "simulated"
)

object SupabaseAuthRepository {

    suspend fun signUp(name: String, email: String, phone: String, password: String): RemoteAuthResult {
        if (!NovaSupabase.isConfigured) return RemoteAuthResult(message = "La connexion AUREX n'est pas encore configurée.")
        AuthValidation.signUpError(name, email, password)?.let { return RemoteAuthResult(message = it) }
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
            if (user != null) syncProfile(user)
            else RemoteAuthResult(message = "Compte créé. Consulte ta boîte e-mail pour confirmer l'adresse, puis connecte-toi.")
        } catch (error: Exception) {
            RemoteAuthResult(message = safeMessage(error))
        }
    }

    suspend fun resendSignupConfirmation(email: String): RemoteAuthResult {
        if (!NovaSupabase.isConfigured) {
            return RemoteAuthResult(message = "La connexion AUREX n'est pas encore configurée.")
        }
        AuthValidation.resendConfirmationError(email)?.let {
            return RemoteAuthResult(message = it)
        }
        return try {
            NovaSupabase.client.auth.resendEmail(
                type = OtpType.Email.SIGNUP,
                email = AuthValidation.normalizeEmail(email),
                redirectUrl = NovaSupabase.AUTH_REDIRECT_URL
            )
            RemoteAuthResult(
                message = "Demande traitée. Si ce compte attend une confirmation, vérifie ta boîte de réception et tes courriers indésirables.",
                success = true
            )
        } catch (error: Exception) {
            RemoteAuthResult(message = safeMessage(error))
        }
    }

    suspend fun signIn(email: String, password: String): RemoteAuthResult {
        if (!NovaSupabase.isConfigured) return RemoteAuthResult(message = "La connexion AUREX n'est pas encore configurée.")
        AuthValidation.signInError(email, password)?.let { return RemoteAuthResult(message = it) }
        return try {
            NovaSupabase.client.auth.signInWith(Email) {
                this.email = AuthValidation.normalizeEmail(email)
                this.password = password
            }
            val user = NovaSupabase.currentUser()
            if (user != null) syncProfile(user)
            else RemoteAuthResult(message = "La session n'a pas pu être ouverte. Réessaie.")
        } catch (error: Exception) {
            RemoteAuthResult(message = safeMessage(error))
        }
    }

    suspend fun syncProfile(user: AuthUser, preserveMissingMetadata: Boolean = true): RemoteAuthResult {
        if (!NovaSupabase.isConfigured) return RemoteAuthResult(message = "La connexion AUREX n'est pas disponible.")
        return try {
            val userId = currentUserId() ?: return RemoteAuthResult(message = "Session expirée. Reconnecte-toi.")
            val existing = NovaSupabase.client.from("profiles").select {
                filter { eq("id", userId) }
            }.decodeList<ProfileRecord>().firstOrNull()
            val name = AuthValidation.profileNameForSync(
                metadataName = user.name,
                existingName = existing?.displayName,
                preserveMissingMetadata = preserveMissingMetadata
            )
            val phone = AuthValidation.profilePhoneForSync(
                metadataPhone = user.phone,
                existingPhone = existing?.phone,
                preserveMissingMetadata = preserveMissingMetadata
            )
            NovaSupabase.client.from("profiles").upsert(
                ProfileRecord(id = userId, displayName = name, phone = phone)
            ) {
                onConflict = "id"
            }
            val saved = NovaSupabase.client.from("profiles").select {
                filter { eq("id", userId) }
            }.decodeList<ProfileRecord>().firstOrNull()
                ?: return RemoteAuthResult(message = "Le profil n'a pas pu être relu après synchronisation.")
            RemoteAuthResult(user = user.copy(name = saved.displayName, phone = saved.phone.orEmpty(), isRemote = true))
        } catch (error: Exception) {
            RemoteAuthResult(message = safeMessage(error))
        }
    }

    suspend fun updateProfile(name: String, phone: String): RemoteAuthResult {
        if (!NovaSupabase.isConfigured) return RemoteAuthResult(message = "La connexion AUREX n'est pas disponible.")
        if (name.isBlank()) return RemoteAuthResult(message = "Le nom ne peut pas être vide.")
        return try {
            NovaSupabase.client.auth.updateUser {
                data {
                    put("display_name", name.trim())
                    put("phone", phone.trim())
                }
            }
            val user = NovaSupabase.currentUser()
                ?: return RemoteAuthResult(message = "La session n'a pas pu être actualisée.")
            syncProfile(user, preserveMissingMetadata = false)
        } catch (error: Exception) {
            RemoteAuthResult(message = safeMessage(error))
        }
    }

    suspend fun insertDemoTransaction(label: String, amount: Long): String? {
        if (!NovaSupabase.isConfigured) return "La synchronisation AUREX n'est pas disponible."
        if (label.isBlank() || label.length > 80 || amount <= 0L) return "Libellé ou montant invalide."
        return try {
            val userId = currentUserId() ?: return "Session expirée. Reconnecte-toi avant de réessayer."
            NovaSupabase.client.from("demo_transactions").insert(
                DemoTransactionInsert(userId = userId, label = label.trim(), amount = amount)
            )
            null
        } catch (error: Exception) {
            safeMessage(error)
        }
    }

    suspend fun fetchDemoTransactions(): List<DemoTransactionRecord> {
        val userId = currentUserId() ?: return emptyList()
        return NovaSupabase.client.from("demo_transactions").select {
            filter { eq("user_id", userId) }
        }.decodeList<DemoTransactionRecord>()
            .filter { it.status == "simulated" && it.currency == "XAF" }
            .sortedByDescending { it.createdAt }
    }

    suspend fun signOut() {
        NovaSupabase.client.auth.signOut()
    }

    private fun currentUserId(): String? =
        NovaSupabase.client.auth.currentSessionOrNull()?.user?.id

    private fun safeMessage(error: Exception): String =
        AuthValidation.userFacingError(error.message.orEmpty())
}
