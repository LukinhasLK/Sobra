package com.unasp.sobra.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.unasp.sobra.data.Graph
import com.unasp.sobra.perdidinho.Achievement
import com.unasp.sobra.perdidinho.FinanceSnapshot
import com.unasp.sobra.perdidinho.GoalStatus
import com.unasp.sobra.perdidinho.Mood
import com.unasp.sobra.perdidinho.PerdidinhoBrain
import com.unasp.sobra.perdidinho.PerdidinhoScreen
import com.unasp.sobra.perdidinho.Stage
import com.unasp.sobra.perdidinho.Tip
import com.unasp.sobra.perdidinho.TipLevel
import com.unasp.sobra.perdidinho.newAchievements
import java.math.BigDecimal
import java.time.LocalDate

/**
 * Decide QUANDO o Perdidinho fala (o QUE ele fala vem do PerdidinhoBrain).
 * Fica no escopo do app (criado no NavHost): o mascote é o mesmo em todas as telas.
 *
 * Regras para não incomodar:
 * - só uma coisa por vez (balão OU apresentação grande);
 * - a mesma fala aparece no máximo uma vez por dia; apresentações grandes, uma vez por mês;
 * - cada conquista ganha festa uma vez só (quem acabou de chegar não recebe todas de uma vez);
 * - desligado no Perfil, ele não aparece.
 */
class PerdidinhoViewModel : ViewModel() {
    private val store = Graph.perdidinho

    var enabled by mutableStateOf(store.enabled)
        private set

    /** Balão pequeno ao lado do mascote. */
    var bubble by mutableStateOf<Tip?>(null)
        private set

    /** Apresentação grande no meio da tela (boas-vindas, meta atingida, mês estourado). */
    var stage by mutableStateOf<Stage?>(null)
        private set

    /** Lista de dicas aberta ao tocar no mascote; null = fechada. */
    var sheetTips by mutableStateOf<List<Tip>?>(null)
        private set

    /** Humor conforme a situação do mês: preocupado se há alerta, feliz se está tudo bem. */
    var mood by mutableStateOf(Mood.Normal)
        private set

    /** Conquistas valendo pela última foto do mês (para a tela de Conquistas e o Perfil). */
    var achievements by mutableStateOf<Set<Achievement>>(emptySet())
        private set

    private var snapshot: FinanceSnapshot? = null

    /**
     * Chamado quando a Home carrega os dados do mês. Uma coisa por vez, nesta ordem:
     * boas-vindas → conquistas novas → resumo do mês → apresentação do mês → balão de dica.
     */
    fun onMonthLoaded(month: FinanceSnapshot, firstName: String) {
        snapshot = month
        val unlocked = PerdidinhoBrain.unlockedAchievements(month)
        achievements = unlocked
        val tips = PerdidinhoBrain.monthTips(month)
        mood = when (tips.firstOrNull()?.level) {
            TipLevel.Alert -> Mood.Worried
            TipLevel.Good -> Mood.Happy
            else -> Mood.Normal
        }
        if (!enabled || stage != null || bubble != null) return

        if (!store.welcomeSeen) {
            store.welcomeSeen = true
            // Quem acabou de chegar (ou trocou de conta) não ganha uma chuva de conquistas: as que
            // já valem hoje ficam marcadas como comemoradas, em silêncio.
            store.celebratedAchievements = store.celebratedAchievements + unlocked
            stage = PerdidinhoBrain.welcomeStage(firstName)
            return
        }
        val fresh = newAchievements(unlocked, store.celebratedAchievements)
        PerdidinhoBrain.achievementStage(fresh)?.let { candidate ->
            store.celebratedAchievements = store.celebratedAchievements + fresh
            stage = candidate
            return
        }
        PerdidinhoBrain.monthSummaryStage(month)?.let { candidate ->
            // O id já traz o mês (ex.: "resumo-mes:2026-11"): aparece uma vez só.
            if (!store.stageShown(candidate.id)) {
                store.markStageShown(candidate.id)
                stage = candidate
                return
            }
        }
        PerdidinhoBrain.monthStage(month)?.let { candidate ->
            // Uma vez por mês para cada tipo de apresentação.
            val key = "${candidate.id}:${month.today.year}-${month.today.monthValue}"
            if (!store.stageShown(key)) {
                store.markStageShown(key)
                stage = candidate
                return
            }
        }
        tips.firstOrNull { !store.shownToday(it.id, month.today) }?.let { tip ->
            store.markShown(tip.id, month.today)
            bubble = tip
        }
    }

    /** Reação logo depois de salvar uma despesa (compara com o mês antes dela). */
    fun onExpenseSaved(categoryCode: String, amount: BigDecimal, date: LocalDate) {
        val before = snapshot ?: return
        if (!enabled) return
        stage = null
        bubble = PerdidinhoBrain.afterExpense(before, categoryCode, amount, date)
    }

    /** Reação a um aporte: comemora com confete se a meta foi atingida. */
    fun onContribution(goal: GoalStatus, amount: BigDecimal) {
        if (!enabled) return
        val (tip, bigStage) = PerdidinhoBrain.afterContribution(goal, amount)
        if (bigStage != null) stage = bigStage else bubble = tip
    }

    /**
     * Tocou no mascote: dicas do mês que combinam com a tela (na Home, todas) + dicas de como
     * usar a tela.
     */
    fun openTips(screen: PerdidinhoScreen) {
        val month = snapshot?.let { PerdidinhoBrain.screenMonthTips(it, screen) }.orEmpty()
        bubble = null
        sheetTips = month + PerdidinhoBrain.screenTips(screen)
    }

    /**
     * A pessoa abriu Gastos, Objetivos ou Simular: se houver uma dica do mês que combina com a
     * tela e ainda não apareceu hoje NESTA tela, mostra no balão. (A Home fala pelo onMonthLoaded.)
     */
    fun onScreenShown(screen: PerdidinhoScreen) {
        if (screen !in SCREENS_WITH_BUBBLE) return
        val month = snapshot ?: return
        if (!enabled || stage != null || bubble != null || sheetTips != null) return
        // Chave por tela: a mesma dica pode aparecer na Home e, uma vez, em Gastos no mesmo dia.
        val tip = PerdidinhoBrain.screenMonthTips(month, screen)
            .firstOrNull { !store.shownToday(screenKey(screen, it), month.today) } ?: return
        store.markShown(screenKey(screen, tip), month.today)
        bubble = tip
    }

    private fun screenKey(screen: PerdidinhoScreen, tip: Tip) = "tela-${screen.name.lowercase()}:${tip.id}"

    fun closeTips() {
        sheetTips = null
    }

    fun dismissBubble() {
        bubble = null
    }

    fun dismissStage() {
        stage = null
    }

    fun changeEnabled(value: Boolean) {
        store.enabled = value
        enabled = value
        if (!value) {
            bubble = null
            sheetTips = null
            stage = null
        }
    }

    /** Troca de conta: a próxima pessoa começa do zero (boas-vindas de novo). */
    fun resetForNewAccount() {
        store.resetForNewAccount()
        snapshot = null
        bubble = null
        stage = null
        sheetTips = null
        mood = Mood.Normal
        achievements = emptySet()
    }

    private companion object {
        /** Telas (além da Home) em que o Perdidinho puxa assunto sozinho ao abrir. */
        val SCREENS_WITH_BUBBLE = setOf(PerdidinhoScreen.Expenses, PerdidinhoScreen.Goals, PerdidinhoScreen.Simulate)
    }
}
