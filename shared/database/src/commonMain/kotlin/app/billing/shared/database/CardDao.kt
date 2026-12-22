package app.billing.shared.database

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CardDao {
    @Transaction
    @Query("SELECT * FROM cards ORDER BY id")
    fun observeAll(): Flow<List<CardWithTemplates>>

    /** Adds the card when its ID is 0. The templates' own card IDs are ignored. */
    @Transaction
    suspend fun save(card: CardEntity, templates: List<TemplateEntity>) {
        val cardId = if (card.id == 0L) insert(card) else card.id.also { update(card) }
        deleteTemplates(cardId)
        insertTemplates(templates.map { it.copy(cardId = cardId) })
    }

    @Insert
    suspend fun insert(card: CardEntity): Long

    @Update
    suspend fun update(card: CardEntity)

    @Insert
    suspend fun insertTemplates(templates: List<TemplateEntity>)

    @Query("DELETE FROM templates WHERE cardId = :cardId")
    suspend fun deleteTemplates(cardId: Long)

    @Query("DELETE FROM cards WHERE id = :cardId")
    suspend fun delete(cardId: Long)
}
