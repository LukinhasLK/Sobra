package com.unasp.sobra.data

import com.unasp.sobra.BuildConfig

/**
 * Endereços do servidor, definidos por tipo de build em `app/build.gradle.kts`:
 * - debug: `http://10.0.2.2:8084/api/v1` (no emulador, `10.0.2.2` é o computador onde ele roda;
 *   8084 é a porta do back end local);
 * - release: o valor da propriedade Gradle `SOBRA_API_URL` (sempre https).
 * BuildConfig é uma classe gerada na compilação, parecida com constantes `static final` do Java.
 */
object ApiConfig {
    val BASE_URL: String = BuildConfig.API_BASE_URL

    /** Política de privacidade, servida pelo próprio back end. */
    val PRIVACY_URL: String = privacyUrlFor(BASE_URL)

    /**
     * Troca o `/api/v1` do fim pelo caminho da política:
     * `https://x.com/api/v1` -> `https://x.com/privacidade.html`.
     * Separada (e sem nada de Android) para poder ser testada em teste de unidade.
     */
    fun privacyUrlFor(apiBaseUrl: String): String =
        apiBaseUrl.trim().trimEnd('/').removeSuffix(API_PATH).trimEnd('/') + PRIVACY_PATH

    private const val API_PATH = "/api/v1"
    private const val PRIVACY_PATH = "/privacidade.html"
}
