package com.unasp.sobra.data

import com.unasp.sobra.data.remote.ApiClient
import com.unasp.sobra.domain.Bill
import com.unasp.sobra.domain.BillsOverview
import com.unasp.sobra.domain.UPCOMING_DAYS
import com.unasp.sobra.domain.allBillsPaid
import com.unasp.sobra.domain.billStatus
import com.unasp.sobra.domain.sortedByDueDate
import com.unasp.sobra.domain.upcomingBills
import com.unasp.sobra.ui.model.Category
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import org.json.JSONObject

/** Contas do mês (`/contas`): listar, criar, editar, desativar, marcar como paga e desfazer. */
class BillsRepository(private val api: ApiClient) {

    /**
     * Contas do mês, em ordem de vencimento. O status é recalculado aqui com a data do aparelho
     * (a API só diz se foi paga), para a Home, a lista e o lembrete concordarem entre si.
     */
    suspend fun list(month: YearMonth, today: LocalDate = LocalDate.now()): List<Bill> {
        val array = api.get("/contas?mes=$month").getJSONArray("contas")
        return (0 until array.length()).map { parseBill(array.getJSONObject(it), today) }.sortedByDueDate()
    }

    /** Para o card da Home: o mês atual e, se a janela de 7 dias passa do fim do mês, o seguinte. */
    suspend fun overview(today: LocalDate = LocalDate.now()): BillsOverview {
        val thisMonth = YearMonth.from(today)
        val current = list(thisMonth, today)
        val windowEnd = today.plusDays(UPCOMING_DAYS)
        val next = if (YearMonth.from(windowEnd) != thisMonth) list(YearMonth.from(windowEnd), today) else emptyList()
        return BillsOverview(
            hasBills = current.isNotEmpty(),
            upcoming = upcomingBills(current + next, today),
            allPaid = allBillsPaid(current),
        )
    }

    /** Contas que o lembrete precisa olhar: o mês de hoje e o de amanhã (podem ser meses diferentes). */
    suspend fun listForReminders(today: LocalDate): List<Bill> =
        setOf(YearMonth.from(today), YearMonth.from(today.plusDays(1))).flatMap { list(it, today) }

    suspend fun create(description: String, category: Category, dueDay: Int, amount: BigDecimal) {
        api.post("/contas", body(description, category, dueDay, amount))
    }

    /** `PUT /contas/{id}`: troca os quatro campos de uma vez (igual às despesas). */
    suspend fun update(id: Long, description: String, category: Category, dueDay: Int, amount: BigDecimal) {
        api.put("/contas/$id", body(description, category, dueDay, amount))
    }

    /** Desativa a conta (`DELETE /contas/{id}`, 204): some das listas; as despesas já geradas ficam. */
    suspend fun deactivate(id: Long) {
        api.delete("/contas/$id")
    }

    /** Marca como paga no mês: a API cria uma despesa com a data de hoje. */
    suspend fun markPaid(id: Long, month: YearMonth) {
        api.post("/contas/$id/pagamento?mes=$month", JSONObject())
    }

    /** Desfaz o pagamento do mês: a API apaga a despesa que ele gerou (204). */
    suspend fun undoPayment(id: Long, month: YearMonth) {
        api.delete("/contas/$id/pagamento?mes=$month")
    }

    private fun body(description: String, category: Category, dueDay: Int, amount: BigDecimal) = JSONObject()
        .put("descricao", description.trim())
        .put("categoria_codigo", categoryToCode(category))
        .put("dia_vencimento", dueDay)
        .put("valor", amount.toMoney())

    private fun parseBill(item: JSONObject, today: LocalDate): Bill {
        val dueDate = LocalDate.parse(item.getString("vencimento"))
        val paidOn = if (item.isNull("pago_em")) null else LocalDate.parse(item.getString("pago_em"))
        return Bill(
            id = item.getLong("id"),
            description = item.getString("descricao"),
            amount = BigDecimal(item.getString("valor")),
            category = categoryFromCode(item.getJSONObject("categoria").getString("codigo")),
            dueDay = item.getInt("dia_vencimento"),
            dueDate = dueDate,
            paidOn = paidOn,
            status = billStatus(paid = item.getString("status") == "PAGA", dueDate = dueDate, today = today),
        )
    }
}

private val billsRepository by lazy { BillsRepository(Graph.api) }

/** `Graph.bills`: o repositório das contas, sem precisar mexer no Graph (extensão sobre o object). */
val Graph.bills: BillsRepository get() = billsRepository
