package app.billing.core.sms

import android.content.Context
import android.provider.Telephony
import app.billing.shared.domain.SmsMessage
import app.billing.shared.domain.SmsSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads the SMS inbox. Throws SecurityException when READ_SMS has not been granted. */
internal class AndroidSmsSource(private val context: Context) : SmsSource {

    override suspend fun readSince(epochMillis: Long): List<SmsMessage> = withContext(Dispatchers.IO) {
        val cursor = context.contentResolver.query(
            Telephony.Sms.Inbox.CONTENT_URI,
            arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE),
            "${Telephony.Sms.DATE} >= ?",
            arrayOf(epochMillis.toString()),
            null,
        )
        cursor?.use {
            buildList {
                while (it.moveToNext()) {
                    add(
                        SmsMessage(
                            sender = it.getString(0).orEmpty(),
                            body = it.getString(1).orEmpty(),
                            receivedAtEpochMillis = it.getLong(2),
                        ),
                    )
                }
            }
        }.orEmpty()
    }
}
