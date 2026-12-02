package com.unasp.sobra.perdidinho

// A "voz" de cada personalidade, adaptada das falas da versão web (que falavam de programação e
// provas) para finanças pessoais: gastos, objetivos, sobra do mês, guardar dinheiro.
//
// Como se aplica (o PerdidinhoBrain continua igual e testado; a voz é uma CAMADA por cima):
// - o fato (valores, nomes, ações) nunca muda: só entra UMA frase curta antes OU depois do texto;
// - a frase vem da lista do nível da fala (Boa notícia, Dica, Atenção, Alerta), sorteada de forma
//   estável (mesma fala + mesmo dia = mesma frase, para o teste e o balão não "piscarem");
// - alguns títulos fixos trocam por uma versão do jeito dele ([VoiceLines.titles]);
// - as apresentações grandes ganham frase na 1ª ou na última página e outro botão de confirmar;
// - as boas-vindas usam a saudação da hora do dia e a apresentação da personalidade.
// Nenhuma fala promete rendimento: só fala de hábito, organização e do que a pessoa já fez.

/** Parte do dia, para a saudação. */
enum class DayPart { Dawn, Morning, Afternoon, Night }

/** Mesmos cortes do original: até 4h59 madrugada, até 11h59 manhã, até 17h59 tarde, depois noite. */
fun dayPart(hour: Int): DayPart = when {
    hour < 5 -> DayPart.Dawn
    hour < 12 -> DayPart.Morning
    hour < 18 -> DayPart.Afternoon
    else -> DayPart.Night
}

/**
 * Conteúdo de uma personalidade. Listas vazias = "não enfeita" naquele nível.
 * @property openers frases que vêm ANTES do texto, por nível.
 * @property closers frases que vêm DEPOIS do texto, por nível.
 * @property titles troca de título: chave = título original da fala (veja [TITLE_KEYS]).
 * @property hello saudação das boas-vindas; {saudacao} = "Bom dia"..., {nome} = ", Ana" (ou nada).
 * @property intro texto da primeira página das boas-vindas.
 * @property confirm botão de confirmar das apresentações (no lugar de "Valeu!").
 * @property sample frase de exemplo mostrada no seletor.
 */
internal class VoiceLines(
    val openers: Map<TipLevel, List<String>> = emptyMap(),
    val closers: Map<TipLevel, List<String>> = emptyMap(),
    val titles: Map<String, String> = emptyMap(),
    val hello: String,
    val intro: String,
    val confirm: String,
    val sample: String,
)

/** Títulos das falas que podem ser trocados (são os que não carregam nome de categoria ou objetivo). */
internal val TITLE_KEYS = listOf(
    "Tudo em ordem",
    "Falta pouco!",
    "Gastos passaram da renda",
    "Os gastos estão rápidos",
    "Que tal um objetivo?",
    "Bora para o próximo?",
    "Anotado!",
    "Guardado!",
)

private const val DEFAULT_CONFIRM = "Valeu!"
private const val WELCOME_CONFIRM = "Vamos lá!"

private val SAUDACAO = mapOf(
    DayPart.Dawn to "Boa madrugada",
    DayPart.Morning to "Bom dia",
    DayPart.Afternoon to "Boa tarde",
    DayPart.Night to "Boa noite",
)

object PerdidinhoVoice {

