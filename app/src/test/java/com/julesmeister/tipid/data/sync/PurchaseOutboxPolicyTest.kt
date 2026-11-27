package com.julesmeister.tipid.data.sync

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PurchaseOutboxPolicyTest {
    @Test fun requiresMatchingOwners() {
        assertTrue(PurchaseOutboxPolicy.maySend("alice", "alice", "alice"))
        assertFalse(PurchaseOutboxPolicy.maySend("alice", "bob", "bob"))
        assertFalse(PurchaseOutboxPolicy.maySend("alice", "alice", "bob"))
        assertFalse(PurchaseOutboxPolicy.maySend("alice", "bob", "alice"))
        assertFalse(PurchaseOutboxPolicy.maySend("alice", null, null))
    }

    @Test fun reservesOneWriteForThePurchase() {
        assertTrue(PurchaseOutboxPolicy.fitsTransaction(50, 49))
        assertFalse(PurchaseOutboxPolicy.fitsTransaction(50, 50))
        assertFalse(PurchaseOutboxPolicy.fitsTransaction(0, 0))
    }
}
