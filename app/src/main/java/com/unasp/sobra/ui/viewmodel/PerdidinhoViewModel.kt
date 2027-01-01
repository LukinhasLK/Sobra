package com.unasp.sobra.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unasp.sobra.data.ContributionType
import com.unasp.sobra.data.Graph
import com.unasp.sobra.domain.Bill
import com.unasp.sobra.perdidinho.Achievement
import com.unasp.sobra.perdidinho.Answer
import com.unasp.sobra.perdidinho.Challenge
import com.unasp.sobra.perdidinho.ChallengeProgress
import com.unasp.sobra.perdidinho.ChallengeStatus
import com.unasp.sobra.perdidinho.ContributionLog
import com.unasp.sobra.perdidinho.FinanceSnapshot
import com.unasp.sobra.perdidinho.GoalStatus
import com.unasp.sobra.perdidinho.Mood
import com.unasp.sobra.perdidinho.PerdidinhoBrain
import com.unasp.sobra.perdidinho.PerdidinhoChallenges
import com.unasp.sobra.perdidinho.PerdidinhoLevels
import com.unasp.sobra.perdidinho.PerdidinhoQuestions
import com.unasp.sobra.perdidinho.PerdidinhoReactions
import com.unasp.sobra.perdidinho.PerdidinhoRoundUp
import com.unasp.sobra.perdidinho.PerdidinhoScreen
import com.unasp.sobra.perdidinho.PerdidinhoVoice
import com.unasp.sobra.perdidinho.Persona
import com.unasp.sobra.perdidinho.Question
import com.unasp.sobra.perdidinho.SaverLevel
import com.unasp.sobra.perdidinho.Stage
import com.unasp.sobra.perdidinho.Tip
import com.unasp.sobra.perdidinho.TipLevel
import com.unasp.sobra.perdidinho.newAchievements
import com.unasp.sobra.ui.perdidinho.PerdidinhoLook
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.launch

/**
 * Tudo o que a "central" do Perdidinho (a folha que abre ao tocar nele) mostra além das dicas.
 * Um objeto imutável só: a tela recebe pronto e não faz conta nenhuma.
 */
data class PerdidinhoHub(
    /** Nível de poupador; null enquanto a Home não carregou. */
    val level: SaverLevel? = null,
    /** Desafio aceito (pode já ter terminado: aí [progress] diz se venceu ou perdeu). */
    val challenge: Challenge? = null,
    val progress: ChallengeProgress? = null,
    /** Dias que faltam depois de hoje (0 = último dia). */
    val daysLeft: Int = 0,
    /** Desafios para escolher (quando não há um valendo). */
    val offers: List<Challenge> = emptyList(),
    /** Última pergunta feita e a resposta. */
    val question: Question? = null,
    val answer: Answer? = null,
    /** false enquanto não há foto do mês (sem ela não dá para responder nem sugerir desafio). */
    val ready: Boolean = false,
)

/**
 * Decide QUANDO o Perdidinho fala (o QUE ele fala vem do PerdidinhoBrain).
 * Fica no escopo do app (criado no NavHost): o mascote é o mesmo em todas as telas.
 *
 * Regras para não incomodar:
 * - só uma coisa por vez (balão OU apresentação grande);
 * - a mesma fala aparece no máximo uma vez por dia; apresentações grandes, uma vez por mês;
 * - cada conquista ganha festa uma vez só (quem acabou de chegar não recebe todas de uma vez);
 * - desligado no Perfil, ele não aparece.
 *
 * A personalidade escolhida (Perfil → Aparência) entra aqui: tudo o que o PerdidinhoBrain monta
 * passa por [PerdidinhoVoice] antes de aparecer, e quem não puxa conversa (Zen) só interrompe
 * com alertas e avisos ([Persona.mayInterrupt]).
 */
class PerdidinhoViewModel : ViewModel() {
    private val store = Graph.perdidinho

    init {
        // Liga a aparência (fantasia e personalidade) ao armazenamento para o app todo.
        PerdidinhoLook.attach(store)
    }

