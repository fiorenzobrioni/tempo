package com.callbackdev.tempo.core.domain.text

/** What a label says of the value after it. */
internal enum class LabelRole {
    DATE,
    TIME,
    PLACE,

    /** A phone number, a code, an amount: nothing on the label's line is a date or a time. */
    NOT_A_DATE,
}

/**
 * The labels a message written from a template puts before a value: an emoji, or a word with a
 * colon (PLANNING.md §4.8, rule 13). The table is small and general, no sender's template in it.
 * A label never makes a value: what follows it must still read as a date or a time by itself.
 */
internal object TextLabels {
    private val emoji: Map<Int, LabelRole> = buildMap {
        // 📅 🗓 📆
        intArrayOf(0x1F4C5, 0x1F5D3, 0x1F4C6).forEach { put(it, LabelRole.DATE) }
        // ⏰ ⌚ ⏱ ⏲, and the clock faces 🕐 to 🕧: a label, never the hour they draw
        intArrayOf(0x23F0, 0x231A, 0x23F1, 0x23F2).forEach { put(it, LabelRole.TIME) }
        (0x1F550..0x1F567).forEach { put(it, LabelRole.TIME) }
        // 📍 📌 🏥 🏢 🏠
        intArrayOf(0x1F4CD, 0x1F4CC, 0x1F3E5, 0x1F3E2, 0x1F3E0).forEach { put(it, LabelRole.PLACE) }
        // 📞 ☎ 📱 📲 🆔 💶 💳
        intArrayOf(0x1F4DE, 0x260E, 0x1F4F1, 0x1F4F2, 0x1F194, 0x1F4B6, 0x1F4B3).forEach {
            put(it, LabelRole.NOT_A_DATE)
        }
    }

    /** One to three words, folded, that a colon after them makes a label. */
    private val words: Map<String, LabelRole> = buildMap {
        listOf("data", "giorno", "quando", "data e ora", "date", "when", "date and time")
            .forEach { put(it, LabelRole.DATE) }
        listOf("ora", "ore", "orario", "alle ore", "time").forEach { put(it, LabelRole.TIME) }
        listOf("luogo", "dove", "sede", "indirizzo", "presso", "location", "where", "address", "venue")
            .forEach { put(it, LabelRole.PLACE) }
        listOf(
            "tel",
            "telefono",
            "cell",
            "cellulare",
            "fax",
            "numero verde",
            "phone",
            "mobile",
            "codice",
            "code",
            "importo",
            "amount",
        ).forEach { put(it, LabelRole.NOT_A_DATE) }
    }
    private const val LONGEST = 3

    fun role(codePoint: Int): LabelRole? = emoji[codePoint]

    /**
     * [tokens] with every word label as one token. A word is a label with a colon after it ("Data:",
     * "Tel.:"); the «not a date» ones also when they start their line with none ("Tel 02 1234567").
     * Inside a sentence the same words are words: "al numero verde 800 123 123" keeps its date.
     */
    fun mark(tokens: List<Token>): List<Token> {
        val marked = ArrayList<Token>(tokens.size)
        var lineStart = true
        var i = 0
        while (i < tokens.size) {
            val token = tokens[i]
            val label = if (token.kind == TokenKind.WORD) labelAt(tokens, i, lineStart) else null
            if (label != null) {
                val (role, end) = label
                marked += Token(TokenKind.LABEL, "", token.start, tokens[end - 1].end, token.spaced, role = role)
                lineStart = false
                i = end
                continue
            }
            marked += token
            lineStart = when (token.kind) {
                TokenKind.BREAK -> true

                // "📞 Tel. 02 1234567", "- Tel 02 1234567": the word still starts the line
                TokenKind.SYMBOL, TokenKind.LABEL -> lineStart

                else -> false
            }
            i++
        }
        return marked
    }

    /** The label that starts at [from], the longest first, and the token after it. */
    private fun labelAt(tokens: List<Token>, from: Int, lineStart: Boolean): Pair<LabelRole, Int>? {
        for (count in LONGEST downTo 1) {
            val role = words[key(tokens, from, count) ?: continue] ?: continue
            var end = from + count
            if (tokens.getOrNull(end)?.isSymbol(".") == true) end++
            if (tokens.getOrNull(end)?.isSymbol(":") == true) return role to end + 1
            if (role == LabelRole.NOT_A_DATE && lineStart) return role to end
        }
        return null
    }

    private fun key(tokens: List<Token>, from: Int, count: Int): String? {
        if (from + count > tokens.size) return null
        val key = StringBuilder()
        for (i in from until from + count) {
            if (tokens[i].kind != TokenKind.WORD) return null
            if (i > from) key.append(' ')
            key.append(tokens[i].text)
        }
        return key.toString()
    }
}