    private val animado = VoiceLines(
        openers = mapOf(
            TipLevel.Good to listOf("Uhuu!", "Isso aí!", "Que show!", "Olha só que bonito!"),
            TipLevel.Info to listOf("Oba, tenho uma ideia!", "Psiu, olha essa!", "Novidade boa:"),
            TipLevel.Warning to listOf("Eita, bora ajustar!", "Calma que a gente resolve!"),
            TipLevel.Alert to listOf("Ei, vem comigo!", "Respira, que dá para organizar!"),
        ),
        closers = mapOf(
            TipLevel.Good to listOf("Estou pulando de alegria aqui!", "Comemora comigo!"),
            TipLevel.Info to listOf("Bora?", "Vamos nessa!"),
            TipLevel.Warning to listOf("A gente acerta o ritmo juntos!", "Você consegue!"),
            TipLevel.Alert to listOf("Eu estou com você, passo a passo!", "Vamos organizar isso juntos!"),
        ),
        titles = mapOf(
            "Tudo em ordem" to "Mês nos eixos!",
            "Falta pouco!" to "Quase lá, uhuu!",
            "Gastos passaram da renda" to "Opa, vamos segurar!",
            "Os gastos estão rápidos" to "Pisa no freio!",
            "Que tal um objetivo?" to "Bora sonhar um objetivo?",
            "Bora para o próximo?" to "Próximo objetivo, bora!",
            "Anotado!" to "Anotadíssimo!",
            "Guardado!" to "Guardadinho, uhuu!",
        ),
        hello = "{saudacao}{nome}! Eu sou o Perdidinho!",
        intro = "Vivo me perdendo nas contas, mas com você eu me acho! Vamos cuidar do seu dinheiro juntos?",
        confirm = "Bora!",
        sample = "Uhuu, seu mês está nos eixos! Bora guardar um pouquinho?",
    )

    private val professor = VoiceLines(
        openers = mapOf(
            TipLevel.Good to listOf("Muito bem.", "Bom resultado.", "Correto."),
            TipLevel.Info to listOf("Vale entender:", "Um conceito útil:", "Observe:"),
            TipLevel.Warning to listOf("Atenção ao detalhe:", "Vamos analisar:"),
            TipLevel.Alert to listOf("Ponto importante:", "Vamos com método:"),
        ),
        closers = mapOf(
            TipLevel.Good to listOf("Constância pesa mais que valor, nas finanças pessoais."),
            TipLevel.Info to listOf("Orçamento é só o plano do que entra e do que sai."),
            TipLevel.Warning to listOf("Rever o orçamento é rotina, não castigo."),
            TipLevel.Alert to listOf("Um mês fora da curva não define o seu histórico."),
        ),
        titles = mapOf(
            "Tudo em ordem" to "Orçamento equilibrado",
            "Falta pouco!" to "Objetivo próximo",
            "Gastos passaram da renda" to "Gastos acima da renda",
            "Os gastos estão rápidos" to "Ritmo acima do esperado",
            "Que tal um objetivo?" to "Defina um objetivo",
            "Bora para o próximo?" to "Hora do próximo objetivo",
            "Anotado!" to "Registro feito",
            "Guardado!" to "Aporte registrado",
        ),
        hello = "{saudacao}{nome}. Eu sou o Perdidinho.",
        intro = "Vou te ajudar a entender o seu dinheiro, um conceito de cada vez. Pode perguntar à vontade.",
        confirm = "Entendi",
        sample = "Orçamento é o plano do que entra e do que sai. Vamos olhar o seu?",
    )

    private val treinador = VoiceLines(
        openers = mapOf(
            TipLevel.Good to listOf("Boa!", "Foi pra cima!", "Resultado de campeão!"),
            TipLevel.Info to listOf("Olha a jogada:", "Treino do dia:", "Atenção ao jogo:"),
            TipLevel.Warning to listOf("Segura firme!", "Hora de ajustar a tática:"),
            TipLevel.Alert to listOf("Respira, atleta.", "Faz parte do jogo."),
        ),
        closers = mapOf(
            TipLevel.Good to listOf("Mantém o ritmo!", "Mais um mês assim!"),
            TipLevel.Info to listOf("Bora treinar isso!", "Constância vence."),
            TipLevel.Warning to listOf("Ajusta e segue, passo a passo.", "Sem tremer, você aguenta!"),
            TipLevel.Alert to listOf("Sem culpa: ajusta o treino e volta ao jogo.", "Todo atleta já perdeu uma. Agora é virar."),
        ),
        titles = mapOf(
            "Tudo em ordem" to "Mês no ritmo!",
            "Falta pouco!" to "Reta final!",
            "Gastos passaram da renda" to "Hora de virar o jogo",
            "Os gastos estão rápidos" to "Diminui o passo!",
            "Que tal um objetivo?" to "Todo atleta tem meta!",
            "Bora para o próximo?" to "Próxima meta, bora!",
            "Anotado!" to "Registrado!",
            "Guardado!" to "Treino cumprido!",
        ),
        hello = "{saudacao}{nome}! Eu sou o Perdidinho, seu técnico das finanças.",
        intro = "Dinheiro é treino: constância vence. O jogo é guardar um pouco todo mês. Mais um!",
        confirm = "Vamos treinar!",
        sample = "Mês no ritmo! Guardar um pouco hoje é treino que fica. Mais um!",
    )

