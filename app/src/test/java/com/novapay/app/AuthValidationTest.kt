package com.novapay.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AuthValidationTest {

    @Test
    fun signUpAcceptsValidDetails() {
        assertNull(AuthValidation.signUpError("NOVA", "nova@example.com", "securepass1"))
    }

    @Test
    fun signUpRejectsBlankName() {
        assertEquals(
            "Vérifie ton nom, ton adresse e-mail et ton mot de passe.",
            AuthValidation.signUpError("  ", "nova@example.com", "securepass1")
        )
    }

    @Test
    fun signUpRejectsEmailWithoutAtSign() {
        assertEquals(
            "Vérifie ton nom, ton adresse e-mail et ton mot de passe.",
            AuthValidation.signUpError("NOVA", "nova.example.com", "securepass1")
        )
    }

    @Test
    fun signUpRejectsPasswordShorterThanTenCharacters() {
        assertEquals(
            "Vérifie ton nom, ton adresse e-mail et ton mot de passe.",
            AuthValidation.signUpError("NOVA", "nova@example.com", "short123")
        )
    }

    @Test
    fun signInRejectsInvalidEmailAndBlankPassword() {
        assertEquals(
            "Adresse e-mail ou mot de passe invalide.",
            AuthValidation.signInError("invalid-email", "")
        )
    }

    @Test
    fun signInAcceptsValidCredentialsShape() {
        assertNull(AuthValidation.signInError("nova@example.com", "password"))
    }

    @Test
    fun profileSyncPreservesExistingNameWhenAuthMetadataIsMissing() {
        assertEquals(
            "Nom existant",
            AuthValidation.profileNameForSync("AUREX MEMBER", "Nom existant")
        )
    }

    @Test
    fun profileSyncUsesNewMetadataNameWhenProvided() {
        assertEquals(
            "Nouveau nom",
            AuthValidation.profileNameForSync("Nouveau nom", "Ancien nom")
        )
    }

    @Test
    fun explicitProfileUpdateCanSetFallbackName() {
        assertEquals(
            "AUREX MEMBER",
            AuthValidation.profileNameForSync(" ", "Nom existant", preserveMissingMetadata = false)
        )
    }

    @Test
    fun profileSyncPreservesExistingPhoneWhenAuthMetadataIsMissing() {
        assertEquals(
            "061234567",
            AuthValidation.profilePhoneForSync("", "061234567")
        )
    }

    @Test
    fun explicitProfileUpdateCanClearPhone() {
        assertNull(
            AuthValidation.profilePhoneForSync("", "061234567", preserveMissingMetadata = false)
        )
    }

    @Test
    fun emailNormalizationTrimsAndLowercases() {
        assertEquals("nova@example.com", AuthValidation.normalizeEmail("  NOVA@Example.COM "))
    }

    @Test
    fun resendConfirmationAcceptsValidEmail() {
        assertNull(AuthValidation.resendConfirmationError("nova@example.com"))
    }

    @Test
    fun resendConfirmationRejectsMalformedEmail() {
        assertEquals(
            "Saisis une adresse e-mail valide avant de demander le renvoi.",
            AuthValidation.resendConfirmationError("nova@")
        )
    }

    @Test
    fun mapsInvalidCredentialsToSafeFrenchMessage() {
        assertEquals(
            "Adresse e-mail ou mot de passe incorrect.",
            AuthValidation.userFacingError("Invalid login credentials")
        )
    }

    @Test
    fun mapsUnconfirmedEmailToSafeFrenchMessage() {
        assertEquals(
            "Confirme ton adresse e-mail avant de te connecter.",
            AuthValidation.userFacingError("Email not confirmed")
        )
    }

    @Test
    fun mapsNetworkFailureToSafeFrenchMessage() {
        assertEquals(
            "Connexion impossible. Vérifie Internet puis réessaie.",
            AuthValidation.userFacingError("Connection timeout")
        )
    }

    @Test
    fun hidesUnknownBackendErrorDetails() {
        assertEquals(
            "Une erreur est survenue. Vérifie les informations et réessaie.",
            AuthValidation.userFacingError("internal database detail")
        )
    }
}
