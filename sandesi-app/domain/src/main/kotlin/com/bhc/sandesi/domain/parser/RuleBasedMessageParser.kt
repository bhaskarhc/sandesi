package com.bhc.sandesi.domain.parser

import com.bhc.sandesi.domain.banking.TransactionEnricher
import com.bhc.sandesi.domain.model.ParsedTransaction
import com.bhc.sandesi.domain.model.RawIncomingMessage
import com.bhc.sandesi.domain.model.TransactionDirection

/**
 * [MessageParser] driven by a [ParserRuleSet].
 *
 * Flow: normalise text -> skip if an ignore pattern matches -> try rules in order ->
 * first rule whose sender AND body regex match builds the transaction.
 *
 * Regexes are compiled once in the constructor (compiling is slow, matching is fast).
 * A rule with a broken regex (e.g. from a bad remote update) is dropped instead of crashing the app.
 */
class RuleBasedMessageParser(ruleSet: ParserRuleSet) : MessageParser {

    private class CompiledRule(
        val direction: TransactionDirection,
        val sender: Regex,
        val body: Regex,
    )

    private val ignore: List<Regex> = ruleSet.ignorePatterns.mapNotNull { compileOrNull(it) }
    private val fallbackReference: Regex? = ruleSet.referencePattern?.let { compileOrNull(it) }

    // mapNotNull = map + drop nulls, so a rule whose regex fails to compile is skipped.
    private val rules: List<CompiledRule> = ruleSet.rules.mapNotNull { rule ->
        val sender = compileOrNull(rule.senderPattern)
        val body = compileOrNull(rule.bodyPattern)
        if (sender == null || body == null) null else CompiledRule(rule.direction, sender, body)
    }

    override fun parse(message: RawIncomingMessage): ParsedTransaction? {
        // Email subject often carries the key info ("Rs 500 debited"), so search both.
        val text = MessageNormalizer.normalize(listOfNotNull(message.subject, message.body).joinToString(" "))
        if (ignore.any { it.containsMatchIn(text) }) return null

        for (rule in rules) {
            if (!rule.sender.containsMatchIn(message.sender)) continue
            val match = rule.body.find(text) ?: continue
            val amount = match.group("amount")?.let(AmountParser::toPaise) ?: continue
            val reference = match.group("reference") ?: fallbackReference?.find(text)?.group("reference")
            val parsed = ParsedTransaction(
                sourceId = message.sourceId,
                source = message.source,
                direction = rule.direction,
                amountPaise = amount,
                reference = reference,
                counterparty = match.group("counterparty")?.trim(),
                occurredAtMillis = message.receivedAtMillis,
            )
            return TransactionEnricher.enrich(parsed, message, text)
        }
        return null
    }

    // Named groups are optional in a rule, so look one up safely: `null` if the group is absent.
    private fun MatchResult.group(name: String): String? =
        try {
            groups[name]?.value
        } catch (_: IllegalArgumentException) {
            null
        }

    private fun compileOrNull(pattern: String): Regex? =
        try {
            Regex(pattern)
        } catch (_: IllegalArgumentException) {
            null
        }
}
