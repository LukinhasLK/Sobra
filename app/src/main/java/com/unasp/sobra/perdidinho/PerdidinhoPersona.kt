package com.unasp.sobra.perdidinho

// Personalidades do Perdidinho: o MESMO guia com jeitos diferentes de falar e de se mexer.
// Kotlin puro (sem Android) para testar com JUnit. Os nomes e as descrições mostrados no
// seletor ficam em res/values/strings_perdidinho_extra.xml (chaveados por [Persona.id]); o jeito
// de falar fica em PerdidinhoVoice.kt. Origem: lib/perdidinhoPersona.ts da versão web.

/**
 * @property id texto gravado no aparelho (nunca mude um id existente).
 * @property energy 0 = quase parado (só balança a cabeça) · 1 = normal · 2 = pula mais.
 * @property autoTalk puxa conversa sozinho? Falso (Zen): só aparece quando a pessoa chama; alertas
 *   e avisos importantes continuam aparecendo (ver [mayInterrupt]).
 * @property suggestedSkin fantasia que combina com o jeito dele (sugestão no seletor).
 */
enum class Persona(
    val id: String,
    val energy: Int,
    val autoTalk: Boolean,
    val suggestedSkin: String,
) {
    /** O padrão: as falas de sempre, sem enfeite. */
    Calmo("calmo", energy = 1, autoTalk = true, suggestedSkin = PerdidinhoSkins.DEFAULT),
    Animado("animado", energy = 2, autoTalk = true, suggestedSkin = "rockstar"),
    Professor("professor", energy = 0, autoTalk = true, suggestedSkin = "analista"),
    Treinador("treinador", energy = 2, autoTalk = true, suggestedSkin = "treinador"),
    Zen("zen", energy = 0, autoTalk = false, suggestedSkin = PerdidinhoSkins.DEFAULT),
    Piadista("piadista", energy = 1, autoTalk = true, suggestedSkin = "cavalheiro"),
    ;

    /**
     * Pode aparecer sozinho (balão que ninguém pediu)? Quem não puxa conversa só interrompe
     * para o que mexe no bolso: alerta e atenção. Dica e boa notícia esperam ser chamadas.
     */
    fun mayInterrupt(tip: Tip): Boolean = autoTalk || tip.level == TipLevel.Alert || tip.level == TipLevel.Warning

    companion object {
        val DEFAULT = Calmo

        /** A personalidade com esse id; nulo ou desconhecido cai em [DEFAULT]. */
        fun fromId(id: String?): Persona = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}
