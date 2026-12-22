package app.billing.shared.domain

class ImportBillsFromSms(
    private val smsSource: SmsSource,
    private val parser: BillParser,
    private val repository: BillRepository,
) {
    /** Returns how many new bills were found. */
    suspend operator fun invoke(sinceEpochMillis: Long): Int {
        val bills = smsSource.readSince(sinceEpochMillis).mapNotNull(parser::parse)
        return repository.addNew(bills)
    }
}
