package com.bhc.sandesi.domain.parser

import kotlinx.serialization.json.Json

/**
 * Converts rules JSON text into a [ParserRuleSet].
 * The text can come from the bundled default file or, later, from Remote Config.
 */
object ParserRuleLoader {
    // ignoreUnknownKeys: a newer rules file with extra fields still loads on an older app.
    private val json = Json { ignoreUnknownKeys = true }

    fun fromJson(text: String): ParserRuleSet = json.decodeFromString(ParserRuleSet.serializer(), text)

    /** Loads the rules shipped inside the app (`resources/parser/default_rules.json`). */
    fun loadDefault(): ParserRuleSet {
        val stream = ParserRuleLoader::class.java.classLoader
            ?.getResourceAsStream(DEFAULT_RESOURCE)
            ?: error("Missing bundled resource $DEFAULT_RESOURCE")
        return stream.use { fromJson(it.readBytes().decodeToString()) }
    }

    private const val DEFAULT_RESOURCE = "parser/default_rules.json"
}
