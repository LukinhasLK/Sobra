package com.unasp.sobra.ui.components

import com.unasp.sobra.data.DemoData
import com.unasp.sobra.ui.model.Category
import com.unasp.sobra.ui.model.Expense
import java.math.BigDecimal
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryChartTest {

    private val day = LocalDate.of(2026, 9, 1)
    private var nextId = 1L

    // Atalho para montar um gasto só com categoria e valor.
    private fun expense(category: Category, amount: String) =
        Expense(nextId++, "Teste", category, day, BigDecimal(amount))

    @Test
    fun emptyListHasNoSlices() {
        assertTrue(chartSlices(emptyList()).isEmpty())
    }

    @Test
    fun zeroTotalHasNoSlices() {
        assertTrue(chartSlices(listOf(expense(Category.Food, "0"))).isEmpty())
    }

    @Test
    fun demoExpensesAreGroupedAndSortedLargestFirst() {
        // Mockup: Moradia 1.200; Alimentação 420 + 156 = 576; Saúde 120; Educação 89;
        // Transporte 85; Lazer 39,90 → 6 categorias, mais que as 5 linhas da legenda.
        val slices = chartSlices(DemoData.expenses)
        assertEquals(MAX_LEGEND_ROWS, slices.size)
        assertEquals(
            listOf(Category.Housing, Category.Food, Category.Health, Category.Education, null),
            slices.map { it.category },
        )
        assertEquals(0, BigDecimal("576.00").compareTo(slices[1].amount))
        // "Outras categorias" = Transporte 85 + Lazer 39,90.
        assertEquals(0, BigDecimal("124.90").compareTo(slices.last().amount))
        assertEquals(OtherCategoriesColor, slices.last().color)
    }

    @Test
    fun percentagesAlwaysSumTo100() {
        assertEquals(100, chartSlices(DemoData.expenses).sumOf { it.percent })
        // Três partes iguais: 33 + 33 + 34 (arredondar cada uma daria 99).
        val thirds = chartSlices(
            listOf(expense(Category.Food, "10"), expense(Category.Health, "10"), expense(Category.Leisure, "10")),
        )
        assertEquals(100, thirds.sumOf { it.percent })
        assertEquals(listOf(34, 33, 33), thirds.map { it.percent })
    }

    @Test
    fun fractionsSumToOne() {
        assertEquals(1f, chartSlices(DemoData.expenses).sumOf { it.fraction.toDouble() }.toFloat(), 0.0001f)
    }

    @Test
    fun fiveCategoriesAreNotGrouped() {
        val slices = chartSlices(
            listOf(
                expense(Category.Housing, "500"),
                expense(Category.Food, "400"),
                expense(Category.Transport, "300"),
                expense(Category.Health, "200"),
                expense(Category.Leisure, "100"),
            ),
        )
        assertEquals(5, slices.size)
        assertTrue(slices.all { it.category != null })
    }

    @Test
    fun singleCategoryIsTheWholeRing() {
        val slices = chartSlices(listOf(expense(Category.Food, "420"), expense(Category.Food, "156")))
        assertEquals(1, slices.size)
        assertEquals(100, slices.single().percent)
        assertEquals(1f, slices.single().fraction, 0f)
        assertFalse(slices.single().outlined)
    }

    @Test
    fun repeatedColorIsOutlinedOnTheSmallerSlice() {
        // Moradia e Educação usam a mesma cor (Teal): só a menor recebe o contorno.
        val slices = chartSlices(listOf(expense(Category.Education, "100"), expense(Category.Housing, "900")))
        assertEquals(Category.Housing, slices[0].category)
        assertFalse(slices[0].outlined)
        assertEquals(Category.Education, slices[1].category)
        assertTrue(slices[1].outlined)
        assertEquals(slices[0].color, slices[1].color)
    }

    @Test
    fun tieKeepsEnumOrder() {
        val slices = chartSlices(listOf(expense(Category.Leisure, "50"), expense(Category.Food, "50")))
        assertEquals(listOf(Category.Food, Category.Leisure), slices.map { it.category })
        assertNull(slices.firstOrNull { it.category == null })
    }
}
