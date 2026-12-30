package com.gardeningapp.data.online

import com.gardeningapp.data.GardenDatabase
import com.gardeningapp.data.transaction

/** Unlinks the phone from an account that no longer exists. Her gardens stay. */
internal suspend fun forgetAccount(db: GardenDatabase, account: AccountStore) {
    // Forgotten first: stopping in between would leave only rows that the next sign-in can clear.
    db.transaction {
        db.onlineDao().forgetRecords()
        db.onlineDao().forgetCollections()
    }
    account.forget()
}

/** [forgetAccount] for one she deleted from this phone, whose sign-in record is then still to be removed. */
internal suspend fun forgetDeletedAccount(db: GardenDatabase, account: AccountStore) {
    account.setUserDeletionPending(true)
    forgetAccount(db, account)
    account.setDeletionRequested(false)
}
