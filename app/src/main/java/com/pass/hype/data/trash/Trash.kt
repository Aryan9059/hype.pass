package com.pass.hype.data.trash

import com.pass.hype.HypePass
import com.pass.hype.data.room.model.Card
import java.io.File
import java.util.concurrent.TimeUnit

/** How long a deleted item can still be restored. */
const val TRASH_DAYS = 30

private val DayMillis = TimeUnit.DAYS.toMillis(1)

/** Whole days until an item trashed at [deletedAt] is removed, counting a part day as one. */
fun daysLeft(deletedAt: Long, now: Long = System.currentTimeMillis()): Int {
    val remaining = deletedAt + TRASH_DAYS * DayMillis - now
    return ((remaining + DayMillis - 1) / DayMillis).toInt().coerceAtLeast(0)
}

/** Removes for good whatever has been in Trash longer than [TRASH_DAYS]. Call off the main thread. */
suspend fun purgeExpiredTrash() {
    val cutoff = System.currentTimeMillis() - TRASH_DAYS * DayMillis
    HypePass.passwordDatabase.passwordDao().deleteTrashedBefore(cutoff)
    deleteCardsForever(HypePass.cardDatabase.cardDao().getTrashedBefore(cutoff))
}

/** Removes [cards] and their photos. Call off the main thread. */
suspend fun deleteCardsForever(cards: List<Card>) {
    if (cards.isEmpty()) return
    val dao = HypePass.cardDatabase.cardDao()
    cards.forEach { dao.deleteCard(it.cardId) }

    // A restored backup can leave two cards sharing a photo, so keep any that's still used.
    val inUse = dao.getCardsIncludingTrash().flatMap { it.photos() }.toSet()
    cards.flatMap { it.photos() }
        .filterNot { it in inUse }
        .map(::File)
        .filter { it.parentFile?.name == "card_photos" }
        .forEach { it.delete() }
}

private fun Card.photos(): List<String> = listOfNotNull(frontImageUri, backImageUri)