    private val zen = VoiceLines(
        openers = mapOf(
            TipLevel.Warning to listOf("Respire."),
            TipLevel.Alert to listOf("Respire fundo."),
        ),
        closers = mapOf(
            TipLevel.Good to listOf("Siga leve.", "Bom."),
            TipLevel.Info to listOf("Sem pressa."),
            TipLevel.Warning to listOf("Um passo de cada vez."),
            TipLevel.Alert to listOf("Sem pressa. Um passo de cada vez."),
        ),
        titles = mapOf(
            "Tudo em ordem" to "Mês em paz.",
            "Falta pouco!" to "Quase.",
            "Gastos passaram da renda" to "Um ajuste.",
            "Os gastos estão rápidos" to "Mais devagar.",
            "Que tal um objetivo?" to "Um objetivo?",
            "Bora para o próximo?" to "O próximo.",
            "Anotado!" to "Anotado.",
            "Guardado!" to "Guardado.",
        ),
        hello = "{saudacao}{nome}. Eu sou o Perdidinho.",
        intro = "Calma. Uma conta de cada vez. Eu fico por aqui, e só falo quando você me chamar.",
        confirm = "Gratidão",
        sample = "Uma conta de cada vez. Estou aqui quando precisar.",
    )

    private val piadista = VoiceLines(
        openers = mapOf(
            TipLevel.Good to listOf("Sem pegadinha:", "Pode rir, é sério:", "Boa notícia, e não é fake:"),
            TipLevel.Info to listOf("Dica de graça, a melhor do mercado:", "Anota aí:"),
            TipLevel.Warning to listOf("O bolso deu uma suadinha:", "Sem desespero:"),
            TipLevel.Alert to listOf("Sem piada agora, só carinho:"),
        ),
        closers = mapOf(
            TipLevel.Good to listOf("Até o bolso sorriu.", "Esse mês o bolso está no azul e eu no verde de orgulho."),
            TipLevel.Info to listOf("Juro que não cobro comissão pela dica.", "Essa saiu sem juros."),
            TipLevel.Warning to listOf("Nem o cofrinho nasceu cheio.", "A gente ajusta o troco e segue."),
            TipLevel.Alert to listOf("Sem drama: a gente organiza isso junto."),
        ),
        titles = mapOf(
            "Tudo em ordem" to "Bolso sem drama",
            "Falta pouco!" to "Só falta um trocado!",
            "Gastos passaram da renda" to "O bolso pediu arrego",
            "Os gastos estão rápidos" to "Calma, o dinheiro não tem pernas",
            "Que tal um objetivo?" to "Cofrinho sem destino?",
            "Bora para o próximo?" to "Próximo cofrinho!",
            "Anotado!" to "Anotei, sem rasura!",
            "Guardado!" to "Guardado a sete chaves",
        ),
        hello = "{saudacao}{nome}! Eu sou o Perdidinho, me perco nas contas, mas nunca nos centavos.",
        intro = "Prometo levar o seu orçamento a sério. Só as piadas é que não.",
        confirm = "Fechado!",
        sample = "Seu bolso está tão organizado que até eu me achei. Quase.",
    )

    /** O conteúdo da personalidade; o Calmo (padrão) não tem: fala como sempre. */
    internal fun lines(persona: Persona): VoiceLines? = when (persona) {
        Persona.Calmo -> null
        Persona.Animado -> animado
        Persona.Professor -> professor
        Persona.Treinador -> treinador
        Persona.Zen -> zen
        Persona.Piadista -> piadista
    }

    /** Frase de exemplo para o seletor (o Calmo mostra a fala padrão). */
    fun sample(persona: Persona): String =
        lines(persona)?.sample ?: "Oi! Eu fico de olho no seu mês e aviso quando algo precisar de atenção."

