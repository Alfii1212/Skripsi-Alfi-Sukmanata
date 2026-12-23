package com.yuch.aturdana

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiResponseTest {
    @Test
    fun joinsTextPartsAndExcludesThoughts() {
        val response = JSONObject("""{"candidates":[{"content":{"parts":[{"text":"internal","thought":true},{"text":"Bagian satu. "},{"text":"Bagian dua."}]},"finishReason":"STOP"}]}""")
        assertEquals("Bagian satu. Bagian dua.", GeminiHelper.parseResponse(response))
    }

    @Test
    fun reportsTruncatedResponse() {
        val response = JSONObject("""{"candidates":[{"content":{"parts":[{"text":"Jawaban"}]},"finishReason":"MAX_TOKENS"}]}""")
        assertTrue(GeminiHelper.parseResponse(response).contains("terpotong"))
    }

    @Test
    fun reportsMissingText() {
        val response = JSONObject("""{"candidates":[{"finishReason":"MAX_TOKENS"}]}""")
        assertTrue(GeminiHelper.parseResponse(response).contains("batas token"))
    }
}
