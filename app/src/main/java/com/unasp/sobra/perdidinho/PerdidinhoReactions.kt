package com.unasp.sobra.perdidinho

import com.unasp.sobra.data.CreditCardCatalog
import com.unasp.sobra.domain.Bill
import com.unasp.sobra.domain.BillStatus
import com.unasp.sobra.domain.billDueDate
import com.unasp.sobra.domain.suggestedMonthlyContribution
import com.unasp.sobra.ui.format.toBrl
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/**
 * Reações do Perdidinho a ações que não são despesa nem aporte: criar conta, pagar conta, abrir
 * a lista de contas com algo atrasado, criar objetivo e trocar o cartão atual.
 * Kotlin puro (sem Android), só monta a fala; QUANDO falar (e se pode) é do PerdidinhoViewModel.
 * O dinheiro é sempre BigDecimal e nenhuma fala promete rendimento.
 */
object PerdidinhoReactions {

    // ---- Contas ----

    /** Conta recém-criada: confirma e diz quando vence (o aviso chega um dia antes). */
    fun billCreated(description: String, dueDay: Int, today: LocalDate): Tip {
        val due = billDueDate(YearMonth.from(today), dueDay)
        val days = ChronoUnit.DAYS.between(today, due)
        val name = shortName(description)
        val text = when {
            days > 1 -> "Anotei \"$name\". Vence dia ${due.dayOfMonth}, daqui a $days dias. Eu te aviso um dia antes."
            days == 1L -> "Anotei \"$name\". Vence amanhã, então o aviso é hoje mesmo."
            days == 0L -> "Anotei \"$name\". Ela vence hoje! Quando pagar, marque como paga na lista."
            else -> "Anotei \"$name\". Neste mês ela venceu dia ${due.dayOfMonth}; se já pagou, marque como paga. " +
                "Nos próximos meses eu aviso um dia antes."
        }
        return Tip(
            id = "conta-criada:${description.trim().lowercase(PT_BR)}",
            level = TipLevel.Good,
            title = "Conta anotada!",
            text = text,
            mood = Mood.Happy,
        )
    }

    /** Todas as contas do mês ficam pagas se [paid] for paga agora (a lista [all] ainda a traz como aberta). */
    fun completesMonth(paid: Bill, all: List<Bill>): Boolean =
        all.isNotEmpty() && all.all { it.isPaid || it.id == paid.id }

    /** Conta marcada como paga (e o mês ainda tem outras abertas): comemora de leve e diz quantas faltam. */
    fun billPaid(paid: Bill, all: List<Bill>): Tip {
        val open = all.filter { !it.isPaid && it.id != paid.id }
        val name = shortName(paid.description)
        val text = when (open.size) {
            0 -> "\"$name\" paga! Não sobrou nenhuma conta aberta neste mês."
            1 -> "\"$name\" paga! Falta só 1 conta neste mês."
            else -> "\"$name\" paga! Faltam ${open.size} contas neste mês."
        }
        return Tip(
            id = "conta-paga:${paid.id}",
            level = TipLevel.Good,
            title = "Conta paga!",
            text = text,
            mood = Mood.Happy,
        )
    }

    /** Comemoração maior: todas as contas do mês pagas. [all] é a lista de antes do toque (veja [completesMonth]). */
    fun allBillsPaidStage(month: YearMonth, paid: Bill, all: List<Bill>): Stage {
        val total = (all.filter { it.isPaid } + paid).distinctBy { it.id }.map { it.amount }
            .fold(BigDecimal.ZERO) { acc, v -> acc + v }
        val count = all.size
        val name = monthName(month)
        return Stage(
            id = "contas-pagas:$month",
            tone = StageTone.Great,
            lines = listOf(
                StageLine(
                    "Contas de $name em dia! 🎉",
                    "Você pagou ${plural(count.toLong(), "conta", "contas")} do mês, ${total.toBrl()} no total.",
                ),
                StageLine("Que organização", "Pagar em dia evita multa e susto. É isso que deixa o mês leve."),
            ),
        )
    }

    /** Ao abrir a lista de contas: avisa das atrasadas (a mais antiga primeiro). Null se não há nenhuma. */
    fun overdueBillsTip(bills: List<Bill>): Tip? {
        val overdue = bills.filter { it.status == BillStatus.Overdue }.sortedBy { it.dueDate }
        val oldest = overdue.firstOrNull() ?: return null
        val total = overdue.fold(BigDecimal.ZERO) { acc, b -> acc + b.amount }
        val first = "\"${shortName(oldest.description)}\""
        val text = if (overdue.size == 1) {
            "$first venceu dia ${oldest.dueDate.dayOfMonth} e ainda não foi paga (${total.toBrl()}). Dá para resolver hoje?"
        } else {
            "Você tem ${overdue.size} contas atrasadas, ${total.toBrl()} no total. A mais antiga é $first, do dia ${oldest.dueDate.dayOfMonth}."
        }
        return Tip(
            // Id fixo: o app só repete esta fala no dia seguinte.
            id = "contas-atrasadas",
            level = TipLevel.Warning,
            title = if (overdue.size == 1) "Conta atrasada" else "Contas atrasadas",
            text = text,
            mood = Mood.Worried,
        )
    }

    // ---- Objetivos ----

    /** Objetivo recém-criado: confirma e mostra quanto guardar por mês. */
    fun goalCreated(name: String, target: BigDecimal, months: Int): Tip {
        val monthly = suggestedMonthlyContribution(target, months)
        return Tip(
            id = "objetivo-criado:${name.trim().lowercase(PT_BR)}",
            level = TipLevel.Good,
            title = "Objetivo criado!",
            text = "\"${shortName(name)}\" está no mapa: ${target.toBrl()} em ${plural(months.toLong(), "mês", "meses")}. " +
                "Guardando cerca de ${monthly.toBrl()} por mês, você chega lá.",
            mood = Mood.Happy,
        )
    }

    // ---- Cartão ideal ----

    /**
     * A pessoa trocou o cartão que usa hoje: se o novo já é o melhor para a renda, elogia; se existe
     * um melhor, sugere (mesmos números da dica do mês, via [buildCardHint]). Null para "outro",
     * "nenhum" ou renda desconhecida (não há o que comparar).
     */
    fun cardChanged(newId: String?, income: BigDecimal): Tip? {
        val card = CreditCardCatalog.byId(newId) ?: return null
        if (income.signum() <= 0) return null
        val hint = buildCardHint(newId, income)
            ?: return Tip(
                id = "cartao-atual-ok:${card.id}",
                level = TipLevel.Good,
                title = "Boa escolha!",
                text = "O ${card.name} já é o que mais pontua entre os cartões que cabem na sua renda. Pode ficar com ele!",
                mood = Mood.Happy,
            )
        val points = pointsLabel(hint.extraPoints)
        return Tip(
            id = "cartao-atual-melhor:${card.id}",
            level = TipLevel.Info,
            title = "Tem um cartão melhor",
            text = "Com a sua renda, o ${hint.bestName} dá $points a mais por dólar que o ${card.name}. " +
                "Vale olhar na lista!",
        )
    }
}
