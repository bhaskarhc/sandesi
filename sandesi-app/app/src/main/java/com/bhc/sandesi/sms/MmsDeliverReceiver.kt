package com.bhc.sandesi.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Required by Android for any default SMS app: it receives incoming MMS notifications (WAP push).
 * Declared now so the app is eligible for the SMS role; the download and parsing of MMS is
 * implemented in the MMS task (see docs/TRACKER.md).
 */
class MmsDeliverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Intentionally empty until MMS support is built.
    }
}
