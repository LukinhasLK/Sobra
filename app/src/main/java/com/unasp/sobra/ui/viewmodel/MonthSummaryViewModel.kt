package com.unasp.sobra.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unasp.sobra.data.Graph
import com.unasp.sobra.ui.screens.summary.MonthReport
import com.unasp.sobra.ui.screens.summary.selectableMonths
import com.unasp.sobra.ui.screens.summary.summary
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Tela "Resumo do mês": carregando = [Load.Loading], erro = [Load.Error], pronta = [Load.Success]. */
class MonthSummaryViewModel : ViewModel() {
    /** Meses que o seletor oferece (do mais recente ao mais antigo). */
    val months: List<YearMonth> = selectableMonths(LocalDate.now())

    /** Mês mostrado agora; null até a tela abrir. */
    var month by mutableStateOf<YearMonth?>(null)
        private set

    var state by mutableStateOf<Load<MonthReport>>(Load.Loading)
        private set

    private var job: Job? = null

    /**
     * Abre a tela num mês (vindo da rota; null = o mês passado). Valor fora do seletor (ex.: o mês
     * atual, que ainda não fechou) cai no mês passado. Repetir o mesmo mês não busca de novo.
     */
    fun open(requested: YearMonth?) {
        val target = requested?.takeIf { it in months } ?: months.first()
        if (target == month && state !is Load.Error) return
        select(target)
    }

    /** Trocou o mês no seletor. A busca anterior é cancelada para uma resposta lenta não sobrescrever a nova. */
    fun select(target: YearMonth) {
        month = target
        load(target)
    }

    /** "Tentar novamente" da tela de erro. */
    fun retry() {
        month?.let(::load)
    }

    private fun load(target: YearMonth) {
        job?.cancel()
        state = Load.Loading
        job = viewModelScope.launch { state = loadResult { Graph.summary.load(target) } }
    }
}
