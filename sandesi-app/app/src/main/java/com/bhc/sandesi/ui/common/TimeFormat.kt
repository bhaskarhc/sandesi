package com.bhc.sandesi.ui.common

import android.text.format.DateUtils

/** Short human time like "5 min. ago" / "Yesterday" for list rows. */
fun formatRelativeTime(timestampMillis: Long): String =
    DateUtils.getRelativeTimeSpanString(
        timestampMillis,
        System.currentTimeMillis(),
        DateUtils.MINUTE_IN_MILLIS,
        DateUtils.FORMAT_ABBREV_RELATIVE,
    ).toString()
