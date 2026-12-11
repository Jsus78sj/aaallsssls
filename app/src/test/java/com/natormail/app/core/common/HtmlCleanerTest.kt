package com.natormail.app.core.common

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class HtmlCleanerTest {

    @Test
    fun htmlToText_stripsScriptsStylesAndPreservesParagraphBreaks() {
        val html = """
            <html>
              <head><title>Hidden</title><style>body { color: red; }</style></head>
              <body>
                <script>alert('xss')</script>
                <p>Hello &amp; welcome!</p>
                <div>Your code is <b>849201</b><br/>Thanks&#33;</div>
              </body>
            </html>
        """.trimIndent()

        val text = HtmlCleaner.htmlToText(html)
        assertThat(text).doesNotContain("alert")
        assertThat(text).doesNotContain("color: red")
        assertThat(text).doesNotContain("Hidden")
        assertThat(text).contains("Hello & welcome!")
        assertThat(text).contains("Your code is 849201")
        assertThat(text).contains("Thanks!")
    }

    @Test
    fun htmlToText_decodesHexAndNamedEntities() {
        val html = "<p>&lt;OTP&gt; &#x31;&#x32;&#x33;&#x34;&nbsp;ok</p>"
        val text = HtmlCleaner.htmlToText(html)
        assertThat(text).isEqualTo("<OTP> 1234 ok")
    }

    @Test
    fun htmlToText_handlesBlankInput() {
        assertThat(HtmlCleaner.htmlToText(null)).isEmpty()
        assertThat(HtmlCleaner.htmlToText("   ")).isEmpty()
    }
}
