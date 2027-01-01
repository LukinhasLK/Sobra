package com.unasp.sobra.perdidinho

import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

// Contrato do Perdidinho, o mascote guia do Sobra.
// Este arquivo é Kotlin puro (sem Android/Compose) para o "cérebro" (PerdidinhoBrain) poder ser
// testado com JUnit comum. A parte visual fica em ui/perdidinho.

/** Foto da situação financeira do mês que o Perdidinho analisa. Montada a partir da API. */
data class FinanceSnapshot(
    val today: LocalDate,
    /** Renda do mês; ZERO quando a pessoa ainda não informou. */
    val income: BigDecimal,
    /** Uma linha por categoria que tem gasto e/ou estimativa no mês. */
    val categories: List<CategoryStatus>,
    val goals: List<GoalStatus>,
    /** Resumo do mês anterior (para comparar); null se não houver ou se a busca falhar. */
    val previousMonth: MonthSummary? = null,
    /** Despesas do mês atual, uma por linha (para achar maiores gastos e gastos repetidos). */
    val expenses: List<ExpenseItem> = emptyList(),
    /** Simulações salvas, da mais recente para a mais antiga. */
    val savedSimulations: List<SimulationItem> = emptyList(),
    /**
     * Meses fechados antes do atual, do mais recente para o mais antigo (até 3), para as
     * conquistas de vários meses. Quando os dois existem, history[0] é o mesmo mês de [previousMonth].
     */
    val history: List<MonthSummary> = emptyList(),
    /** Cartão melhor que o atual para a renda (tela Cartão ideal); null se não houver ou se a pessoa não disse o cartão. */
    val cardHint: CardHint? = null,
    /**
     * Previsão de quanto sobra no fim do mês (back end, `previsao.sobra_prevista`); negativo = vai
     * faltar. null quando não há previsão estável (começo do mês) ou a busca falhou.
     */
    val forecastLeft: BigDecimal? = null,
)

/** Resumo do melhor cartão que a pessoa poderia ter, comparado com o que ela usa hoje. */
data class CardHint(
    /** Nome do cartão atual; null quando a pessoa disse "outro" ou "nenhum". */
    val currentName: String?,
    val bestName: String,
    /** Pontos por dólar a mais que o atual (ou o total, quando não há cartão atual conhecido). */
    val extraPoints: Double,
)

/** Renda e total gasto de um mês fechado. */
data class MonthSummary(
    val month: YearMonth,
    /** ZERO quando a pessoa não tinha renda informada naquele mês. */
    val income: BigDecimal,
    val spent: BigDecimal,
)

/** Uma despesa do mês. */
data class ExpenseItem(
    val description: String,
    val categoryCode: String,
    val categoryName: String,
    val date: LocalDate,
    val amount: BigDecimal,
)

/** Uma simulação salva (valor inicial + aporte mensal por N meses = resultado). */
data class SimulationItem(
    val id: Long,
    val initial: BigDecimal,
    val monthly: BigDecimal,
    val months: Int,
    val result: BigDecimal,
)

/** Gasto de uma categoria no mês comparado com a estimativa da configuração inicial. */
data class CategoryStatus(
    /** Código da API: MORADIA, ALIMENTACAO, TRANSPORTE, SAUDE, EDUCACAO, LAZER, OUTROS. */
    val code: String,
    /** Nome para mostrar ("Alimentação"), vindo da API. */
    val name: String,
    val spent: BigDecimal,
    /** Valor estimado por mês; null (ou zero) quando a categoria está sem valor (inativa). */
    val estimate: BigDecimal?,
)

data class GoalStatus(
    val id: Long,
    val name: String,
    val current: BigDecimal,
    val target: BigDecimal,
    /** Aporte mensal planejado (meta ÷ prazo, calculado pela API); null se desconhecido. */
    val monthlyContribution: BigDecimal? = null,
    /** Mês previsto de conclusão no ritmo planejado (API); null se desconhecido ou já concluído. */
    val forecast: YearMonth? = null,
)

/** Humor do desenho: olhos normais, olhos de alegria (arco) ou preocupados. */
enum class Mood { Normal, Happy, Worried }

/** Quão importante é a fala; define a ordem e o ícone/cor de destaque do balão. */
enum class TipLevel { Alert, Warning, Info, Good }

/** O que o botão do balão faz (a navegação decide para qual tela ir). */
sealed interface PerdidinhoAction {
    data object AddExpense : PerdidinhoAction
    data object OpenExpenses : PerdidinhoAction
    data object OpenGoals : PerdidinhoAction
    data object NewGoal : PerdidinhoAction
    data class OpenGoal(val goalId: Long) : PerdidinhoAction
    data object OpenSimulate : PerdidinhoAction
    data object OpenIncome : PerdidinhoAction
    data object OpenCardAdvisor : PerdidinhoAction

