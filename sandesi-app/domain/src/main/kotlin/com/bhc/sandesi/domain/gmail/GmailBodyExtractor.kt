package com.bhc.sandesi.domain.gmail

import java.util.Base64

/** One node of Gmail's MIME tree: a part with a type, optional base64url body, and optional children. */
data class MimePart(
    val mimeType: String,
    val dataBase64Url: String? = null,
    val parts: List<MimePart> = emptyList(),
)

/**
 * Finds the readable text inside a Gmail message.
 * Emails are trees of parts (multipart/alternative holds a text/plain and a text/html version, and
 * so on). Preference: any text/plain part; otherwise convert the text/html part to text.
 */
object GmailBodyExtractor {
    fun extract(root: MimePart): String {
        findText(root, "text/plain")?.let { return it }
        findText(root, "text/html")?.let { return HtmlToText.convert(it) }
        return ""
    }

    // Depth-first search for the first non-empty part of the wanted type.
    private fun findText(part: MimePart, mimeType: String): String? {
        if (part.mimeType.equals(mimeType, ignoreCase = true) && !part.dataBase64Url.isNullOrEmpty()) {
            return decode(part.dataBase64Url)
        }
        return part.parts.firstNotNullOfOrNull { findText(it, mimeType) }
    }

    // Gmail uses the URL-safe base64 alphabet and may omit padding; Java's URL decoder accepts that.
    private fun decode(data: String): String = String(Base64.getUrlDecoder().decode(data), Charsets.UTF_8)
}
