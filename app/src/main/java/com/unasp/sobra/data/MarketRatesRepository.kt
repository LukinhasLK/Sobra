package com.unasp.sobra.data

import com.unasp.sobra.domain.MarketRates
import java.io.IOException
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException

/**
 * Busca as taxas do dia na API pública do Banco Central (SGS). É gratuita, oficial e não
 * precisa de cadastro nem de chave. Documentação: https://dadosabertos.bcb.gov.br
 *
 * Usa só o que já vem no Android (HttpURLConnection + org.json), sem bibliotecas extras.
 */
class MarketRatesRepository {

    /**
     * `suspend` = função que pode "pausar" sem travar a tela (como um Future no Java).
     * @throws IOException sem internet ou se o servidor falhar.
     * @throws JSONException se a resposta vier num formato inesperado.
     */
    suspend fun fetchRates(): MarketRates {
        val selic = fetchLatest(SERIES_SELIC)
        val cdiDaily = fetchLatest(SERIES_CDI_DAILY)
        val ipca = fetchLatest(SERIES_IPCA_12M)
        return MarketRates(
            selic = selic.value,
            cdi = annualizeDailyRate(cdiDaily.value),
            ipca12Months = ipca.value,
            // A data do CDI é o último dia útil; a da Selic meta vem até a próxima reunião do Copom.
            date = cdiDaily.date,
        )
    }

    /** CDI diário (% ao dia) → % ao ano, com 252 dias úteis: ((1 + d/100)^252 − 1) × 100. */
    private fun annualizeDailyRate(dailyPercent: BigDecimal): BigDecimal =
        (BigDecimal.ONE + dailyPercent.divide(HUNDRED, MathContext.DECIMAL64))
            .pow(BUSINESS_DAYS_IN_YEAR, MathContext.DECIMAL64)
            .subtract(BigDecimal.ONE)
            .multiply(HUNDRED)
            .setScale(2, RoundingMode.HALF_UP)

    private data class Point(val date: String, val value: BigDecimal)

    // withContext(Dispatchers.IO) roda o bloco numa thread de rede, fora da thread da tela.
    private suspend fun fetchLatest(series: Int): Point = withContext(Dispatchers.IO) {
        val url = URL("$BASE_URL/bcdata.sgs.$series/dados/ultimos/1?formato=json")
        val connection = url.openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("Banco Central respondeu ${connection.responseCode} para a série $series")
            }
            // use { } fecha o stream no fim, como o try-with-resources do Java.
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            // Resposta: [{"data":"10/11/2026","valor":"15.00"}]
            val item = JSONArray(body).getJSONObject(0)
            val value = item.getString("valor").toBigDecimalOrNull()
                ?: throw JSONException("Valor inválido na série $series")
            Point(date = item.getString("data"), value = value)
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val BASE_URL = "https://api.bcb.gov.br/dados/serie"
        const val SERIES_SELIC = 432       // Meta Selic definida pelo Copom (% a.a.)
        const val SERIES_CDI_DAILY = 12    // CDI diário (% ao dia); a série anual 4389 respondia 304
        const val BUSINESS_DAYS_IN_YEAR = 252
        val HUNDRED = BigDecimal("100")
        const val SERIES_IPCA_12M = 13522  // IPCA acumulado em 12 meses (%)
        const val TIMEOUT_MS = 10_000
    }
}