    private val persona: Persona get() = PerdidinhoLook.persona

    // ---- Voz da personalidade (o Brain fala "neutro"; aqui ganha o jeito escolhido) ----
    private fun voice(tip: Tip): Tip = PerdidinhoVoice.tip(tip, persona, LocalDate.now().dayOfYear)

    private fun voice(tips: List<Tip>): List<Tip> = PerdidinhoVoice.tips(tips, persona, LocalDate.now().dayOfYear)

    private fun voice(stage: Stage, firstName: String = ""): Stage =
        PerdidinhoVoice.stage(stage, persona, LocalTime.now().hour, firstName, LocalDate.now().dayOfYear)

    /**
     * Frase do Perdidinho para a tela "Resumo do mês", com a personalidade escolhida. Não mexe no
     * balão nem na apresentação (a tela mostra a frase por conta própria), e vale mesmo com o
     * Perdidinho desligado no Perfil: a tela é pedida pela pessoa. Lê a personalidade dentro da
     * composição, então trocar de personalidade redesenha a frase.
     */
    fun summaryVoice(tip: Tip): Tip = voice(tip)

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

    /** Nível, desafio e resposta para a folha do Perdidinho. */
    var hub by mutableStateOf(PerdidinhoHub())
        private set

    /**
     * Muda (soma 1) quando o Perdidinho grava algo que a Home mostra (o troquinho): a Home observa
     * este número e recarrega. Parecido com um "listener" do Java, mas sem guardar callback.
     */
    var dataVersion by mutableIntStateOf(0)
        private set

    /** Troquinho sendo gravado: ignora toques repetidos no botão. */
    private var quickSaving = false

    private var snapshot: FinanceSnapshot? = null

    /**
     * Chamado quando a Home carrega os dados do mês. Uma coisa por vez, nesta ordem:
     * boas-vindas → conquistas novas → fim do desafio → subiu de nível → resumo do mês →
     * apresentação do mês → balão de dica.
     */
    fun onMonthLoaded(month: FinanceSnapshot, firstName: String) {
        snapshot = month
        val level = PerdidinhoLevels.saverLevel(month)
        // Primeira vez (ou conta nova): só anota o nível, sem festa por algo que já existia.
        // Se o nível caiu (objetivo apagado), também só anota: a festa fica para quando subir.
        val storedLevel = store.saverLevel
        if (storedLevel == null || level.number < storedLevel) store.saverLevel = level.number
        refreshHub()
        val unlocked = PerdidinhoBrain.unlockedAchievements(month)
        achievements = unlocked
        val tips = PerdidinhoBrain.monthTips(month)
        mood = when (tips.firstOrNull()?.level) {
            TipLevel.Alert -> Mood.Worried
            TipLevel.Good -> Mood.Happy
            else -> Mood.Normal
        }
        if (!enabled || stage != null) return

        if (!store.welcomeSeen) {
            store.welcomeSeen = true
            // Quem acabou de chegar (ou trocou de conta) não ganha uma chuva de conquistas: as que
            // já valem hoje ficam marcadas como comemoradas, em silêncio.
            store.celebratedAchievements = store.celebratedAchievements + unlocked
            stage = voice(PerdidinhoBrain.welcomeStage(firstName), firstName)
            return
        }
        val fresh = newAchievements(unlocked, store.celebratedAchievements)
        PerdidinhoBrain.achievementStage(fresh)?.let { candidate ->
            store.celebratedAchievements = store.celebratedAchievements + fresh
            // A conquista passa na frente de um balão aberto (ex.: o "Anotado!" logo depois do primeiro
            // gasto): antes ela esperava o balão sumir e só aparecia numa visita à Home bem mais tarde.
            bubble = null
            stage = voice(candidate)
            return
        }
        // Daqui para baixo nada interrompe um balão que já está na tela.
        if (bubble != null) return
        challengeEndStage()?.let { candidate ->
            stage = voice(candidate)
            return
        }
        val previousLevel = store.saverLevel ?: level.number
        PerdidinhoLevels.levelUpStage(previousLevel, level)?.let { candidate ->
            store.saverLevel = level.number
            // O id é o número do nível: subir, cair e subir de novo não repete a festa.
            if (!store.stageShown(candidate.id)) {
                store.markStageShown(candidate.id)
                stage = voice(candidate)
                return
            }
        }
        PerdidinhoBrain.monthSummaryStage(month)?.let { candidate ->
            // O id já traz o mês (ex.: "resumo-mes:2026-11"): aparece uma vez só.
            if (!store.stageShown(candidate.id)) {
                store.markStageShown(candidate.id)
                stage = voice(candidate)
                return
            }
        }
        PerdidinhoBrain.monthStage(month)?.let { candidate ->
            // Uma vez por mês para cada tipo de apresentação.
            val key = "${candidate.id}:${month.today.year}-${month.today.monthValue}"
            if (!store.stageShown(key)) {
                store.markStageShown(key)
                stage = voice(candidate)
                return
            }
        }
        // Quem não puxa conversa (Zen) só interrompe com alerta/atenção; o resto fica na central.
        // No máximo UMA fala sozinha por dia na Home: depois de fechada, não volta com outro texto.
        if (store.shownToday(autoKey(PerdidinhoScreen.Home), month.today)) return
        tips.firstOrNull { persona.mayInterrupt(it) && !store.shownToday(it.id, month.today) }?.let { tip ->
            store.markShown(tip.id, month.today)
            store.markShown(autoKey(PerdidinhoScreen.Home), month.today)
            bubble = voice(tip)
        }
    }

