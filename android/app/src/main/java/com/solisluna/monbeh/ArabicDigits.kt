package com.solisluna.monbeh

object ArabicDigits {
    private const val AR = "٠١٢٣٤٥٦٧٨٩"

    fun of(n: Int): String {
        val s = n.toString()
        val sb = StringBuilder()
        for (ch in s) {
            if (ch in '0'..'9') sb.append(AR[ch - '0']) else sb.append(ch)
        }
        return sb.toString()
    }

    fun of(s: String): String {
        val sb = StringBuilder()
        for (ch in s) {
            if (ch in '0'..'9') sb.append(AR[ch - '0']) else sb.append(ch)
        }
        return sb.toString()
    }
}
