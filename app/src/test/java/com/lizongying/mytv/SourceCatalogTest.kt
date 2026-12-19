package com.lizongying.mytv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceCatalogTest {
    @Test
    fun parsesAndDeduplicatesValidatedRoutes() {
        val parsed = SourceCatalog.parse(
            """{"version":2,"updated_at":"2026-12-19","channels":{"CCTV1":["http://one/live.m3u8","http://one/live.m3u8","ftp://bad"],"CCTV8":["https://two/live.m3u8"]}}"""
        )
        requireNotNull(parsed)
        assertEquals("2026-12-19", parsed.updatedAt)
        assertEquals(listOf("http://one/live.m3u8"), parsed.channels["CCTV1"])
        assertTrue(parsed.channels["CCTV8"].orEmpty().single().startsWith("https://"))
    }

    @Test
    fun rejectsCatalogWithoutPlayableChannel() {
        assertNull(SourceCatalog.parse("{\"version\":2,\"channels\":{\"CCTV1\":[\"ftp://bad\"]}}"))
    }
}