    /**
     * Desafio que terminou (venceu ou perdeu): a apresentação aparece uma vez e o desafio sai,
     * para a folha voltar a oferecer novos.
     */
    private fun challengeEndStage(): Stage? {
        val challenge = store.challenge ?: return null
        val progress = hub.progress ?: return null
        if (progress.status == ChallengeStatus.Running) return null
        val candidate = PerdidinhoChallenges.challengeStage(challenge, progress)
        store.challenge = null
        refreshHub()
        if (candidate == null || store.stageShown(candidate.id)) return null
        store.markStageShown(candidate.id)
        return candidate
    }

    /**
     * Reação logo depois de salvar uma despesa (compara com o mês antes dela). Alerta e atenção
     * têm prioridade; sem eles, se der, o Perdidinho oferece guardar o troquinho.
     */
    fun onExpenseSaved(categoryCode: String, amount: BigDecimal, date: LocalDate) {
        val before = snapshot ?: return
        if (!enabled) return
        stage = null
        val tip = PerdidinhoBrain.afterExpense(before, categoryCode, amount, date)
        val warning = tip.level == TipLevel.Alert || tip.level == TipLevel.Warning
        val roundUp = if (warning) null else PerdidinhoRoundUp.roundUpTip(before, amount)
        bubble = if (roundUp != null && !store.stageShown(ROUND_UP_KEY + roundUp.id)) {
            store.markStageShown(ROUND_UP_KEY + roundUp.id) // a mesma oferta não volta
            voice(roundUp)
        } else {
            voice(tip)
        }
    }

    /**
     * Reação a um aporte: comemora com confete se a meta foi atingida. O aporte é anotado mesmo
     * com o Perdidinho desligado, para o desafio da semana contar certo quando ele voltar.
     */
    fun onContribution(goal: GoalStatus, amount: BigDecimal, date: LocalDate = LocalDate.now()) {
        logContribution(ContributionLog(goal.id, date, amount))
        if (!enabled) return
        val (tip, bigStage) = PerdidinhoBrain.afterContribution(goal, amount)
        if (bigStage != null) stage = voice(bigStage) else bubble = tip?.let { voice(it) }
    }

