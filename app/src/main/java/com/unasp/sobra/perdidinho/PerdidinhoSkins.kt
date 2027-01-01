package com.unasp.sobra.perdidinho

import java.time.LocalDate

// Fantasias (skins) do Perdidinho. Kotlin puro (sem Android/Compose) para poder testar com JUnit.
// O DESENHO de cada peça fica em ui/perdidinho/PerdidinhoSkinArt.kt (chaveado pelos mesmos ids
// de peça daqui); este arquivo só diz quais peças cada fantasia usa e quando ela está liberada.
// Origem: catálogo da versão web (components/guide/skins), sem as de programação e carreiras de TI.

/** Onde a peça fica no cubo. Na ordem de desenho: atrás do corpo → pescoço → olhos/rosto → cabeça → objeto ao lado. */
enum class SkinSlot { Back, Neck, Face, Head, Prop }

/** Grupos do seletor, na ordem em que aparecem. */
enum class SkinGroup { Classic, Finance, Fun, Dates }

/**
 * Janela em que uma fantasia de data está liberada.
 * [cycleEvery] != null = só em alguns anos (ex.: Copa: começa em 2026 e repete de 4 em 4).
 */
data class SkinSeason(
    val months: Set<Int>,
    val cycleStart: Int = 0,
    val cycleEvery: Int? = null,
) {
    fun contains(date: LocalDate): Boolean {
        val yearOk = cycleEvery == null ||
            (date.year >= cycleStart && (date.year - cycleStart) % cycleEvery == 0)
        return yearOk && date.monthValue in months
    }
}

/**
 * Uma fantasia: até 3 peças, cada uma num encaixe diferente.
 * [mini] = as peças usadas quando o desenho é pequeno (abaixo de 48 dp); a regra do original é
 * "só a peça principal", que é o padrão quando não se informa.
 */
data class Skin(
    val id: String,
    val group: SkinGroup,
    val parts: List<String>,
    val season: SkinSeason? = null,
    val mini: List<String> = parts.take(1),
)

object PerdidinhoSkins {
    const val DEFAULT = "classico"

    /** Escolha especial: usa a fantasia da data (Natal, Halloween...) e, fora dela, o Clássico. */
    const val AUTO = "auto"

    /** Encaixe de cada peça (o desenho de cada uma está em ui/perdidinho/PerdidinhoSkinArt.kt). */
    val partSlots: Map<String, SkinSlot> = mapOf(
        // clássicos
        "cartola" to SkinSlot.Head,
        "borboleta" to SkinSlot.Neck,
        "gravata" to SkinSlot.Neck,
        "capelo" to SkinSlot.Head,
        "mago" to SkinSlot.Head,
        "fone" to SkinSlot.Head,
        // finanças
        "fin-cartola" to SkinSlot.Head,
        "fin-moeda" to SkinSlot.Prop,
        "fin-cofre" to SkinSlot.Head,
        "fin-moedinhas" to SkinSlot.Prop,
        "oculos-retos" to SkinSlot.Face,
        "fin-grafico" to SkinSlot.Prop,
        // divertidas
        "fun-bandana" to SkinSlot.Head,
        "fun-tapa-olho" to SkinSlot.Face,
        "fun-capacete" to SkinSlot.Back,
        "fun-capacete-mini" to SkinSlot.Back,
        "fun-antena" to SkinSlot.Head,
        "fun-chapeu-chef" to SkinSlot.Head,
        "fun-lenco" to SkinSlot.Neck,
        "fun-deerstalker" to SkinSlot.Head,
        "fun-lupa" to SkinSlot.Prop,
        "fun-lupa-mini" to SkinSlot.Prop,
        "fun-faixa-ninja" to SkinSlot.Head,
        "fun-oculos-estrela" to SkinSlot.Face,
        "fun-raio" to SkinSlot.Prop,
        "fun-bone-treinador" to SkinSlot.Head,
        "fun-apito" to SkinSlot.Neck,
        // datas
        "dt-gorro" to SkinSlot.Head,
        "dt-bruxa" to SkinSlot.Head,
        "dt-palha" to SkinSlot.Head,
        "dt-lenco" to SkinSlot.Neck,
        "dt-cachecol" to SkinSlot.Neck,
    )

