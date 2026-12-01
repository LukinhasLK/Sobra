package com.unasp.sobra.perdidinho

import java.time.YearMonth

// Regrinhas puras (sem Android) usadas pelo PerdidinhoViewModel e pela Home, separadas aqui
// para poderem ser testadas com JUnit comum.

/** Quantos meses fechados a Home busca para o histórico (conquistas de vários meses). */
const val HISTORY_MONTHS = 3

/**
 * Os meses fechados antes de [current], do mais recente para o mais antigo.
 * Ex.: dezembro/2026 -> [novembro, outubro, setembro].
 */
fun historyMonths(current: YearMonth, count: Int = HISTORY_MONTHS): List<YearMonth> =
    (1..count).map { current.minusMonths(it.toLong()) }

/**
 * Conquistas valendo agora que ainda não ganharam festa, na ordem do enum
 * (a mesma ordem que o [PerdidinhoBrain.achievementStage] usa).
 */
fun newAchievements(unlocked: Set<Achievement>, celebrated: Set<Achievement>): List<Achievement> =
    (unlocked - celebrated).sortedBy { it.ordinal }