    /**
     * Botão "Guardar R$ X" do troquinho: grava um aporte Extra na hora, sem abrir outra tela.
     * Roda numa corrotina (fora da thread principal, como os outros ViewModels) e ignora toques
     * repetidos enquanto grava.
     */
    fun quickSave(goalId: Long, amount: BigDecimal) {
        if (quickSaving) return
        quickSaving = true
        bubble = null
        viewModelScope.launch {
            val today = LocalDate.now()
            val message = runSubmit { Graph.goals.addContribution(goalId, ContributionType.Extra, amount, today) }
            if (message != null) {
                quickSaving = false
                if (enabled) bubble = PerdidinhoRoundUp.quickSaveFailed()
                return@launch
            }
            logContribution(ContributionLog(goalId, today, amount))
            // Objetivo atualizado pelo servidor; se a busca falhar, soma o aporte na foto que já temos.
            val goal = optional { Graph.goals.detail(goalId).goal }
                ?.let { GoalStatus(it.id, it.name, it.current, it.target) }
                ?: snapshot?.goals?.firstOrNull { it.id == goalId }?.let { it.copy(current = it.current + amount) }
            quickSaving = false
            dataVersion++ // a Home recarrega (e o onMonthLoaded recalcula nível e desafio)
            if (!enabled || goal == null) return@launch
            val (_, bigStage) = PerdidinhoBrain.afterContribution(goal, amount)
            if (bigStage != null) stage = voice(bigStage) else bubble = voice(PerdidinhoRoundUp.afterQuickSave(goal, amount))
        }
    }

    // ---- Reações a contas, objetivos e cartão ----
    // Confirmações de uma ação da pessoa (criar, pagar, trocar) aparecem sempre, como as de despesa
    // e aporte. O que ninguém pediu (contas atrasadas) respeita a personalidade e o "uma vez por dia".

    /** Conta nova: confirma e diz quando vence. */
    fun onBillCreated(description: String, dueDay: Int, today: LocalDate = LocalDate.now()) {
        if (!enabled) return
        stage = null
        bubble = voice(PerdidinhoReactions.billCreated(description, dueDay, today))
    }

    /**
     * Conta marcada como paga. [monthBills] é a lista de ANTES do toque: se esta era a última aberta,
     * vem a comemoração grande (uma vez por mês); senão, um balão leve.
     */
    fun onBillPaid(paid: Bill, monthBills: List<Bill>, month: YearMonth) {
        if (!enabled) return
        stage = null
        if (PerdidinhoReactions.completesMonth(paid, monthBills)) {
            val candidate = PerdidinhoReactions.allBillsPaidStage(month, paid, monthBills)
            if (!store.stageShown(candidate.id)) {
                store.markStageShown(candidate.id)
                bubble = null
                stage = voice(candidate)
                return
            }
        }
        bubble = voice(PerdidinhoReactions.billPaid(paid, monthBills))
    }

    /** Lista de contas aberta: se há atrasadas, avisa (uma vez por dia; quem não puxa conversa só se for aviso). */
    fun onBillsShown(bills: List<Bill>, today: LocalDate = LocalDate.now()) {
        if (!enabled || stage != null || bubble != null || sheetTips != null) return
        val tip = PerdidinhoReactions.overdueBillsTip(bills) ?: return
        if (!persona.mayInterrupt(tip) || store.shownToday(tip.id, today)) return
        store.markShown(tip.id, today)
        bubble = voice(tip)
    }

    /** Objetivo novo: confirma e mostra quanto guardar por mês. */
    fun onGoalCreated(name: String, target: BigDecimal, months: Int) {
        if (!enabled) return
        stage = null
        bubble = voice(PerdidinhoReactions.goalCreated(name, target, months))
    }

    /** Trocou o cartão atual no Cartão ideal: elogia ou sugere o melhor para a renda. */
    fun onCardChanged(cardId: String, income: BigDecimal) {
        if (!enabled) return
        val tip = PerdidinhoReactions.cardChanged(cardId, income) ?: return
        bubble = voice(tip)
    }

    private fun logContribution(log: ContributionLog) {
        store.addContribution(log)
        refreshHub()
    }

    // ---- Folha do Perdidinho: perguntas e desafios ----

