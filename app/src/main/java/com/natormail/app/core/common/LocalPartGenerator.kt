package com.natormail.app.core.common

import kotlin.random.Random

object LocalPartGenerator {
    private const val ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789"

    fun randomLocalPart(length: Int = 10, random: Random = Random.Default): String {
        val safeLength = length.coerceIn(4, 32)
        return buildString(safeLength) {
            repeat(safeLength) {
                append(ALPHABET[random.nextInt(ALPHABET.length)])
            }
        }
    }
}
