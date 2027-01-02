/** Stable, non-reversible preference namespace for each signed-in or guest identity. */
internal object AccountStorageScope {
    fun forIdentity(identity: String): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(identity.toByteArray(Charsets.UTF_8))
            .take(16)
            .joinToString("") { "%02x".format(it) }
        return "account_" + digest
    }

    fun key(scope: String, key: String): String = scope + "_" + key

    fun clearDemoPrefs(prefs: android.content.SharedPreferences, scope: String) {
        prefs.edit()
            .remove(key(scope, "demo_card_frozen"))
            .remove(key(scope, "demo_spending_limit"))
            .remove(key(scope, "demo_balance"))
            .remove(key(scope, "demo_history"))
            .apply()
    }
}
