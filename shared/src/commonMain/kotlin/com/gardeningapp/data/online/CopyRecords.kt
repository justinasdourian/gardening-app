package com.gardeningapp.data.online

import com.gardeningapp.data.dao.RecordDao
import com.gardeningapp.data.entity.KeptLinkEntity
import com.gardeningapp.data.newHarvestUid
import com.gardeningapp.data.newUid

/**
 * Gives every row whose permanent ID isn't in [except] a new one, so that a copy never shares an ID with what it was
 * copied from. Rows link to each other by number, so only the kept links need to follow. Call in a transaction.
 */
internal suspend fun copyRecords(dao: RecordDao, except: Set<String>) {
    val copied = mutableMapOf<String, String>()
    fun copy(uid: String, newId: () -> String = ::newUid): String =
        if (uid in except) uid else newId().also { copied[uid] = it }
    dao.gardens().forEach { dao.update(it.copy(uid = copy(it.uid))) }
    dao.beds().forEach { dao.update(it.copy(uid = copy(it.uid))) }
    dao.crops().forEach { dao.update(it.copy(uid = copy(it.uid))) }
    dao.packets().forEach { dao.update(it.copy(uid = copy(it.uid))) }
    dao.savedReminders().forEach { dao.update(it.copy(uid = copy(it.uid))) }
    dao.plantings().forEach { dao.update(it.copy(uid = copy(it.uid))) }
    dao.reminders().forEach { dao.update(it.copy(uid = copy(it.uid))) }
    // Harvest IDs put them in the order she logged them, so the new ones are made in that order.
    dao.harvests().sortedBy { it.uid }.forEach { dao.update(it.copy(uid = copy(it.uid, ::newHarvestUid))) }
    val links = dao.keptLinks()
    dao.deleteKeptLinks()
    links.forEach {
        dao.insert(KeptLinkEntity(copied[it.recordId] ?: it.recordId, copied[it.targetId] ?: it.targetId))
    }
}
