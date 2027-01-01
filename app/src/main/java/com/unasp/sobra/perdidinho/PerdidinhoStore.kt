package com.unasp.sobra.perdidinho

import android.content.Context
import java.math.BigDecimal
import java.time.LocalDate

/**
 * O que o Perdidinho precisa lembrar entre uma abertura e outra do app (SharedPreferences):
 * se a pessoa o desligou, se já viu as boas-vindas e quais falas já apareceram hoje, para ele
 * não repetir a mesma coisa toda vez que a Home abre, e quais conquistas já foram comemoradas.
 * Também guarda o desafio aceito, os aportes feitos pelo app e o último nível de poupador.
 */
class PerdidinhoStore(context: Context) {
    private val prefs = context.getSharedPreferences("perdidinho", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_ENABLED, value).apply()

    /**
     * Fantasia escolhida: id do catálogo ou [PerdidinhoSkins.AUTO]. Valor guardado inválido (ex.: uma
     * fantasia que saiu numa atualização) volta ao Clássico. É preferência do aparelho: não é apagada
     * ao trocar de conta.
     */
    var skinChoice: String
        get() = prefs.getString(KEY_SKIN, null)?.takeIf { PerdidinhoSkins.isValidChoice(it) } ?: PerdidinhoSkins.DEFAULT
        set(value) = prefs.edit().putString(KEY_SKIN, value).apply()

    /** Personalidade escolhida (o padrão é a de sempre, [Persona.Calmo]). */
    var persona: Persona
        get() = Persona.fromId(prefs.getString(KEY_PERSONA, null))
        set(value) = prefs.edit().putString(KEY_PERSONA, value.id).apply()

    var welcomeSeen: Boolean
        get() = prefs.getBoolean(KEY_WELCOME, false)
        set(value) = prefs.edit().putBoolean(KEY_WELCOME, value).apply()

    /** A fala `id` já apareceu hoje? */
    fun shownToday(id: String, today: LocalDate): Boolean = prefs.getString(KEY_TIP + id, null) == today.toString()

    fun markShown(id: String, today: LocalDate) = prefs.edit().putString(KEY_TIP + id, today.toString()).apply()

    /** Apresentações grandes aparecem uma vez só por id (ex.: "mes-estourado:2026-11"). */
    fun stageShown(id: String): Boolean = prefs.getBoolean(KEY_STAGE + id, false)

    fun markStageShown(id: String) = prefs.edit().putBoolean(KEY_STAGE + id, true).apply()

    /** A pessoa dispensou o card "Resumo de <mês> pronto" da Home? Uma vez dispensado, não volta. */
    fun summaryCardDismissed(month: java.time.YearMonth): Boolean = prefs.getBoolean(KEY_SUMMARY_CARD + month, false)

    fun dismissSummaryCard(month: java.time.YearMonth) = prefs.edit().putBoolean(KEY_SUMMARY_CARD + month, true).apply()

    /** Conquistas que já ganharam festa (confete), para não comemorar a mesma duas vezes. */
    var celebratedAchievements: Set<Achievement>
        // O conjunto devolvido pelo SharedPreferences não pode ser alterado; por isso a cópia.
        // valueOf ignora nomes antigos que não existem mais no enum (mapNotNull + runCatching).
        get() = prefs.getStringSet(KEY_ACHIEVEMENTS, emptySet()).orEmpty()
            .mapNotNull { name -> runCatching { Achievement.valueOf(name) }.getOrNull() }
            .toSet()
        set(value) = prefs.edit().putStringSet(KEY_ACHIEVEMENTS, value.map { it.name }.toSet()).apply()

    /**
     * Desafio aceito (null = nenhum). Cada campo numa chave própria (prefixo "desafio."): assim
     * título e descrição podem ter qualquer caractere, sem precisar de JSON.
     */
    var challenge: Challenge?
        get() = challengeFromFields { field -> prefs.getString(KEY_CHALLENGE + field, null) }
        set(value) {
            val edit = prefs.edit()
            CHALLENGE_FIELDS.forEach { edit.remove(KEY_CHALLENGE + it) }
            value?.let { challengeToFields(it).forEach { (field, text) -> edit.putString(KEY_CHALLENGE + field, text) } }
            edit.apply()
        }

    /** Aportes feitos pelo app (o desafio precisa da data de cada um). */
    val contributions: List<ContributionLog>
        get() = decodeContributions(prefs.getString(KEY_CONTRIBUTIONS, null).orEmpty())

    /** Anota um aporte e já descarta os antigos (mais de [CONTRIBUTION_KEEP_DAYS] dias). */
    fun addContribution(log: ContributionLog, today: LocalDate = LocalDate.now()) {
        val kept = pruneContributions(contributions + log, today)
        prefs.edit().putString(KEY_CONTRIBUTIONS, encodeContributions(kept)).apply()
    }

