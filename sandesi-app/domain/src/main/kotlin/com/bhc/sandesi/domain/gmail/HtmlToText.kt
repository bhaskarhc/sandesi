package com.bhc.sandesi.domain.gmail

/**
 * Turns an HTML email into readable plain text so the SMS-style parser can read it.
 * Not a full HTML parser: bank/receipt emails are simple, so removing scripts/styles/tags,
 * keeping line breaks and decoding common entities is enough.
 */
object HtmlToText {
    private val scriptOrStyle = Regex("(?is)<(script|style)[^>]*>.*?</\\1>")
    private val lineBreakTags = Regex("(?i)<\\s*(br|/p|/div|/tr|/li|/h[1-6])\\s*/?>")
    private val anyTag = Regex("<[^>]+>")
    private val numericEntity = Regex("&#(x?[0-9a-fA-F]+);")
    private val blankLines = Regex("\\n\\s*\\n+")
    private val spaces = Regex("[ \\t\\u00A0]+")

    fun convert(html: String): String {
        var text = html.replace(scriptOrStyle, " ").replace(lineBreakTags, "\n").replace(anyTag, " ")
        text = decodeEntities(text)
        return text.replace(spaces, " ")
            .lines().joinToString("\n") { it.trim() }
            .replace(blankLines, "\n")
            .trim()
    }

    private fun decodeEntities(text: String): String {
        val named = text
            .replace("&nbsp;", " ").replace("&lt;", "<").replace("&gt;", ">")
            .replace("&quot;", "\"").replace("&#39;", "'").replace("&rupee;", "₹")
            .replace("&amp;", "&") // last, so "&amp;lt;" is not double-decoded
        return numericEntity.replace(named) { match ->
            val code = match.groupValues[1]
            val value = if (code.startsWith("x", ignoreCase = true)) code.drop(1).toIntOrNull(16) else code.toIntOrNull()
            value?.let { String(Character.toChars(it)) } ?: match.value
        }
    }
}
