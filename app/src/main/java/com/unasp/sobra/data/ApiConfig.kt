package com.unasp.sobra.data

import com.unasp.sobra.BuildConfig

/**
 * Endereço da API, definido no app/build.gradle.kts.
 * Debug: `10.0.2.2` é o computador onde o emulador roda (o `localhost` do emulador seria ele mesmo).
 * Release (loja): o endereço hospedado, passado com -PsobraApiUrl=https://...
 */
object ApiConfig {
    val BASE_URL: String = BuildConfig.API_URL
}
