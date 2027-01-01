package com.unasp.sobra.domain

import com.unasp.sobra.ui.model.Category
import com.unasp.sobra.ui.model.Expense
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpenseCsvTest {

    private fun name(c: Category) = when (c) {
        Category.Food -> "Alimentação"
        Category.Housing -> "Moradia"
        else -> "Outros"
    }

    private fun expense(
        id: Long, title: String, day: Int, amount: String,
        installment: Installment? = null, split: ExpenseSplit? = null, category: Category = Category.Food,
    ) = Expense(id, title, category, LocalDate.of(2026, 9, day), BigDecimal(amount), installment, split)

    private fun lines(csv: String) = csv.removePrefix(CSV_BOM).split("\r\n").filter { it.isNotEmpty() }

    @Test
    fun startsWithBomAndHasTheSevenColumns() {
        val csv = buildExpensesCsv(emptyList(), ::name)
        assertTrue(csv.startsWith(CSV_BOM))
        assertEquals(listOf("Data;Descrição;Categoria;Valor;Parcela;Dividido com;A receber"), lines(csv))
    }

    @Test
    fun usesSemicolonAndDecimalComma() {
        val csv = buildExpensesCsv(listOf(expense(1, "Mercado", 5, "1234.5")), ::name)
        assertEquals("05/09/2026;Mercado;Alimentação;1234,50;;;", lines(csv)[1])
    }

    @Test
    fun showsInstallmentAndSplit() {
        val csv = buildExpensesCsv(
            listOf(
                expense(1, "Geladeira (2/10)", 5, "100.00", installment = Installment(9, 2, 10), category = Category.Housing),
                expense(2, "Pizza", 6, "200.00", split = ExpenseSplit("Ana", BigDecimal("80.00"), received = false)),
                expense(3, "Cinema", 7, "50.00", split = ExpenseSplit("Caio", BigDecimal("25.00"), received = true)),
            ),
            ::name,
        )
        val l = lines(csv)
        assertEquals("05/09/2026;Geladeira (2/10);Moradia;100,00;2/10;;", l[1])
        assertEquals("06/09/2026;Pizza;Alimentação;200,00;;Ana;80,00", l[2])
        assertEquals("07/09/2026;Cinema;Alimentação;50,00;;Caio;0,00", l[3]) // já recebido: nada a receber
    }

    @Test
    fun sortsByDateThenId() {
        val csv = buildExpensesCsv(listOf(expense(2, "B", 9, "1"), expense(1, "A", 9, "1"), expense(3, "C", 2, "1")), ::name)
        assertEquals(listOf("C", "A", "B"), lines(csv).drop(1).map { it.split(";")[1] })
    }

    @Test
    fun escapesSeparatorQuotesAndFormulas() {
        assertEquals("\"a;b\"", csvField("a;b"))
        assertEquals("\"diz \"\"oi\"\"\"", csvField("diz \"oi\""))
        assertEquals("'=SOMA(A1)", csvField("=SOMA(A1)"))
        assertEquals("'-1", csvField("-1"))
        assertEquals("normal", csvField("normal"))
    }

    @Test
    fun fileNameHasTheMonth() {
        assertEquals("gastos-2026-09.csv", csvFileName(YearMonth.of(2026, 9)))
    }
}
