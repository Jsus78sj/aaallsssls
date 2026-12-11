package com.natormail.app.core.common

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class OtpExtractorTest {

    @Test
    fun extractCodes_prioritizesEnglishKeywordMatches() {
        val text = "Order 2026 confirmed. Your verification code is: 849201. Support ref 99999."
        val codes = OtpExtractor.extractCodes(text)
        assertThat(codes.first()).isEqualTo("849201")
    }

    @Test
    fun extractCodes_prioritizesArabicKeywordMatches() {
        val text = "مرحباً، رمز التحقق الخاص بك هو 539012 وصالح لمدة 10 دقائق."
        val codes = OtpExtractor.extractCodes(text)
        assertThat(codes).containsExactly("539012")
    }

    @Test
    fun extractCodes_supportsArabicKoodKeyword() {
        val text = "كود التفعيل: 7741"
        val codes = OtpExtractor.extractCodes(text)
        assertThat(codes).containsExactly("7741")
    }

    @Test
    fun extractCodes_detectsStandaloneDigitLine() {
        val text = "Use the number below to sign in:\n\n[654321]\n\nDo not share."
        val codes = OtpExtractor.extractCodes(text)
        assertThat(codes).containsExactly("654321")
    }

    @Test
    fun extractCodes_fallsBackToIsolatedDigitsAndIgnoresDecimals() {
        val text = "Price 12.3456 USD — reference 482910 expires soon."
        val codes = OtpExtractor.extractCodes(text)
        assertThat(codes).containsExactly("482910")
    }

    @Test
    fun extractCodes_respectsMaxResultsAndDeduplicates() {
        val text = "OTP: 1111\nOTP: 1111\nCode: 2222\nPIN: 3333"
        val codes = OtpExtractor.extractCodes(text, maxResults = 2)
        assertThat(codes).containsExactly("1111", "2222").inOrder()
    }
}
