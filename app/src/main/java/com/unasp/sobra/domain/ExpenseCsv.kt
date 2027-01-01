package com.unasp.sobra.domain

import com.unasp.sobra.ui.model.Category
import com.unasp.sobra.ui.model.Expense
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.format.DateTimeFormatter

// Planilha dos gastos do mês, para o Excel em português abrir direto: separador ";", vírgula decimal,
// BOM UTF-8 (sem ele o Excel mostra "AlimentaÃ§Ã£o") e linhas separadas por CRLF. Tudo local.

/** Marca de ordem de bytes do UTF-8; o Excel usa para reconhecer a codificação. */
const val CSV_BOM = "\uFEFF"

private const val SEPARATOR = ";"
private const val LINE_END = "\r\n"
private val CSV_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy")

/** Cabeçalho da planilha; as 7 colunas seguem esta ordem. */
val CSV_HEADER: List<String> =
    listOf("Data", "Descrição", "Categoria", "Valor", "Parcela", "Dividido com", "A receber")

/** "1234,50": vírgula decimal, 2 casas, sem separador de milhar (o Excel lê como número). */
fun BigDecimal.toCsvNumber(): String = setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',')

/**
 * Escapa um campo: se tiver ";", aspas ou quebra de linha, vai entre aspas (aspas viram ""). Textos que o Excel
 * leria como fórmula (começam com = + - @) ganham um apóstrofo na frente: a descrição vem do usuário e não
 * pode executar nada ao abrir a planilha.
 */
fun csvField(raw: String): String {
    val safe = if (raw.isNotEmpty() && raw[0] in "=+-@\t\r") "'$raw" else raw
    val needsQuotes = safe.any { it == ';' || it == '"' || it == '\n' || it == '\r' }
    return if (needsQuotes) "\"" + safe.replace("\"", "\"\"") + "\"" else safe
}

/**
 * Monta o CSV dos [expenses] (ordem: data, depois id). [categoryName] traduz a categoria (os nomes ficam nos
 * recursos de texto, que esta função pura não enxerga). "A receber" é o que a pessoa ainda deve (0,00 se já
 * devolveu; vazio se não houve divisão). Começa com o BOM.
 */
fun buildExpensesCsv(expenses: List<Expense>, categoryName: (Category) -> String): String {
    val sb = StringBuilder(CSV_BOM)
    sb.append(CSV_HEADER.joinToString(SEPARATOR) { csvField(it) }).append(LINE_END)
    for (e in expenses.sortedWith(compareBy({ it.date }, { it.id }))) {
        val split = e.split
        val columns = listOf(
            e.date.format(CSV_DATE),
            e.title,
            categoryName(e.category),
            e.amount.toCsvNumber(),
            e.installment?.label.orEmpty(),
            split?.person.orEmpty(),
            when {
                split == null -> ""
                split.received -> BigDecimal.ZERO.toCsvNumber()
                else -> split.amount.toCsvNumber()
            },
        )
        sb.append(columns.joinToString(SEPARATOR) { csvField(it) }).append(LINE_END)
    }
    return sb.toString()
}

/** Nome do arquivo: "gastos-2026-09.csv". */
fun csvFileName(month: java.time.YearMonth): String = "gastos-$month.csv"
