package com.novapay.app

/**
 * Pure validation and error translation for the remote authentication flow.
 * Kept independent from Android and Supabase so it can be unit-tested.
 */
internal object AuthValidation {

    fun signUpError(name: String, email: String, password: String): String? {
        return when {
            name.isBlank() || !email.contains("@") || password.length < 10 ->
                "Vérifie ton nom, ton adresse e-mail et ton mot de passe."
            else -> null
        }
    }

    fun signInError(email: String, password: String): String? {
        return when {
            !email.contains("@") || password.isBlank() ->
                "Adresse e-mail ou mot de passe invalide."
            else -> null
        }
    }

    fun resendConfirmationError(email: String): String? {
        return if (!email.trim().matches(Regex("""^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"""))) {
            "Saisis une adresse e-mail valide avant de demander le renvoi."
        } else {
            null
        }
    }

    fun normalizeEmail(email: String): String =
        email.trim().lowercase()

    fun profileNameForSync(
        metadataName: String,
        existingName: String?,
        preserveMissingMetadata: Boolean = true
    ): String {
        val candidate = metadataName.trim()
        if (!preserveMissingMetadata) return candidate.ifBlank { "AUREX MEMBER" }
        return candidate.takeIf { it.isNotBlank() && it != "AUREX MEMBER" }
            ?: existingName?.trim()?.takeIf { it.isNotBlank() }
            ?: "AUREX MEMBER"
    }

    fun profilePhoneForSync(
        metadataPhone: String,
        existingPhone: String?,
        preserveMissingMetadata: Boolean = true
    ): String? {
        val candidate = metadataPhone.trim()
        if (candidate.isNotBlank()) return candidate
        return if (preserveMissingMetadata) {
            existingPhone?.trim()?.takeIf { it.isNotBlank() }
        } else {
            null
        }
    }

    fun userFacingError(rawMessage: String): String {
        val detail = rawMessage.lowercase()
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
