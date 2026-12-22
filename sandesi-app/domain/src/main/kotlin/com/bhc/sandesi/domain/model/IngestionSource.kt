package com.bhc.sandesi.domain.model

/** Where an incoming message came from. Lets later stages treat SMS and email uniformly. */
enum class IngestionSource { SMS, GMAIL }
