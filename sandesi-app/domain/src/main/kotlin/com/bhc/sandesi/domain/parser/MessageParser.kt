package com.bhc.sandesi.domain.parser

import com.bhc.sandesi.domain.model.ParsedTransaction
import com.bhc.sandesi.domain.model.RawIncomingMessage

/**
 * Turns a raw message into a money transaction, or `null` if it is not a transaction.
 * An interface so the rule-based parser can later be swapped or combined with an AI parser
 * (Phase 2) without touching the callers.
 */
interface MessageParser {
    fun parse(message: RawIncomingMessage): ParsedTransaction?
}
