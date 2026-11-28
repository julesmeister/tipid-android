package com.julesmeister.tipid.feature.receipt

import java.util.Locale

/** Expands abbreviated receipt wording, for example CHCKN BRST into Chicken Breast. */
object ReceiptNameNormalizer {
    private val aliases: Map<String, String> = mapOf(
        "chckn" to "chicken", "chkn" to "chicken", "chikn" to "chicken",
        "brst" to "breast", "brest" to "breast", "thgh" to "thigh",
        "bnls" to "boneless", "wngs" to "wings", "wng" to "wing",
        "grnd" to "ground", "crrt" to "carrot", "crrts" to "carrots",
        "tmto" to "tomato", "tmtos" to "tomatoes", "ptato" to "potato",
        "ptatos" to "potatoes", "grlc" to "garlic", "gngr" to "ginger",
        "onn" to "onion", "mlk" to "milk", "chs" to "cheese",
        "chse" to "cheese", "btr" to "butter", "rce" to "rice",
        "sgr" to "sugar", "vngr" to "vinegar", "ckng" to "cooking",
        "frsh" to "fresh", "wht" to "white", "brn" to "brown",
        "bred" to "bread", "veg" to "vegetable", "vegs" to "vegetables",
        "sardn" to "sardines"
    )

    fun expand(name: String): String {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return trimmed
        val tokens = trimmed.split(' ').filter { it.isNotEmpty() }
        val allCaps = trimmed.none { it.isLowerCase() }
        var hit = false
        val pieces = tokens.map { token ->
            val bare = token.trim('.', ',', ';', ':').lowercase(Locale.US)
            val full = aliases[bare]
            when {
                full != null -> {
                    hit = true
                    titleWord(full)
                }
                allCaps -> titleWord(token.lowercase(Locale.US))
                else -> token
            }
        }
        return if (hit) pieces.joinToString(" ") else trimmed
    }

    fun wasExpanded(raw: String, expanded: String): Boolean =
        !raw.trim().equals(expanded.trim(), ignoreCase = true)

    private fun titleWord(word: String): String =
        word.replaceFirstChar { it.titlecase(Locale.US) }
}
