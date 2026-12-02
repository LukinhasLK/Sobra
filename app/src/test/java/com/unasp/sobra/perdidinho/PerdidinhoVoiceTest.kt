package com.unasp.sobra.perdidinho

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class PerdidinhoVoiceTest {

    private val personas = Persona.entries.filter { it != Persona.Calmo }

    private fun tip(level: TipLevel, id: String = "x:1", title: String = "Título", text: String = "Texto original.") =
        Tip(id = id, level = level, title = title, text = text, mood = Mood.Normal, actionLabel = "Ver", action = PerdidinhoAction.OpenExpenses)

    // ---------- personalidade ----------

    @Test fun persona_idsUnicos_eVoltaPeloId() {
        assertEquals(Persona.entries.size, Persona.entries.map { it.id }.toSet().size)
        for (p in Persona.entries) assertEquals(p, Persona.fromId(p.id))
    }

    @Test fun persona_nuloOuDesconhecido_ehOCalmoQueEhOPadrao() {
        assertEquals(Persona.Calmo, Persona.DEFAULT)
        assertEquals(Persona.Calmo, Persona.fromId(null))
        assertEquals(Persona.Calmo, Persona.fromId("lixo"))
    }

    @Test fun persona_cincoEstilosAlemDoPadrao() {
        assertEquals(setOf("animado", "piadista", "professor", "treinador", "zen"), personas.map { it.id }.toSet())
    }

    @Test fun persona_fantasiaSugeridaExisteNoCatalogo() {
        for (p in Persona.entries) assertTrue(p.id, PerdidinhoSkins.all.any { it.id == p.suggestedSkin })
    }

    @Test fun zen_naoPuxaConversa_masAvisosImportantesPassam() {
        assertFalse(Persona.Zen.autoTalk)
        assertTrue(Persona.Zen.mayInterrupt(tip(TipLevel.Alert)))
        assertTrue(Persona.Zen.mayInterrupt(tip(TipLevel.Warning)))
        assertFalse(Persona.Zen.mayInterrupt(tip(TipLevel.Info)))
        assertFalse(Persona.Zen.mayInterrupt(tip(TipLevel.Good)))
    }

    @Test fun outrasPersonas_podemPuxarConversaSempre() {
        for (p in personas.filter { it != Persona.Zen }) {
            TipLevel.entries.forEach { assertTrue("${p.id}/$it", p.mayInterrupt(tip(it))) }
        }
    }

    // ---------- falas ----------

    @Test fun calmo_deixaAFalaIntacta() {
        val t = tip(TipLevel.Good)
        assertSame(t, PerdidinhoVoice.tip(t, Persona.Calmo))
        assertEquals(listOf(t), PerdidinhoVoice.tips(listOf(t), Persona.Calmo))
    }

    @Test fun cadaPersonalidade_mantemOFatoEMudaAFala() {
        for (p in personas) {
            for (level in TipLevel.entries) {
                val original = tip(level, text = "Faltam R$\u00A050,00 para a meta.")
                val voiced = PerdidinhoVoice.tip(original, p)
                assertTrue("${p.id}/$level: o texto original tem que continuar", voiced.text.contains(original.text))
                assertEquals(original.id, voiced.id)
                assertEquals(original.level, voiced.level)
                assertEquals(original.action, voiced.action)
                assertEquals(original.actionLabel, voiced.actionLabel)
            }
        }
    }

    @Test fun cadaPersonalidade_enfeitaPeloMenosAlgunsNiveis() {
        for (p in personas) {
            val changed = TipLevel.entries.count { PerdidinhoVoice.tip(tip(it), p).text != "Texto original." }
            assertTrue("${p.id} não muda nenhuma fala", changed >= 3)
        }
    }

    @Test fun sorteioEstavel_mesmaFalaNoMesmoDia() {
        val t = tip(TipLevel.Good)
        assertEquals(PerdidinhoVoice.tip(t, Persona.Animado, 5), PerdidinhoVoice.tip(t, Persona.Animado, 5))
    }

    @Test fun sorteio_variaDeUmDiaParaOOutro() {
        val t = tip(TipLevel.Good, id = "tudo-certo")
        val texts = (1..60).map { PerdidinhoVoice.tip(t, Persona.Animado, it).text }.toSet()
        assertTrue("só ${texts.size} variações", texts.size >= 3)
    }

    @Test fun dicasFixasDasTelas_ficamComoEstao() {
        val t = tip(TipLevel.Info, id = "tela:home:1")
        for (p in personas) assertSame(t, PerdidinhoVoice.tip(t, p))
    }

    @Test fun piadista_naoFazPiadaEmAlerta() {
        val voice = PerdidinhoVoice.lines(Persona.Piadista)!!
        val alert = voice.openers[TipLevel.Alert].orEmpty() + voice.closers[TipLevel.Alert].orEmpty()
        assertTrue(alert.isNotEmpty())
        val joke = listOf("fake", "rir", "sorriu", "arrego", "cofrinho")
        alert.forEach { line -> joke.forEach { assertFalse("piada em alerta: $line", line.contains(it, ignoreCase = true)) } }
    }

    // ---------- títulos ----------

    @Test fun titulosTrocados_sao_osFixosDoCerebro() {
        for (p in personas) {
            val titles = PerdidinhoVoice.lines(p)!!.titles
            assertEquals(p.id, TITLE_KEYS.toSet(), titles.keys)
            titles.values.forEach { assertTrue(it.isNotBlank()) }
        }
    }

    @Test fun titulosFixos_existemDeVerdadeNoCerebro() {
        val s = FinanceSnapshot(
            today = LocalDate.of(2026, 11, 15),
            income = BigDecimal("3000"),
            categories = listOf(CategoryStatus("MORADIA", "Moradia", BigDecimal("500"), BigDecimal("1000"))),
            goals = emptyList(),
        )
        val noGoals = PerdidinhoBrain.monthTips(s).map { it.title }
        assertTrue("Tudo em ordem" in noGoals)
        assertTrue("Que tal um objetivo?" in noGoals)

        // Dois objetivos quase prontos: a sugestão de aporte fala do mais perto e o outro ganha "Falta pouco!".
        val withGoals = s.copy(
            goals = listOf(
                GoalStatus(1, "Viagem", BigDecimal("950"), BigDecimal("1000")),
                GoalStatus(2, "Reserva", BigDecimal("920"), BigDecimal("1000")),
            ),
        )
        assertTrue("Falta pouco!" in PerdidinhoBrain.monthTips(withGoals).map { it.title })

        val over = s.copy(income = BigDecimal("400"))
        assertTrue("Gastos passaram da renda" in PerdidinhoBrain.monthTips(over).map { it.title })

        val saved = PerdidinhoBrain.afterExpense(s, "MORADIA", BigDecimal("10"), s.today)
        assertEquals("Anotado!", saved.title)
        val (contribution, _) = PerdidinhoBrain.afterContribution(GoalStatus(1, "Viagem", BigDecimal("100"), BigDecimal("1000")), BigDecimal("50"))
        assertEquals("Guardado!", contribution?.title)
    }

    @Test fun tituloFixo_trocaPeloDaPersonalidade_eOutrosFicam() {
        val voiced = PerdidinhoVoice.tip(tip(TipLevel.Good, title = "Tudo em ordem"), Persona.Professor)
        assertEquals("Orçamento equilibrado", voiced.title)
        val withName = PerdidinhoVoice.tip(tip(TipLevel.Warning, title = "Alimentação passou do previsto"), Persona.Professor)
        assertEquals("Alimentação passou do previsto", withName.title)
    }

    // ---------- apresentações ----------

    private fun stage(id: String, tone: StageTone, confirm: String = "Valeu!") = Stage(
        id = id,
        tone = tone,
        lines = listOf(StageLine("Primeira", "Texto um."), StageLine("Última", "Texto dois.")),
        confirmLabel = confirm,
    )

    @Test fun apresentacao_calmoNaoMuda() {
        val s = stage("meta", StageTone.Great)
        assertSame(s, PerdidinhoVoice.stage(s, Persona.Calmo, hour = 10))
    }

    @Test fun apresentacao_botaoPadraoTrocaEBotaoEspecificoFica() {
        val padrao = PerdidinhoVoice.stage(stage("meta", StageTone.Great), Persona.Treinador, 10)
        assertEquals("Vamos treinar!", padrao.confirmLabel)
        val especifico = PerdidinhoVoice.stage(stage("meta", StageTone.Great, confirm = "Ver objetivo"), Persona.Treinador, 10)
        assertEquals("Ver objetivo", especifico.confirmLabel)
    }

    @Test fun apresentacao_mantemTodasAsPaginasEOTexto() {
        for (p in personas) for (tone in StageTone.entries) {
            val out = PerdidinhoVoice.stage(stage("meta", tone), p, 10)
            assertEquals(2, out.lines.size)
            assertEquals(listOf("Primeira", "Última"), out.lines.map { it.title })
            assertTrue(out.lines[0].text.contains("Texto um."))
            assertTrue(out.lines[1].text.contains("Texto dois."))
        }
    }

    @Test fun boasVindas_usamASaudacaoDaHoraEOPrimeiroNome() {
        val base = PerdidinhoBrain.welcomeStage("Ana Souza")
        val morning = PerdidinhoVoice.stage(base, Persona.Animado, hour = 8, firstName = "Ana Souza")
        assertTrue(morning.lines[0].title.startsWith("Bom dia, Ana!"))
        assertFalse(morning.lines[0].title.contains("Souza"))
        assertEquals(base.lines.size, morning.lines.size)
        assertEquals(base.lines.drop(1), morning.lines.drop(1))
        assertEquals("Bora!", morning.confirmLabel)

        assertTrue(PerdidinhoVoice.stage(base, Persona.Zen, 15, "Ana").lines[0].title.startsWith("Boa tarde, Ana"))
        assertTrue(PerdidinhoVoice.stage(base, Persona.Professor, 21, "Ana").lines[0].title.startsWith("Boa noite, Ana"))
        assertTrue(PerdidinhoVoice.stage(base, Persona.Piadista, 3, "Ana").lines[0].title.startsWith("Boa madrugada, Ana"))
    }

    @Test fun boasVindas_semNome_semVirgulaSobrando() {
        val base = PerdidinhoBrain.welcomeStage("")
        val out = PerdidinhoVoice.stage(base, Persona.Professor, hour = 9, firstName = "  ")
        assertEquals("Bom dia. Eu sou o Perdidinho.", out.lines[0].title)
        assertFalse(out.lines[0].title.contains("{"))
    }

    @Test fun saudacao_cortesDaHora() {
        assertEquals(DayPart.Dawn, dayPart(0))
        assertEquals(DayPart.Dawn, dayPart(4))
        assertEquals(DayPart.Morning, dayPart(5))
        assertEquals(DayPart.Morning, dayPart(11))
        assertEquals(DayPart.Afternoon, dayPart(12))
        assertEquals(DayPart.Afternoon, dayPart(17))
        assertEquals(DayPart.Night, dayPart(18))
        assertEquals(DayPart.Night, dayPart(23))
    }

    // ---------- conteúdo ----------

    @Test fun conteudo_semTextoVazioNemMarcadorSolto() {
        for (p in personas) {
            val v = PerdidinhoVoice.lines(p)!!
            val all = v.openers.values.flatten() + v.closers.values.flatten() + v.titles.values +
                listOf(v.hello, v.intro, v.confirm, v.sample)
            all.forEach { line ->
                assertTrue("${p.id}: texto vazio", line.isNotBlank())
                // Só {saudacao} e {nome} são válidos, e só na saudação.
                assertFalse("${p.id}: marcador solto em \"$line\"", line.replace("{saudacao}", "").replace("{nome}", "").contains("{"))
            }
            assertTrue(v.hello.contains("{saudacao}"))
            assertTrue(v.hello.contains("Perdidinho"))
        }
    }

    @Test fun conteudo_semPromessaDeRendimento() {
        val banned = listOf("rendimento", "rende", "lucr", "retorno", "garant", "ficar rico", "enriquec", "juros altos", "investir agora")
        for (p in personas) {
            val v = PerdidinhoVoice.lines(p)!!
            val all = v.openers.values.flatten() + v.closers.values.flatten() + v.titles.values +
                listOf(v.hello, v.intro, v.confirm, v.sample)
            all.forEach { line -> banned.forEach { assertFalse("${p.id}: \"$line\" promete algo ($it)", line.contains(it, ignoreCase = true)) } }
        }
    }

    @Test fun conteudo_semResquicioDeProgramacaoOuProvas() {
        val banned = listOf("código", "codigo", "bug", "loop", "programa", "XP", "prova", "aluno", "exercício", "teste", "sintaxe", "aula", "variável")
        for (p in personas) {
            val v = PerdidinhoVoice.lines(p)!!
            val all = v.openers.values.flatten() + v.closers.values.flatten() + v.titles.values +
                listOf(v.hello, v.intro, v.confirm, v.sample)
            all.forEach { line -> banned.forEach { assertFalse("${p.id}: \"$line\" ($it)", line.contains(it, ignoreCase = true)) } }
        }
    }

    @Test fun amostra_existeParaTodas_eDifere() {
        val samples = Persona.entries.map { PerdidinhoVoice.sample(it) }
        assertEquals(Persona.entries.size, samples.toSet().size)
        samples.forEach { assertNotNull(it) }
        assertNotEquals("", PerdidinhoVoice.sample(Persona.Calmo))
    }
}
