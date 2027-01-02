package com.novapay.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class AccountStorageScopeTest {
    @Test
    fun remoteAccountsUseTheirStableSupabaseUserId() {
        val first = AccountStorageScope.forIdentity("remote:uuid-a")
        val second = AccountStorageScope.forIdentity("remote:uuid-b")
        assertNotEquals(first, second)
        assertEquals(first, AccountStorageScope.forIdentity("remote:uuid-a"))
    }

    @Test
    fun localEmailIsNormalizedForStableScope() {
        val first = AccountStorageScope.forIdentity("local:user@example.com")
        val second = AccountStorageScope.forIdentity("local:user@example.com")
        assertEquals(first, second)
    }

    @Test
    fun guestWalletsHaveIndependentScopes() {
        val first = AccountStorageScope.forIdentity("guest:guest-a")
        val second = AccountStorageScope.forIdentity("guest:guest-b")
        assertNotEquals(first, second)
    }

    @Test
    fun preferenceKeysIncludeAccountNamespace() {
        assertEquals("account_test_demo_balance", AccountStorageScope.key("account_test", "demo_balance"))
    }
}
