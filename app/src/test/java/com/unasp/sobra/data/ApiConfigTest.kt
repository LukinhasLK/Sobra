package com.unasp.sobra.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ApiConfigTest {

    @Test
    fun privacyPolicyLivesNextToTheApiOnTheSameServer() {
        assertEquals("https://exemplo.com/privacidade.html", ApiConfig.privacyUrlFor("https://exemplo.com/api/v1"))
        assertEquals("http://10.0.2.2:8084/privacidade.html", ApiConfig.privacyUrlFor("http://10.0.2.2:8084/api/v1"))
    }

    @Test
    fun trailingSlashOrSpacesInThePropertyDoNotBreakTheLink() {
        assertEquals("https://exemplo.com/privacidade.html", ApiConfig.privacyUrlFor("https://exemplo.com/api/v1/"))
        assertEquals("https://exemplo.com/privacidade.html", ApiConfig.privacyUrlFor("  https://exemplo.com/api/v1 "))
    }

    @Test
    fun keepsAPathPrefixBeforeTheApi() {
        // Back end publicado num subcaminho (ex.: atrás de um proxy): a política fica no mesmo prefixo.
        assertEquals(
            "https://exemplo.com/sobra/privacidade.html",
            ApiConfig.privacyUrlFor("https://exemplo.com/sobra/api/v1"),
        )
    }

    @Test
    fun debugBuildPointsToTheLocalServer() {
        // Os testes de unidade rodam com a BuildConfig da debug.
        assertEquals("http://10.0.2.2:8084/api/v1", ApiConfig.BASE_URL)
        assertEquals("http://10.0.2.2:8084/privacidade.html", ApiConfig.PRIVACY_URL)
    }
}
