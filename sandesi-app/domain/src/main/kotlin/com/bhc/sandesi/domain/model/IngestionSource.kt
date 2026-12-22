package com.bhc.sandesi.domain.model

/** Where an incoming message came from. Lets later stages treat SMS, MMS and email uniformly. */
enum class IngestionSource { SMS, MMS, GMAIL }
