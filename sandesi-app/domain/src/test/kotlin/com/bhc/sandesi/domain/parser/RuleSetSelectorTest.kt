package com.bhc.sandesi.domain.parser

import org.junit.Assert.assertEquals
import org.junit.Test

class RuleSetSelectorTest {
    private val bundled = ParserRuleSet(version = 1, rules = listOf(ParserRule("a", direction = com.bhc.sandesi.domain.model.TransactionDirection.DEBIT, bodyPattern = "x")))

    private fun json(version: Int, rules: String = """{"id":"n","direction":"CREDIT","bodyPattern":"y"}""") =
        """{"version":$version,"rules":[$rules]}"""

    @Test
    fun `newer valid remote rules win`() {
        assertEquals(2, RuleSetSelector.choose(bundled, json(2)).version)
    }

    @Test
    fun `older or equal remote rules are ignored`() {
        assertEquals(1, RuleSetSelector.choose(bundled, json(1)).version)
        assertEquals(1, RuleSetSelector.choose(bundled, json(0)).version)
    }

    @Test
    fun `broken empty or missing remote rules fall back to bundled`() {
        assertEquals(1, RuleSetSelector.choose(bundled, "{not json").version)
        assertEquals(1, RuleSetSelector.choose(bundled, """{"version":9,"rules":[]}""").version)
        assertEquals(1, RuleSetSelector.choose(bundled, null).version)
        assertEquals(1, RuleSetSelector.choose(bundled, "  ").version)
    }
}