    /** Pergunta pronta; [amount] só vale para "Posso gastar R$ ...?". */
    fun ask(question: Question, amount: BigDecimal? = null) {
        val month = snapshot ?: return
        hub = hub.copy(question = question, answer = PerdidinhoQuestions.answer(month, question, amount))
    }

    fun acceptChallenge(challenge: Challenge) {
        store.challenge = challenge
        refreshHub()
    }

    /** Desistir (a folha já pediu confirmação). Sem festa nem bronca: só volta às ofertas. */
    fun giveUpChallenge() {
        store.challenge = null
        refreshHub()
    }

    /** Recalcula nível, desafio e ofertas a partir da foto do mês e do que está guardado. */
    private fun refreshHub(today: LocalDate = LocalDate.now()) {
        val month = snapshot
        if (month == null) {
            hub = PerdidinhoHub()
            return
        }
        val challenge = store.challenge
        val progress = challenge?.let {
            // As despesas da foto são só do mês atual: um desafio que começou no mês passado
            // não enxerga os gastos de lá (fica a favor da pessoa).
            PerdidinhoChallenges.challengeProgress(it, month.expenses, store.contributions, today)
        }
        val running = progress?.status == ChallengeStatus.Running
        hub = hub.copy(
            level = PerdidinhoLevels.saverLevel(month),
            challenge = challenge,
            progress = progress,
            daysLeft = challenge?.let { ChronoUnit.DAYS.between(today, it.end).toInt().coerceAtLeast(0) } ?: 0,
            offers = if (running) emptyList() else PerdidinhoChallenges.suggestChallenges(month, today),
            ready = true,
        )
    }

    /**
     * Tocou no mascote: dicas do mês que combinam com a tela (na Home, todas) + dicas de como
     * usar a tela.
     */
    fun openTips(screen: PerdidinhoScreen) {
        val month = snapshot?.let { PerdidinhoBrain.screenMonthTips(it, screen) }.orEmpty()
        bubble = null
        // Cada vez que abre, começa sem resposta antiga e com o desafio em dia.
        hub = hub.copy(question = null, answer = null)
        refreshHub()
        sheetTips = voice(month) + PerdidinhoBrain.screenTips(screen)
    }

    /**
     * A pessoa abriu Gastos, Objetivos ou Simular: se houver uma dica do mês que combina com a
     * tela e ainda não apareceu hoje NESTA tela, mostra no balão. (A Home fala pelo onMonthLoaded.)
     */
    fun onScreenShown(screen: PerdidinhoScreen) {
        if (screen !in SCREENS_WITH_BUBBLE) return
        val month = snapshot ?: return
        if (!enabled || stage != null || bubble != null || sheetTips != null) return
        // Uma fala sozinha por tela e por dia: fechou, não volta (nem com outro texto) até amanhã.
        if (store.shownToday(autoKey(screen), month.today)) return
        // Chave por tela: a mesma dica pode aparecer na Home e, uma vez, em Gastos no mesmo dia.
        val tip = PerdidinhoBrain.screenMonthTips(month, screen)
            .firstOrNull { persona.mayInterrupt(it) && !store.shownToday(screenKey(screen, it), month.today) } ?: return
        store.markShown(screenKey(screen, tip), month.today)
        store.markShown(autoKey(screen), month.today)
        bubble = voice(tip)
    }

    /** Marca "já falei sozinho nesta tela hoje". */
    private fun autoKey(screen: PerdidinhoScreen) = "auto:${screen.name.lowercase()}"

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
        hub = PerdidinhoHub()
    }

    private companion object {
        /** Prefixo da marca "troquinho já oferecido" (reaproveita a memória das apresentações). */
        const val ROUND_UP_KEY = "oferta:"

        /** Telas (além da Home) em que o Perdidinho puxa assunto sozinho ao abrir. */
        val SCREENS_WITH_BUBBLE = setOf(PerdidinhoScreen.Expenses, PerdidinhoScreen.Goals, PerdidinhoScreen.Simulate)
    }
}
