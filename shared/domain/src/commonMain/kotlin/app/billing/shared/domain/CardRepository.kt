package app.billing.shared.domain

import kotlinx.coroutines.flow.Flow

interface CardRepository {
    fun observeCards(): Flow<List<Card>>

    /** Adds the card when its ID is [Card.NEW_ID], otherwise replaces it together with its templates. */
    suspend fun save(card: Card)

    suspend fun delete(cardId: Long)
}