    // ---- Sorteio estável ----

    /** Mistura o id da fala com o dia: a mesma fala no mesmo dia sempre dá a mesma frase. */
    private fun mix(id: String, daySeed: Int): Int = (id.hashCode() * 31 + daySeed) and Int.MAX_VALUE

    private fun <T> List<T>.pick(h: Int, salt: Int): T = this[((h / 2 + salt) and Int.MAX_VALUE) % size]

    // ---- Falas ----

    /**
     * Aplica a voz a um balão. Dicas fixas das telas ("tela:...", que explicam como usar o app)
     * ficam como estão. [daySeed] = ex.: o dia do ano, para a frase variar de um dia para o outro.
     */
    fun tip(tip: Tip, persona: Persona, daySeed: Int = 0): Tip {
        val voice = lines(persona) ?: return tip
        if (tip.id.startsWith("tela:")) return tip
        val h = mix(tip.id, daySeed)
        val openers = voice.openers[tip.level].orEmpty()
        val closers = voice.closers[tip.level].orEmpty()
        // Par = frase antes; ímpar = frase depois (se faltar uma das listas, usa a outra).
        val useOpener = openers.isNotEmpty() && (closers.isEmpty() || h % 2 == 0)
        val text = when {
            useOpener -> "${openers.pick(h, 0)} ${tip.text}"
            closers.isNotEmpty() -> "${tip.text} ${closers.pick(h, 0)}"
            else -> tip.text
        }
        return tip.copy(title = voice.titles[tip.title] ?: tip.title, text = text)
    }

    fun tips(tips: List<Tip>, persona: Persona, daySeed: Int = 0): List<Tip> =
        if (persona == Persona.Calmo) tips else tips.map { tip(it, persona, daySeed) }

    /**
     * Aplica a voz a uma apresentação grande.
     * - Boas-vindas: saudação da hora + apresentação da personalidade na 1ª página.
     * - As outras: uma frase na 1ª página (antes) ou na última (depois); "Great" usa as frases
     *   de boa notícia e "Calm" as de atenção (é incentivo).
     * - O botão "Valeu!" / "Vamos lá!" vira o da personalidade; botões específicos ficam.
     */
    fun stage(stage: Stage, persona: Persona, hour: Int, firstName: String = "", daySeed: Int = 0): Stage {
        val voice = lines(persona) ?: return stage
        val confirm = if (stage.confirmLabel == DEFAULT_CONFIRM || stage.confirmLabel == WELCOME_CONFIRM) {
            voice.confirm
        } else {
            stage.confirmLabel
        }
        if (stage.id == "boas-vindas") {
            val hello = StageLine(helloText(voice, hour, firstName), voice.intro)
            return stage.copy(lines = listOf(hello) + stage.lines.drop(1), confirmLabel = confirm)
        }
        val level = if (stage.tone == StageTone.Great) TipLevel.Good else TipLevel.Warning
        val h = mix(stage.id, daySeed)
        val opener = voice.openers[level].orEmpty()
        val closer = voice.closers[level].orEmpty()
        val useOpener = opener.isNotEmpty() && (closer.isEmpty() || h % 2 == 0)
        val lines = stage.lines.toMutableList()
        if (lines.isNotEmpty()) {
            if (useOpener) {
                lines[0] = lines[0].copy(text = "${opener.pick(h, 0)} ${lines[0].text}")
            } else if (closer.isNotEmpty()) {
                val last = lines.lastIndex
                lines[last] = lines[last].copy(text = "${lines[last].text} ${closer.pick(h, 0)}")
            }
        }
        return stage.copy(lines = lines, confirmLabel = confirm)
    }

    /** "Bom dia, Ana! Eu sou o Perdidinho." (sem nome, sem a vírgula). */
    private fun helloText(voice: VoiceLines, hour: Int, firstName: String): String {
        val name = firstName.trim().split(Regex("\\s+")).firstOrNull().orEmpty()
        return voice.hello
            .replace("{saudacao}", SAUDACAO.getValue(dayPart(hour)))
            .replace("{nome}", if (name.isEmpty()) "" else ", $name")
    }
}
