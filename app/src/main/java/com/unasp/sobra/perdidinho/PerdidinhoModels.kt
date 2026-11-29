package com.unasp.sobra.perdidinho

import java.math.BigDecimal
import java.time.LocalDate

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
)

/** Telas onde o Perdidinho tem dicas fixas (ao tocar nele). */
enum class PerdidinhoScreen { Home, Expenses, NewExpense, Goals, GoalDetail, Simulate, Profile }
