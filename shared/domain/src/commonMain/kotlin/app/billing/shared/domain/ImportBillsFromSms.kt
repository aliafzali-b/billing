package app.billing.shared.domain

import kotlinx.coroutines.flow.first

class ImportBillsFromSms(
    private val smsSource: SmsSource,
    private val cardRepository: CardRepository,
    private val billRepository: BillRepository,
) {
    /** Returns how many new bills were found. */
    suspend operator fun invoke(sinceEpochMillis: Long): Int {
        val parser = TemplateBillParser(cardRepository.observeCards().first())
        val bills = smsSource.readSince(sinceEpochMillis).mapNotNull(parser::parse)
        return billRepository.save(bills)
    }
}
