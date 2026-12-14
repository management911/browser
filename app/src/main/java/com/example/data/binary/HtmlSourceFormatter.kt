package com.example.data.binary

object HtmlSourceFormatter {

    fun formatReadableHtml(raw: String): String {
        if (raw.isBlank()) return raw
        val normalized = raw
            .replace(Regex(">\\s*<"), ">\n<")
            .trim()

        val lines = normalized.lines()
        val sb = StringBuilder(raw.length + 128)
        var indent = 0
        val voidTags = setOf(
            "meta", "link", "img", "br", "hr", "input", "source", "area", "base", "col", "embed", "param", "track", "wbr"
        )

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            val isClosing = line.startsWith("</")
            if (isClosing) {
                indent = (indent - 1).coerceAtLeast(0)
            }

            repeat(indent) { sb.append("  ") }
            sb.append(line).append('\n')

            val isOpening = line.startsWith("<") &&
                !line.startsWith("</") &&
                !line.startsWith("<!") &&
                !line.startsWith("<?") &&
                !line.endsWith("/>")
            if (isOpening) {
                val tagName = line.drop(1).takeWhile { it.isLetterOrDigit() }.lowercase()
                val closesSameLine = line.contains("</$tagName>")
                if (tagName.isNotEmpty() && tagName !in voidTags && !closesSameLine) {
                    indent = (indent + 1).coerceAtMost(12)
                }
            }
        }
        return sb.toString().trimEnd()
    }
}
