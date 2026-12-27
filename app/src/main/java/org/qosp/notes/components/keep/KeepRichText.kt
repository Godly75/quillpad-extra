package org.qosp.notes.components.keep

/** Converts common exported inline styles while keeping the plain text authoritative. */
internal object KeepRichText {
    private val tokens = Regex("<[^>]*>|[^<]+")
    private val entities = Regex("&(#x[0-9a-fA-F]+|#[0-9]+|amp|lt|gt|quot|apos|nbsp);")
    private fun decode(value: String) = entities.replace(value) { match ->
        when (val key = match.groupValues[1]) {
            "amp" -> "&"; "lt" -> "<"; "gt" -> ">"; "quot" -> "\""; "apos" -> "'"; "nbsp" -> " "
            else -> {
                val n = if (key.startsWith("#x")) key.drop(2).toIntOrNull(16) else key.drop(1).toIntOrNull()
                if (n != null && Character.isValidCodePoint(n)) String(Character.toChars(n)) else match.value
            }
        }
    }

    fun toMarkdown(plain: String, html: String): String {
        if (html.isBlank() || plain.isEmpty()) return plain
        val rendered = StringBuilder()
        val visible = StringBuilder()
        val stack = mutableListOf<Pair<String, String>>()
        var styled = false
        fun close(tag: String) {
            val index = stack.indexOfLast { it.first == tag }
            if (index < 0) return
            while (stack.size > index) {
                val marker = stack.removeAt(stack.lastIndex).second
                rendered.append(marker)
            }
        }
        for (match in tokens.findAll(html)) {
            val token = match.value
            if (!token.startsWith("<")) {
                val text = decode(token)
                rendered.append(text)
                visible.append(text)
                continue
            }
            val tag = Regex("^</?\\s*([A-Za-z0-9]+)").find(token)?.groupValues?.get(1)?.lowercase() ?: continue
            if (token.startsWith("</")) {
                close(tag)
                if (tag in setOf("p", "div", "li")) { rendered.append('\n'); visible.append('\n') }
                continue
            }
            if (tag == "br") { rendered.append('\n'); visible.append('\n'); continue }
            val lower = token.lowercase()
            val bold = tag in setOf("b", "strong") || Regex("font-weight\\s*:\\s*(bold|[6-9]00)").containsMatchIn(lower)
            val italic = tag in setOf("i", "em") || Regex("font-style\\s*:\\s*italic").containsMatchIn(lower)
            val strike = tag in setOf("s", "strike", "del") || Regex("text-decoration[^;>]*line-through").containsMatchIn(lower)
            val marker = (if (bold) "**" else "") + (if (italic) "_" else "") + (if (strike) "~~" else "")
            if (!token.endsWith("/>")) {
                val actual = if (stack.any { it.second == marker }) "" else marker
                stack.add(tag to actual)
                if (actual.isNotEmpty()) { rendered.append(actual); styled = true }
            }
        }
        while (stack.isNotEmpty()) rendered.append(stack.removeAt(stack.lastIndex).second)
        fun normalized(s: String) = s.replace(Regex("\\s+"), " ").trim()
        return if (styled && normalized(visible.toString()) == normalized(plain)) rendered.toString().trimEnd('\n') else plain
    }
}
