package app.billing.shared.data

import app.billing.shared.database.BillingDatabase
import app.billing.shared.database.CardEntity
import app.billing.shared.database.CardWithTemplates
import app.billing.shared.database.TemplateEntity
import app.billing.shared.domain.Card
import app.billing.shared.domain.CardRepository
import app.billing.shared.domain.Currency
import app.billing.shared.domain.SmsTemplate
import app.billing.shared.domain.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomCardRepository(database: BillingDatabase) : CardRepository {
    private val dao = database.cardDao()

    override fun observeCards(): Flow<List<Card>> =
        dao.observeAll().map { cards -> cards.map(CardWithTemplates::toDomain) }

    override suspend fun save(card: Card) = dao.save(
        card = CardEntity(
            id = card.id,
            name = card.name.trim(),
            accountNumber = card.accountNumber.trim(),
            currencyCode = card.currency.name,
            sender = card.sender.trim(),
            balanceAfter = card.balanceAfter.trim(),
        ),
        templates = card.templates.mapIndexed { position, template ->
            TemplateEntity(
                cardId = card.id,
                position = position,
                containsText = template.containsText,
                amountAfter = template.amountAfter,
                type = template.type.name,
                category = template.category.trim(),
            )
        },
    )

    override suspend fun delete(cardId: Long) = dao.delete(cardId)
}

private fun CardWithTemplates.toDomain() = Card(
    id = card.id,
    name = card.name,
    sender = card.sender,
    accountNumber = card.accountNumber,
    currency = Currency.valueOf(card.currencyCode),
    balanceAfter = card.balanceAfter,
    templates = templates.sortedBy { it.position }.map {
        SmsTemplate(it.containsText, it.amountAfter, TransactionType.valueOf(it.type), it.category)
    },
)