    /** Último nível de poupador visto; null = ainda não sabemos (primeira vez). */
    var saverLevel: Int?
        get() = prefs.getInt(KEY_LEVEL, 0).takeIf { it > 0 }
        set(value) = prefs.edit().putInt(KEY_LEVEL, value ?: 0).apply()

    /** Ao trocar de conta, a próxima pessoa ganha as boas-vindas e as falas de novo. */
    fun resetForNewAccount() {
        val keepEnabled = enabled
        val keepSkin = skinChoice
        val keepPersona = persona
        // clear() apaga tudo, inclusive desafio, aportes e nível; voltam só as preferências do
        // aparelho: ligado, fantasia e personalidade.
        prefs.edit().clear()
            .putBoolean(KEY_ENABLED, keepEnabled)
            .putString(KEY_SKIN, keepSkin)
            .putString(KEY_PERSONA, keepPersona.id)
            .apply()
    }

    private companion object {
        const val KEY_ENABLED = "ligado"
        const val KEY_SKIN = "fantasia"
        const val KEY_PERSONA = "personalidade"
        const val KEY_WELCOME = "boas-vindas-v1"
        const val KEY_TIP = "fala:"
        const val KEY_STAGE = "apresentacao:"
        const val KEY_SUMMARY_CARD = "resumo-card-dispensado:"
        const val KEY_ACHIEVEMENTS = "conquistas-comemoradas"
        const val KEY_CHALLENGE = "desafio."
        const val KEY_CONTRIBUTIONS = "aportes-app"
        const val KEY_LEVEL = "nivel-poupador"
    }
}

// ---- Conversões puras (sem Android), para poder testar com JUnit comum ----

/** Quantos dias de aportes guardar: o desafio dura 7; a folga cobre desafios antigos. */
internal const val CONTRIBUTION_KEEP_DAYS = 60L

private const val F_ID = "id"
private const val F_TYPE = "tipo"
private const val F_TITLE = "titulo"
private const val F_DESCRIPTION = "descricao"
private const val F_START = "inicio"
private const val F_END = "fim"
private const val F_CATEGORY = "categoria"
private const val F_TARGET = "alvo"

internal val CHALLENGE_FIELDS = listOf(F_ID, F_TYPE, F_TITLE, F_DESCRIPTION, F_START, F_END, F_CATEGORY, F_TARGET)

/** Desafio → campos de texto (a categoria só entra quando existe). */
internal fun challengeToFields(c: Challenge): Map<String, String> = buildMap {
    put(F_ID, c.id)
    put(F_TYPE, c.type.name)
    put(F_TITLE, c.title)
    put(F_DESCRIPTION, c.description)
    put(F_START, c.start.toString())
    put(F_END, c.end.toString())
    c.categoryCode?.let { put(F_CATEGORY, it) }
    put(F_TARGET, c.target.toPlainString())
}

/**
 * Campos → desafio. Devolve null se faltar algo ou se algum valor estiver estragado (ex.: um
 * tipo que não existe mais depois de uma atualização do app): melhor sem desafio do que travar.
 */
internal fun challengeFromFields(read: (String) -> String?): Challenge? = runCatching {
    Challenge(
        id = read(F_ID) ?: return null,
        type = ChallengeType.valueOf(read(F_TYPE) ?: return null),
        title = read(F_TITLE) ?: return null,
        description = read(F_DESCRIPTION) ?: return null,
        start = LocalDate.parse(read(F_START) ?: return null),
        end = LocalDate.parse(read(F_END) ?: return null),
        categoryCode = read(F_CATEGORY),
        target = BigDecimal(read(F_TARGET) ?: return null),
    )
}.getOrNull()

/** Um aporte por linha: "id;data;valor" (ex.: "7;2026-11-30;2.60"). */
internal fun encodeContributions(list: List<ContributionLog>): String =
    list.joinToString("\n") { "${it.goalId};${it.date};${it.amount.toPlainString()}" }

/** O contrário de [encodeContributions]; linhas estragadas são ignoradas. */
internal fun decodeContributions(text: String): List<ContributionLog> =
    text.lineSequence().mapNotNull { line ->
        val parts = line.split(';')
        if (parts.size != 3) return@mapNotNull null
        runCatching { ContributionLog(parts[0].toLong(), LocalDate.parse(parts[1]), BigDecimal(parts[2])) }.getOrNull()
    }.toList()

/** Mantém só os aportes dos últimos [CONTRIBUTION_KEEP_DAYS] dias (contando hoje), na ordem. */
internal fun pruneContributions(list: List<ContributionLog>, today: LocalDate): List<ContributionLog> {
    val oldest = today.minusDays(CONTRIBUTION_KEEP_DAYS - 1)
    return list.filter { !it.date.isBefore(oldest) }
}
