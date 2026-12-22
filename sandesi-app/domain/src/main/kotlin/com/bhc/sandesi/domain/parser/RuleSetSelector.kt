package com.bhc.sandesi.domain.parser

/**
 * Chooses between the rules bundled in the app and a rules file downloaded later, so a new bank
 * format can be supported without shipping an app update.
 *
 * Safety rules: the downloaded file must parse, contain at least one rule, and be NEWER (higher
 * `version`) than the bundled one. Anything else falls back to the bundled rules, so a broken or
 * stale download can never make the parser worse.
 */
object RuleSetSelector {
    fun choose(bundled: ParserRuleSet, remoteJson: String?): ParserRuleSet {
        if (remoteJson.isNullOrBlank()) return bundled
        val remote = runCatching { ParserRuleLoader.fromJson(remoteJson) }.getOrNull() ?: return bundled
        return if (remote.rules.isNotEmpty() && remote.version > bundled.version) remote else bundled
    }
}
