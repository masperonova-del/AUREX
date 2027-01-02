package com.novapay.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class AccountStorageScopeTest {
    @Test
    fun remoteAccountsUseTheirStableSupabaseUserId() {
        val first = AuthUser("A", "same@example.com", "", false, isRemote = true, storageId = "uuid-a")
        val second = AuthUser("B", "same@example.com", "", false, isRemote = true, storageId = "uuid-b")
        assertNotEquals(AccountStorageScope.forUser(first), AccountStorageScope.forUser(second))
        assertEquals(AccountStorageScope.forUser(first), AccountStorageScope.forUser(first.copy(name = "Updated")))
    }

    @Test
    fun localEmailIsNormalizedForStableScope() {
        val first = AuthUser("A", " User@Example.com ", "", false)
        val second = AuthUser("A", "user@example.com", "", false)
        assertEquals(AccountStorageScope.forUser(first), AccountStorageScope.forUser(second))
    }

    @Test
    fun guestWalletsHaveIndependentScopes() {
        val first = AuthUser("Guest", "", "", false, isGuest = true, walletId = "guest-a")
        val second = AuthUser("Guest", "", "", false, isGuest = true, walletId = "guest-b")
        assertNotEquals(AccountStorageScope.forUser(first), AccountStorageScope.forUser(second))
    }

    @Test
    fun preferenceKeysIncludeAccountNamespace() {
        assertEquals("account_test_demo_balance", AccountStorageScope.key("account_test", "demo_balance"))
    }
}