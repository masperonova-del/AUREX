package com.novapay.app

import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.Postgrest

/**
 * Shared Supabase client.
 *
 * Only a publishable key may be included in this Android client.
 * A secret/service_role key must never be shipped in an APK.
 */
object NovaSupabase {
    const val AUTH_REDIRECT_URL = "aurex://auth/callback"

    val isConfigured: Boolean
        get() = BuildConfig.SUPABASE_URL.isNotBlank() &&
            BuildConfig.SUPABASE_PUBLISHABLE_KEY.isNotBlank()

    val client = createSupabaseClient(
        supabaseUrl = BuildConfig.SUPABASE_URL.ifBlank { "https://example.supabase.co" },
        supabaseKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY.ifBlank { "missing-publishable-key" }
    ) {
        install(Postgrest)
        install(Auth) {
            host = "auth"
            scheme = "aurex"
        }
    }

    fun currentUser(): AuthUser? {
        val user = client.auth.currentSessionOrNull()?.user ?: return null
        val metadata = user.userMetadata
        return AuthUser(
            name = metadata?.get("display_name")?.toString()?.trim('"')
                ?.takeIf { it.isNotBlank() } ?: "AUREX MEMBER",
            email = user.email ?: "",
            phone = metadata?.get("phone")?.toString()?.trim('"') ?: "",
            phoneVerified = false,
            isRemote = true,
            storageId = user.id
        )
    }
}