    /** Abre a tela "Resumo do mês" do mês [month] (um mês já fechado). */
    data class OpenMonthSummary(val month: YearMonth) : PerdidinhoAction

    /**
     * Guarda [amount] em [goalId] na hora, como aporte Extra, sem abrir outra tela (é o
     * "troquinho"). O toque no botão, que já mostra o valor, é a confirmação.
     */
    data class QuickSave(val goalId: Long, val amount: BigDecimal) : PerdidinhoAction
}

/** A tela que o botão abre, quando ela tem dicas próprias (null = abre algo que não é uma dessas telas). */
fun PerdidinhoAction.opensScreen(): PerdidinhoScreen? = when (this) {
    PerdidinhoAction.AddExpense -> PerdidinhoScreen.NewExpense
    PerdidinhoAction.OpenExpenses -> PerdidinhoScreen.Expenses
    PerdidinhoAction.OpenGoals -> PerdidinhoScreen.Goals
    PerdidinhoAction.NewGoal -> PerdidinhoScreen.NewGoal
    PerdidinhoAction.OpenSimulate -> PerdidinhoScreen.Simulate
    PerdidinhoAction.OpenCardAdvisor -> PerdidinhoScreen.CardAdvisor
    else -> null
}

/** Uma fala do Perdidinho num balão pequeno. */
data class Tip(
    /** Identificador estável (ex.: "categoria-acima:ALIMENTACAO"), usado para não repetir no mesmo dia. */
    val id: String,
    val level: TipLevel,
    val title: String,
    val text: String,
    val mood: Mood = Mood.Normal,
    val actionLabel: String? = null,
    val action: PerdidinhoAction? = null,
)

/** Esconde o botão da fala quando ele levaria para a tela em que a pessoa já está. */
fun Tip.withoutActionOn(screen: PerdidinhoScreen?): Tip =
    if (screen != null && action?.opensScreen() == screen) copy(actionLabel = null, action = null) else this

/** Tom da apresentação grande: com confete (foi bem) ou calma (incentivo). */
enum class StageTone { Great, Calm }

/** Uma página da apresentação grande. */
data class StageLine(val title: String, val text: String)

/** Apresentação grande no meio da tela (boas-vindas, meta atingida, mês estourado...). */
data class Stage(
    val id: String,
    val tone: StageTone,
    val lines: List<StageLine>,
    val mood: Mood = if (tone == StageTone.Great) Mood.Happy else Mood.Normal,
    val confirmLabel: String = "Valeu!",
    /** Botão extra da última página (ex.: "Ver o resumo"); null = só o [confirmLabel], que fecha. */
    val actionLabel: String? = null,
    /** O que o botão [actionLabel] abre; a fala em si não muda, só ganha o caminho para a tela. */
    val action: PerdidinhoAction? = null,
)

/** Telas onde o Perdidinho tem dicas fixas (ao tocar nele). */
enum class PerdidinhoScreen {
    Home, Expenses, NewExpense, Goals, GoalDetail, Simulate, Profile,

    /** Formulário de novo objetivo. */
    NewGoal,

    /** Lista das contas do mês. */
    Bills,

    /** Formulário de nova conta. */
    NewBill,

    /** Formulário de editar conta. */
    EditBill,

    /** Tela "Cartão ideal". */
    CardAdvisor,
}

/**
 * Conquistas que o Perdidinho comemora. O cérebro só diz quais estão valendo pela foto do mês
 * ([PerdidinhoBrain.unlockedAchievements]); o app guarda quais já foram comemoradas.
 */
enum class Achievement(val title: String, val description: String) {
    FirstExpense("Primeiro gasto anotado", "Você anotou seu primeiro gasto. É assim que tudo começa!"),
    FirstGoal("Primeiro objetivo", "Você criou seu primeiro objetivo. Agora o que sobra tem destino."),
    FirstContribution("Primeiro aporte", "Você guardou dinheiro num objetivo pela primeira vez."),
    GoalCompleted("Meta atingida", "Você chegou ao valor de um objetivo. Que orgulho!"),
    MonthInGreen("Mês no azul", "Você fechou um mês gastando menos do que ganhou."),
    ThreeMonthsInGreen("Três meses no azul", "Três meses seguidos sem passar da renda. Que constância!"),
    FirstSimulation("Primeira simulação salva", "Você salvou sua primeira simulação. Planejar já é meio caminho."),
    SavedOneIncome("Uma renda guardada", "Seus objetivos já somam uma renda inteira do mês."),
}
