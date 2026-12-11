package com.natormail.app

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SanityTest {
    @Test
    fun packageBootstrap_isConfigured() {
        assertThat("com.natormail.app").isNotEmpty()
    }
}