    /** Todas as fantasias, na ordem do seletor. */
    val all: List<Skin> = listOf(
        Skin(DEFAULT, SkinGroup.Classic, emptyList()),
        Skin("cavalheiro", SkinGroup.Classic, listOf("cartola", "borboleta")),
        Skin("executivo", SkinGroup.Classic, listOf("gravata")),
        Skin("formando", SkinGroup.Classic, listOf("capelo")),
        Skin("mago", SkinGroup.Classic, listOf("mago")),
        Skin("foco", SkinGroup.Classic, listOf("fone")),

        Skin("investidor", SkinGroup.Finance, listOf("fin-cartola", "fin-moeda")),
        Skin("cofrinho", SkinGroup.Finance, listOf("fin-cofre", "fin-moedinhas")),
        Skin("analista", SkinGroup.Finance, listOf("oculos-retos", "fin-grafico"), mini = listOf("oculos-retos")),

        Skin("pirata", SkinGroup.Fun, listOf("fun-bandana", "fun-tapa-olho")),
        Skin("astronauta", SkinGroup.Fun, listOf("fun-capacete", "fun-antena"), mini = listOf("fun-capacete-mini")),
        Skin("chef", SkinGroup.Fun, listOf("fun-chapeu-chef", "fun-lenco")),
        Skin("detetive", SkinGroup.Fun, listOf("fun-deerstalker", "fun-lupa"), mini = listOf("fun-lupa-mini")),
        Skin("ninja", SkinGroup.Fun, listOf("fun-faixa-ninja")),
        Skin("rockstar", SkinGroup.Fun, listOf("fun-oculos-estrela", "fun-raio"), mini = listOf("fun-raio")),
        Skin("treinador", SkinGroup.Fun, listOf("fun-bone-treinador", "fun-apito"), mini = listOf("fun-apito")),

        Skin("natal", SkinGroup.Dates, listOf("dt-gorro"), season = SkinSeason(setOf(12))),
        Skin("halloween", SkinGroup.Dates, listOf("dt-bruxa"), season = SkinSeason(setOf(10))),
        Skin("junina", SkinGroup.Dates, listOf("dt-palha", "dt-lenco"), season = SkinSeason(setOf(6, 7))),
        Skin("copa", SkinGroup.Dates, listOf("dt-cachecol"), season = SkinSeason(setOf(6, 7), cycleStart = 2026, cycleEvery = 4)),
    )

    private val byId = all.associateBy { it.id }

    /** A fantasia com esse id; id desconhecido ou nulo cai no Clássico. */
    fun byId(id: String?): Skin = byId[id] ?: byId.getValue(DEFAULT)

    /** O id é uma escolha válida (uma fantasia do catálogo ou [AUTO])? */
    fun isValidChoice(id: String?): Boolean = id == AUTO || (id != null && id in byId)

    /** Está liberada nesta data? Só as de data têm restrição. */
    fun isAvailable(skin: Skin, today: LocalDate): Boolean = skin.season?.contains(today) ?: true

    /** A fantasia de data que vale hoje (a primeira do catálogo), ou null. */
    fun seasonalFor(today: LocalDate): Skin? = all.firstOrNull { it.season?.contains(today) == true }

    /**
     * O que desenhar de fato, dada a escolha guardada ([chosen]: id, [AUTO] ou lixo):
     * - [AUTO] → a fantasia da data, ou o Clássico;
     * - fantasia de data fora da época → Clássico (igual ao original);
     * - id desconhecido → Clássico.
     */
    fun resolve(chosen: String?, today: LocalDate): Skin {
        if (chosen == AUTO) return seasonalFor(today) ?: byId(DEFAULT)
        val skin = byId(chosen)
        return if (isAvailable(skin, today)) skin else byId(DEFAULT)
    }

    /** Peças a desenhar: as da versão mini (desenho pequeno) ou todas. */
    fun partsFor(skin: Skin, mini: Boolean): List<String> = if (mini) skin.mini else skin.parts
}
