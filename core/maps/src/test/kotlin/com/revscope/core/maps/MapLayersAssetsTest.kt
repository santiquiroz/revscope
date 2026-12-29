package com.revscope.core.maps

import org.junit.Assert.assertEquals
import org.junit.Test

class MapLayersAssetsTest {

    @Test
    fun `english dark map selects english asset`() {
        assertEquals("map-layers-dark-en.json", mapLayersAssetName(dark = true, language = "en"))
    }

    @Test
    fun `spanish light map selects spanish asset`() {
        assertEquals("map-layers-light.json", mapLayersAssetName(dark = false, language = "es"))
    }

    @Test
    fun `portuguese light map selects portuguese asset`() {
        assertEquals("map-layers-light-pt.json", mapLayersAssetName(dark = false, language = "pt"))
    }

    @Test
    fun `portuguese dark map selects portuguese asset`() {
        assertEquals("map-layers-dark-pt.json", mapLayersAssetName(dark = true, language = "pt"))
    }

    @Test
    fun `unsupported language falls back to spanish asset`() {
        assertEquals("map-layers-light.json", mapLayersAssetName(dark = false, language = "fr"))
    }
}
