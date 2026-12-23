package app.billing.core.autosend

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

/** Only starts the background work. The message itself is read from the inbox, never from here. */
internal class SmsReceivedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION) sendAfterNewSms(context)
    }
}
