/** Stable, non-reversible preference namespace for each signed-in or guest identity. */
internal object AccountStorageScope {
    fun forUser(user: AuthUser?): String {
        val identity = when {
            user == null -> "anonymous"
            user.isRemote -> "remote:" + (user.storageId?.takeIf { it.isNotBlank() } ?: user.email.trim().lowercase())
            user.isGuest -> "guest:" + (user.walletId?.takeIf { it.isNotBlank() } ?: "unknown")
            else -> "local:" + user.email.trim().lowercase()
        }
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(identity.toByteArray(Charsets.UTF_8))
            .take(16)
            .joinToString("") { "%02x".format(it) }
        return "account_" + digest
    }

    fun key(scope: String, key: String): String = scope + "_" + key
}

internal fun clearAccountDemoPrefs(prefs: android.content.SharedPreferences, scope: String) {
    prefs.edit()
        .remove(AccountStorageScope.key(scope, "demo_card_frozen"))
        .remove(AccountStorageScope.key(scope, "demo_spending_limit"))
        .remove(AccountStorageScope.key(scope, "demo_balance"))
        .remove(AccountStorageScope.key(scope, "demo_history"))
        .apply()
}