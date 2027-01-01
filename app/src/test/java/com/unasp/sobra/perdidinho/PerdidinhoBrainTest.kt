package com.unasp.sobra.perdidinho

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class PerdidinhoBrainTest {

    private fun bd(v: String) = BigDecimal(v)

    // 30 dias em novembro: dia 15 = metade do mês.
    private val mid = LocalDate.of(2026, 11, 15)

    private fun cat(code: String, spent: String, estimate: String?, name: String = code.lowercase().replaceFirstChar { it.uppercase() }) =
        CategoryStatus(code, name, bd(spent), estimate?.let(::bd))

    private fun goal(id: Long, current: String, target: String, name: String = "Meta $id") =
        GoalStatus(id, name, bd(current), bd(target))

    private fun snap(
        income: String = "3000",
        categories: List<CategoryStatus> = listOf(cat("MORADIA", "500", "1000")),
        goals: List<GoalStatus> = listOf(goal(1, "100", "1000")),
        today: LocalDate = mid,
    ) = FinanceSnapshot(today, bd(income), categories, goals)

    private fun ids(tips: List<Tip>) = tips.map { it.id }

    // ---------- monthTips ----------

    @Test fun semRenda_alertaComAcaoDeRenda() {
        val tips = PerdidinhoBrain.monthTips(snap(income = "0"))
        val t = tips.first()
        assertEquals("sem-renda", t.id)
        assertEquals(TipLevel.Alert, t.level)
        assertEquals("Falta sua renda", t.title)
        assertEquals(PerdidinhoAction.OpenIncome, t.action)
        assertFalse(ids(tips).contains("passou-renda"))
        assertFalse(ids(tips).contains("ritmo"))
        assertTrue(ids(tips).none { it.startsWith("aporte:") })
        assertFalse(ids(tips).contains("tudo-certo"))
    }

    @Test fun rendaNegativa_tratadaComoSemRenda() {
        assertEquals("sem-renda", PerdidinhoBrain.monthTips(snap(income = "-5")).first().id)
    }

    @Test fun gastosAcimaDaRenda_alertaPreocupadoComValor() {
        val s = snap(income = "1000", categories = listOf(cat("LAZER", "1250.50", null)))
        val t = PerdidinhoBrain.monthTips(s).first()
        assertEquals("passou-renda", t.id)
        assertEquals(TipLevel.Alert, t.level)
        assertEquals(Mood.Worried, t.mood)
        assertTrue(t.text, t.text.contains("R$\u00A0250,50"))
        assertEquals(PerdidinhoAction.OpenExpenses, t.action)
        // estourado não é "ritmo" e não sugere aporte
        val all = ids(PerdidinhoBrain.monthTips(s))
        assertFalse(all.contains("ritmo"))
        assertTrue(all.none { it.startsWith("aporte:") })
    }

    @Test fun ritmoAcelerado_warningComPorcentagem() {
        // dia 15/30 = 50%; gastou 70% > 65%
        val s = snap(income = "1000", categories = listOf(cat("OUTROS", "700", null)))
        val t = PerdidinhoBrain.monthTips(s).first { it.id == "ritmo" }
        assertEquals(TipLevel.Warning, t.level)
        assertTrue(t.text, t.text.contains("70%"))
        assertTrue(t.text, t.text.contains("metade"))
    }

    @Test fun ritmo_noLimiteNaoAvisa() {
        // 65% exatos no dia 15: não passa de 50% + 15%
        val s = snap(income = "1000", categories = listOf(cat("OUTROS", "650", null)))
        assertFalse(ids(PerdidinhoBrain.monthTips(s)).contains("ritmo"))
    }

    @Test fun ritmo_precisaDeMetadeDaRendaGasta() {
        // dia 2/30 (~7%): 40% gasto passa da margem, mas ainda não chegou a 50%
        val s = snap(income = "1000", categories = listOf(cat("OUTROS", "400", null)), today = LocalDate.of(2026, 11, 2))
        assertFalse(ids(PerdidinhoBrain.monthTips(s)).contains("ritmo"))
        val s2 = s.copy(categories = listOf(cat("OUTROS", "500", null)))
        val t = PerdidinhoBrain.monthTips(s2).first { it.id == "ritmo" }
        assertTrue(t.text, t.text.contains("começo"))
    }

    @Test fun categoriaAcima_duasPioresComValores() {
        val s = snap(
            income = "10000",
            categories = listOf(
                cat("LAZER", "150", "100", "Lazer"), // +50
                cat("ALIMENTACAO", "900", "600", "Alimentação"), // +300
                cat("TRANSPORTE", "300", "200", "Transporte"), // +100
            ),
        )
        val over = PerdidinhoBrain.monthTips(s).filter { it.id.startsWith("categoria-acima:") }
        assertEquals(listOf("categoria-acima:ALIMENTACAO", "categoria-acima:TRANSPORTE"), over.map { it.id })
        val a = over.first()
        assertEquals(TipLevel.Warning, a.level)
        assertEquals("Alimentação passou do previsto", a.title)
        assertTrue(a.text, a.text.contains("R$\u00A0900,00") && a.text.contains("R$\u00A0600,00") && a.text.contains("R$\u00A0300,00"))
        assertEquals(PerdidinhoAction.OpenExpenses, a.action)
    }

    @Test fun categoriaSemEstimativaOuZero_naoAvisa() {
        val s = snap(categories = listOf(cat("LAZER", "500", null), cat("SAUDE", "50", "0")))
        assertTrue(ids(PerdidinhoBrain.monthTips(s)).none { it.startsWith("categoria-") })
    }

    @Test fun categoriaPerto_infoEntre90e100() {
        val s = snap(
            categories = listOf(
                cat("MORADIA", "900", "1000"), // 90%
                cat("LAZER", "100", "100"), // 100%: ainda "perto", não acima
                cat("SAUDE", "89", "100"), // 89%: nada
            ),
        )
        val tips = PerdidinhoBrain.monthTips(s)
        val near = tips.filter { it.id.startsWith("categoria-perto:") }
        assertEquals(listOf("categoria-perto:LAZER", "categoria-perto:MORADIA"), near.map { it.id })
        assertTrue(near.all { it.level == TipLevel.Info })
        assertTrue(near[1].text, near[1].text.contains("90%") && near[1].text.contains("R$\u00A0100,00"))
        assertTrue(ids(tips).none { it.startsWith("categoria-acima:") })
    }

    @Test fun aporte_metadeArredondadaParaBaixoEmDezenas() {
        // sobra 3000 - 1135 = 1865 → metade 932,50 → R$\u00A0930
        val s = snap(categories = listOf(cat("MORADIA", "1135", null)), goals = listOf(goal(12, "0", "5000")))
        val t = PerdidinhoBrain.monthTips(s).first { it.id == "aporte:12" }
        assertTrue(t.text, t.text.contains("R$\u00A0930,00"))
        assertTrue(t.text, t.text.contains("R$\u00A01.865,00"))
        assertEquals(PerdidinhoAction.OpenGoal(12), t.action)
        assertTrue(t.level == TipLevel.Info || t.level == TipLevel.Good)
    }

    @Test fun aporte_minimoDeDezReais() {
        // sobra 12 → metade 6 → sobe para 10
        val s = snap(income = "1000", categories = listOf(cat("OUTROS", "988", null)), today = LocalDate.of(2026, 11, 29))
        val t = PerdidinhoBrain.monthTips(s).first { it.id.startsWith("aporte:") }
        assertTrue(t.text, t.text.contains("mandar R$\u00A010,00"))
    }

    @Test fun aporte_sobraMenorQueDez_naoSugere() {
        val s = snap(income = "1000", categories = listOf(cat("OUTROS", "992", null)), today = LocalDate.of(2026, 11, 29))
        assertTrue(ids(PerdidinhoBrain.monthTips(s)).none { it.startsWith("aporte:") })
    }

    @Test fun aporte_naoPassaDoQueFalta() {
        // metade de 2500 = 1250, mas faltam 333,33
        val s = snap(goals = listOf(goal(3, "666.67", "1000")))
        val t = PerdidinhoBrain.monthTips(s).first { it.id == "aporte:3" }
        assertTrue(t.text, t.text.contains("Com R$\u00A0333,33 você conclui"))
    }

    @Test fun aporte_depoisDoDia25SugereParteMaior() {
        // sobra 2500; dia 26 → 75% = 1875 → 1870
        val s = snap(goals = listOf(goal(1, "0", "10000")), today = LocalDate.of(2026, 11, 26))
        val t = PerdidinhoBrain.monthTips(s).first { it.id == "aporte:1" }
        assertTrue(t.text, t.text.contains("R$\u00A01.870,00"))
    }

    @Test fun aporte_escolheObjetivoMaisPertoDeTerminar() {
        val s = snap(goals = listOf(goal(1, "100", "1000"), goal(2, "700", "1000"), goal(3, "1000", "1000")))
        val tips = PerdidinhoBrain.monthTips(s)
        assertTrue(ids(tips).contains("aporte:2"))
        assertTrue(ids(tips).none { it == "aporte:1" || it == "aporte:3" })
    }

    @Test fun aporte_naoSugereComRitmoAcelerado() {
        val s = snap(income = "1000", categories = listOf(cat("OUTROS", "700", null)))
        assertTrue(ids(PerdidinhoBrain.monthTips(s)).none { it.startsWith("aporte:") })
    }

    @Test fun aporte_semObjetivoAberto_naoSugere() {
        val s = snap(goals = listOf(goal(1, "1000", "1000")))
        val tips = PerdidinhoBrain.monthTips(s)
        assertTrue(ids(tips).none { it.startsWith("aporte:") })
        assertTrue(ids(tips).contains("proximo-objetivo"))
    }

    @Test fun faltaPouco_objetivoAcimaDe90() {
        // aporte vai para o 5 (95%); o 6 (90%) ganha o "Falta pouco"
        val s = snap(goals = listOf(goal(5, "950", "1000"), goal(6, "900", "1000"), goal(7, "899", "1000")))
        val tips = PerdidinhoBrain.monthTips(s)
        val fp = tips.filter { it.id.startsWith("falta-pouco:") }
        assertEquals(listOf("falta-pouco:6"), fp.map { it.id })
        assertTrue(fp[0].text, fp[0].text.contains("R$\u00A0100,00"))
        assertEquals(TipLevel.Info, fp[0].level)
        assertEquals(PerdidinhoAction.OpenGoal(6), fp[0].action)
    }

    @Test fun faltaPouco_semSugestaoDeAporteApareceParaOMesmoObjetivo() {
        // sem renda: não há sugestão de aporte, então o próprio objetivo ganha "Falta pouco"
        val s = snap(income = "0", goals = listOf(goal(5, "950", "1000")))
        assertTrue(ids(PerdidinhoBrain.monthTips(s)).contains("falta-pouco:5"))
    }

    @Test fun objetivoConcluido_naoGanhaFaltaPouco() {
        val s = snap(goals = listOf(goal(8, "1200", "1000")))
        assertTrue(ids(PerdidinhoBrain.monthTips(s)).none { it.startsWith("falta-pouco:") })
    }

    @Test fun semObjetivos_convidaACriar() {
        val t = PerdidinhoBrain.monthTips(snap(goals = emptyList())).first { it.id == "sem-objetivo" }
        assertEquals(TipLevel.Info, t.level)
        assertEquals(PerdidinhoAction.NewGoal, t.action)
    }

    @Test fun semGastos_lembraDeAnotarAPartirDoDia4() {
        val day3 = snap(categories = emptyList(), today = LocalDate.of(2026, 11, 3))
        assertFalse(ids(PerdidinhoBrain.monthTips(day3)).contains("sem-gastos"))
        val day4 = day3.copy(today = LocalDate.of(2026, 11, 4))
        val t = PerdidinhoBrain.monthTips(day4).first { it.id == "sem-gastos" }
        assertEquals(PerdidinhoAction.AddExpense, t.action)
        // categorias com gasto zero também contam como "sem gasto"
        val zero = day4.copy(categories = listOf(cat("MORADIA", "0", "800")))
        assertTrue(ids(PerdidinhoBrain.monthTips(zero)).contains("sem-gastos"))
    }

    @Test fun tudoEmOrdem_semAlertaNemAviso() {
        val tips = PerdidinhoBrain.monthTips(snap())
        val good = tips.last()
        assertEquals("tudo-certo", good.id)
        assertEquals(TipLevel.Good, good.level)
        assertTrue(good.text, good.text.contains("R$\u00A02.500,00"))
    }

    @Test fun tudoEmOrdem_ausenteQuandoHaAviso() {
        val s = snap(categories = listOf(cat("LAZER", "200", "100")))
        assertFalse(ids(PerdidinhoBrain.monthTips(s)).contains("tudo-certo"))
    }

    @Test fun tudoEmOrdem_gastosIguaisARenda() {
        val s = snap(income = "1000", categories = listOf(cat("OUTROS", "1000", null)), today = LocalDate.of(2026, 11, 30))
        val tips = PerdidinhoBrain.monthTips(s)
        assertFalse(ids(tips).contains("passou-renda"))
        assertEquals("No limite, sem passar", tips.first { it.id == "tudo-certo" }.title)
    }

    @Test fun ordemPorImportancia() {
        val s = snap(
            income = "1000",
            categories = listOf(cat("LAZER", "1200", "500"), cat("SAUDE", "95", "100")),
            goals = emptyList(),
        )
        val tips = PerdidinhoBrain.monthTips(s)
        val levels = tips.map { it.level.ordinal }
        assertEquals(levels.sorted(), levels)
        assertEquals("passou-renda", tips[0].id)
        assertEquals("categoria-acima:LAZER", tips[1].id)
        assertTrue(ids(tips).containsAll(listOf("categoria-perto:SAUDE", "sem-objetivo")))
    }

    @Test fun semCategorias_naoQuebra() {
        val tips = PerdidinhoBrain.monthTips(snap(categories = emptyList(), today = LocalDate.of(2026, 11, 2)))
        assertEquals("tudo-certo", tips.last().id)
        assertTrue(tips.last().text.contains("R$\u00A03.000,00"))
    }

    @Test fun idsEstaveis() {
        val s = snap(categories = listOf(cat("LAZER", "200", "100")))
        assertEquals(ids(PerdidinhoBrain.monthTips(s)), ids(PerdidinhoBrain.monthTips(s)))
    }

    // ---------- afterExpense ----------

    @Test fun despesa_passouARendaAgora() {
        val s = snap(income = "1000", categories = listOf(cat("LAZER", "950", null)))
        val t = PerdidinhoBrain.afterExpense(s, "LAZER", bd("80"), mid)
        assertEquals("despesa-passou-renda", t.id)
        assertEquals(TipLevel.Alert, t.level)
        assertEquals(Mood.Worried, t.mood)
        assertTrue(t.text, t.text.contains("R$\u00A030,00"))
    }

    @Test fun despesa_jaEstavaAcimaDaRenda_naoRepeteAlerta() {
        val s = snap(income = "1000", categories = listOf(cat("LAZER", "1100", null)))
        val t = PerdidinhoBrain.afterExpense(s, "LAZER", bd("50"), mid)
        assertEquals("despesa-anotada", t.id)
        assertTrue(t.text, t.text.contains("R$\u00A0150,00"))
    }

    @Test fun despesa_categoriaPassouDaEstimativaAgora() {
        val s = snap(categories = listOf(cat("ALIMENTACAO", "550", "600", "Alimentação")))
        val t = PerdidinhoBrain.afterExpense(s, "ALIMENTACAO", bd("100"), mid)
        assertEquals("despesa-categoria-acima:ALIMENTACAO", t.id)
        assertEquals(TipLevel.Warning, t.level)
        assertTrue(t.text, t.text.contains("R$\u00A0650,00") && t.text.contains("R$\u00A0600,00"))
    }

    @Test fun despesa_categoriaChegouA90() {
        val s = snap(categories = listOf(cat("LAZER", "80", "100")))
        val t = PerdidinhoBrain.afterExpense(s, "LAZER", bd("12"), mid)
        assertEquals("despesa-categoria-perto:LAZER", t.id)
        assertEquals(TipLevel.Info, t.level)
        assertTrue(t.text, t.text.contains("92%"))
    }

    // O aviso depois da despesa usa os mesmos limites da Home (domain/Budget.kt): passou de 80% e de 100%.

    @Test fun despesa_passaDe80_avisaPerto() {
        val s = snap(categories = listOf(cat("LAZER", "70", "100")))
        val t = PerdidinhoBrain.afterExpense(s, "LAZER", bd("15"), mid)
        assertEquals("despesa-categoria-perto:LAZER", t.id)
        assertTrue(t.text, t.text.contains("85%"))
    }

    @Test fun despesa_exatamente80_aindaNaoAvisa() {
        val s = snap(categories = listOf(cat("LAZER", "70", "100")))
        assertEquals("despesa-anotada", PerdidinhoBrain.afterExpense(s, "LAZER", bd("10"), mid).id)
    }

    @Test fun despesa_jaEstavaEntre80e100_naoRepeteAviso() {
        val s = snap(categories = listOf(cat("LAZER", "85", "100")))
        assertEquals("despesa-anotada", PerdidinhoBrain.afterExpense(s, "LAZER", bd("10"), mid).id)
    }

    @Test fun despesa_pulaDireto_de70Para110_avisaSoOEstouro() {
        val s = snap(categories = listOf(cat("LAZER", "70", "100")))
        val t = PerdidinhoBrain.afterExpense(s, "LAZER", bd("40"), mid)
        assertEquals("despesa-categoria-acima:LAZER", t.id)
        assertEquals(TipLevel.Warning, t.level)
    }

    @Test fun despesa_de85Para100Exato_avisaPertoSemEstouro() {
        val s = snap(categories = listOf(cat("LAZER", "70", "100")))
        // 100% exato ainda não "passou de": é "perto", como na Home.
        val t = PerdidinhoBrain.afterExpense(s, "LAZER", bd("30"), mid)
        assertEquals("despesa-categoria-perto:LAZER", t.id)
    }

    @Test fun despesa_jaEstourada_naoRepeteAviso() {
        val s = snap(categories = listOf(cat("LAZER", "120", "100")))
        assertEquals("despesa-anotada", PerdidinhoBrain.afterExpense(s, "LAZER", bd("10"), mid).id)
    }

    @Test fun despesa_normal_anotadoComSobra() {
        val s = snap(categories = listOf(cat("MORADIA", "500", "1000")))
        val t = PerdidinhoBrain.afterExpense(s, "MORADIA", bd("100"), mid)
        assertEquals("despesa-anotada", t.id)
        assertEquals(TipLevel.Good, t.level)
        assertEquals("Anotado!", t.title)
        assertTrue(t.text, t.text.contains("R$\u00A02.400,00"))
    }

    @Test fun despesa_rendaTemPrioridadeSobreCategoria() {
        val s = snap(income = "1000", categories = listOf(cat("LAZER", "90", "100"), cat("MORADIA", "880", null)))
        assertEquals("despesa-passou-renda", PerdidinhoBrain.afterExpense(s, "LAZER", bd("50"), mid).id)
    }

    @Test fun despesa_categoriaDesconhecida_semExcecao() {
        val s = snap()
        val t = PerdidinhoBrain.afterExpense(s, "NAO_EXISTE", bd("10"), mid)
        assertEquals("despesa-anotada", t.id)
        assertTrue(t.text, t.text.contains("R$\u00A02.490,00"))
    }

    @Test fun despesa_categoriaDesconhecidaAindaPodePassarDaRenda() {
        val s = snap(income = "100", categories = emptyList())
        assertEquals("despesa-passou-renda", PerdidinhoBrain.afterExpense(s, "XYZ", bd("150"), mid).id)
    }

    @Test fun despesa_outroMes() {
        val t = PerdidinhoBrain.afterExpense(snap(income = "100", categories = emptyList()), "LAZER", bd("500"), LocalDate.of(2026, 10, 31))
        assertEquals("despesa-outro-mes", t.id)
        assertEquals("Anotado em Outubro 2026", t.title)
        assertEquals(TipLevel.Good, t.level)
    }

    @Test fun despesa_semRenda_pedeRenda() {
        val t = PerdidinhoBrain.afterExpense(snap(income = "0"), "MORADIA", bd("10"), mid)
        assertEquals("despesa-anotada", t.id)
        assertEquals(PerdidinhoAction.OpenIncome, t.action)
    }

    // ---------- afterContribution ----------

    @Test fun aporteConcluiuAgora_stageComConfete() {
        val (tip, stage) = PerdidinhoBrain.afterContribution(goal(4, "1000", "1000", "Viagem"), bd("200"))
        assertNull(tip)
        assertNotNull(stage)
        stage!!
        assertEquals("meta-concluida:4", stage.id)
        assertEquals(StageTone.Great, stage.tone)
        assertEquals(Mood.Happy, stage.mood)
        assertTrue(stage.lines.size in 2..3)
        assertTrue(stage.lines[0].text.contains("Viagem"))
        assertTrue(stage.lines.any { it.text.contains("próximo objetivo") })
    }

    @Test fun aporteNaoConcluiu_tipComFaltaEPorcentagem() {
        val (tip, stage) = PerdidinhoBrain.afterContribution(goal(4, "820", "1000", "Viagem"), bd("120"))
        assertNull(stage)
        tip!!
        assertEquals(TipLevel.Good, tip.level)
        assertTrue(tip.text, tip.text.contains("R$\u00A0120,00") && tip.text.contains("R$\u00A0180,00") && tip.text.contains("82%"))
    }

    @Test fun aporteEmObjetivoJaConcluido_semNovaComemoracao() {
        val (tip, stage) = PerdidinhoBrain.afterContribution(goal(4, "1100", "1000"), bd("50"))
        assertNull(stage)
        assertNotNull(tip)
    }

    @Test fun aporte_porcentagemNaoArredondaPara100() {
        val (tip, _) = PerdidinhoBrain.afterContribution(goal(4, "999.99", "1000"), bd("10"))
        assertTrue(tip!!.text, tip.text.contains("99%"))
    }

    // ---------- monthStage ----------

    @Test fun stage_mesEstourado_calmo() {
        val s = snap(income = "1000", categories = listOf(cat("LAZER", "1300", null)))
        val st = PerdidinhoBrain.monthStage(s)!!
        assertEquals(StageTone.Calm, st.tone)
        assertEquals("mes-estourado:2026-11", st.id)
        assertEquals(2, st.lines.size)
        assertTrue(st.lines[0].text.contains("R$\u00A0300,00"))
    }

    @Test fun stage_mesControladoDepoisDo25() {
        val s = snap(today = LocalDate.of(2026, 11, 26))
        val st = PerdidinhoBrain.monthStage(s)!!
        assertEquals(StageTone.Great, st.tone)
        assertEquals("mes-controlado:2026-11", st.id)
        assertTrue(st.lines[0].text, st.lines[0].text.contains("4 dias") && st.lines[0].text.contains("R$\u00A02.500,00"))
    }

    @Test fun stage_nulaNosCasosComuns() {
        assertNull(PerdidinhoBrain.monthStage(snap())) // dia 15
        assertNull(PerdidinhoBrain.monthStage(snap(today = LocalDate.of(2026, 11, 26), categories = listOf(cat("LAZER", "200", "100")))))
        assertNull(PerdidinhoBrain.monthStage(snap(today = LocalDate.of(2026, 11, 26), categories = emptyList())))
        assertNull(PerdidinhoBrain.monthStage(snap(income = "0", categories = listOf(cat("LAZER", "200", null)))))
        // gastou 95% da renda: não é mês "bem controlado"
        assertNull(PerdidinhoBrain.monthStage(snap(income = "1000", today = LocalDate.of(2026, 11, 26), categories = listOf(cat("OUTROS", "950", null)))))
    }

    @Test fun stage_ultimoDia() {
        val st = PerdidinhoBrain.monthStage(snap(today = LocalDate.of(2026, 11, 30)))!!
        assertTrue(st.lines[0].text.startsWith("É o último dia"))
    }

    // ---------- welcomeStage ----------

    @Test fun boasVindas_tresLinhasComNome() {
        val st = PerdidinhoBrain.welcomeStage("  Ana Souza ")
        assertEquals(StageTone.Great, st.tone)
        assertEquals(3, st.lines.size)
        assertEquals("Oi, Ana! Eu sou o Perdidinho.", st.lines[0].title)
        assertTrue(st.lines[2].text.contains("Perfil"))
        assertEquals("Oi! Eu sou o Perdidinho.", PerdidinhoBrain.welcomeStage("").lines[0].title)
    }

    // ---------- screenTips ----------

    @Test fun telas_doisATresDicasCurtasComIdsUnicos() {
        val all = PerdidinhoScreen.entries.flatMap { screen ->
            val tips = PerdidinhoBrain.screenTips(screen)
            assertTrue("$screen: ${tips.size}", tips.size in 2..3)
            tips
        }
        assertEquals(all.size, all.map { it.id }.toSet().size)
        all.forEach {
            assertTrue(it.title, it.title.length <= 30)
            assertTrue(it.text, it.text.length <= 140)
        }
    }

    @Test fun telas_conteudoEsperado() {
        assertTrue(PerdidinhoBrain.screenTips(PerdidinhoScreen.Expenses).any { it.text.contains("fileira de meses") })
        assertTrue(PerdidinhoBrain.screenTips(PerdidinhoScreen.NewExpense).any { it.text.contains("\"Hoje\"") && it.text.contains("\"Ontem\"") })
        val sim = PerdidinhoBrain.screenTips(PerdidinhoScreen.Simulate)
        assertTrue(sim.any { it.title.contains("prazo") })
        assertTrue(sim.any { it.title.contains("ao vivo") })
    }

    @Test fun textosCurtos_nasFalasDoMes() {
        val s = snap(
            income = "1000",
            categories = listOf(cat("ALIMENTACAO", "1200", "600", "Alimentação"), cat("TRANSPORTE", "95", "100", "Transporte")),
            goals = listOf(goal(1, "950", "1000", "Viagem")),
        )
        val stages = listOfNotNull(PerdidinhoBrain.monthStage(s), PerdidinhoBrain.welcomeStage("Ana"),
            PerdidinhoBrain.afterContribution(goal(1, "1000", "1000", "Viagem"), bd("50")).second)
        (PerdidinhoBrain.monthTips(s) + PerdidinhoBrain.monthTips(snap(income = "0", categories = emptyList(), goals = emptyList())))
            .forEach {
                assertTrue(it.title, it.title.length <= 32)
                assertTrue(it.text, it.text.length <= 140)
            }
        stages.flatMap { it.lines }.forEach {
            assertTrue(it.title, it.title.length <= 32)
            assertTrue(it.text, it.text.length <= 140)
        }
    }

    // ---------- dados novos: mês anterior, despesas, previsão e simulações ----------

    private val oct = YearMonth.of(2026, 10)

    private fun exp(description: String, amount: String, day: Int = 5, month: Int = 11) =
        ExpenseItem(description, "OUTROS", "Outros", LocalDate.of(2026, month, day), bd(amount))

    private fun fgoal(id: Long, current: String, target: String, monthly: String?, forecast: YearMonth?, name: String = "Meta $id") =
        GoalStatus(id, name, bd(current), bd(target), monthly?.let(::bd), forecast)

    private fun sim(id: Long, monthly: String, months: Int, result: String, initial: String = "0") =
        SimulationItem(id, bd(initial), bd(monthly), months, bd(result))

    // Mês anterior

    @Test fun mesAnterior_sobrouEGastandoMenos_good() {
        // outubro: sobraram 800; novembro dia 15/30: 500 gastos vs 1100 × 15/30 = 550 → menos de 90%
        val s = snap(categories = listOf(cat("OUTROS", "450", null))).copy(previousMonth = MonthSummary(oct, bd("3000"), bd("2200")))
        val t = PerdidinhoBrain.monthTips(s).first { it.id == "mes-anterior" }
        assertEquals(TipLevel.Good, t.level)
        assertEquals(Mood.Happy, t.mood)
        assertEquals("No mês passado sobraram R$\u00A0800. Neste, você está gastando menos até agora. Boa!", t.text)
    }

    @Test fun mesAnterior_mesmoRitmoDentroDaMargem() {
        // ritmo esperado 1100 (2200 × 15/30); 1000 é 90,9% e 1210 é exatamente 110%: "mesmo ritmo"
        listOf("1000", "1210").forEach { spent ->
            val s = snap(categories = listOf(cat("OUTROS", spent, null))).copy(previousMonth = MonthSummary(oct, bd("3000"), bd("2200")))
            val t = PerdidinhoBrain.monthTips(s).first { it.id == "mes-anterior" }
            assertEquals(TipLevel.Info, t.level)
            assertTrue(t.text, t.text.contains("mesmo ritmo"))
            assertNull(t.action)
        }
    }

    @Test fun mesAnterior_maisRapido_infoComAcao() {
        // 1300 > 1210; ainda não é "ritmo" (43% da renda)
        val s = snap(categories = listOf(cat("OUTROS", "1300", null))).copy(previousMonth = MonthSummary(oct, bd("3000"), bd("2200")))
        val t = PerdidinhoBrain.monthTips(s).first { it.id == "mes-anterior" }
        assertEquals(TipLevel.Info, t.level)
        assertTrue(t.text, t.text.contains("mais rápidos"))
        assertEquals(PerdidinhoAction.OpenExpenses, t.action)
    }

    @Test fun mesAnterior_semRendaNoMesPassado_comparaSoGastos() {
        val s = snap(categories = listOf(cat("OUTROS", "400", null))).copy(previousMonth = MonthSummary(oct, bd("0"), bd("2300")))
        val t = PerdidinhoBrain.monthTips(s).first { it.id == "mes-anterior" }
        assertTrue(t.text, t.text.startsWith("No mês passado você gastou R$\u00A02.300."))
    }

    @Test fun mesAnterior_gastosPassaramOuZeraramARenda() {
        val over = snap(categories = listOf(cat("OUTROS", "400", null))).copy(previousMonth = MonthSummary(oct, bd("2000"), bd("2300")))
        assertTrue(PerdidinhoBrain.monthTips(over).first { it.id == "mes-anterior" }.text.contains("passaram R$\u00A0300 da renda"))
        val zero = over.copy(previousMonth = MonthSummary(oct, bd("2300"), bd("2300")))
        assertTrue(PerdidinhoBrain.monthTips(zero).first { it.id == "mes-anterior" }.text.contains("renda foi toda usada"))
    }

    @Test fun mesAnterior_limitesEAusencia() {
        val prev = MonthSummary(oct, bd("3000"), bd("2200"))
        val base = snap(categories = listOf(cat("OUTROS", "450", null)))
        // sem previousMonth
        assertFalse(ids(PerdidinhoBrain.monthTips(base)).contains("mes-anterior"))
        // antes do dia 15
        assertFalse(ids(PerdidinhoBrain.monthTips(base.copy(previousMonth = prev, today = LocalDate.of(2026, 11, 14)))).contains("mes-anterior"))
        // mês que não é o anterior
        assertFalse(ids(PerdidinhoBrain.monthTips(base.copy(previousMonth = prev.copy(month = YearMonth.of(2026, 9))))).contains("mes-anterior"))
        // nada gasto no mês passado ou neste
        assertFalse(ids(PerdidinhoBrain.monthTips(base.copy(previousMonth = prev.copy(spent = bd("0"))))).contains("mes-anterior"))
        assertFalse(ids(PerdidinhoBrain.monthTips(base.copy(previousMonth = prev, categories = emptyList()))).contains("mes-anterior"))
        // mês estourado: já há alerta
        val over = snap(income = "1000", categories = listOf(cat("OUTROS", "1200", null))).copy(previousMonth = prev)
        assertFalse(ids(PerdidinhoBrain.monthTips(over)).contains("mes-anterior"))
        // "mais rápido" junto com o aviso de ritmo seria repetitivo
        val fast = snap(income = "1000", categories = listOf(cat("OUTROS", "700", null))).copy(previousMonth = MonthSummary(oct, bd("1000"), bd("800")))
        val fastIds = ids(PerdidinhoBrain.monthTips(fast))
        assertTrue(fastIds.contains("ritmo"))
        assertFalse(fastIds.contains("mes-anterior"))
    }

    // Maior gasto

    @Test fun maiorGasto_relevanteDepoisDaPrimeiraSemana() {
        val s = snap().copy(expenses = listOf(exp("Aluguel", "1200", 1), exp("Mercado", "500", 3), exp("Farmácia", "300", 4)))
        val t = PerdidinhoBrain.monthTips(s).first { it.id == "maior-gasto" }
        assertEquals(TipLevel.Info, t.level)
        assertEquals(PerdidinhoAction.OpenExpenses, t.action)
        assertEquals("Seu maior gasto foi Aluguel, R$\u00A01.200 (60% do que saiu no mês).", t.text)
    }

    @Test fun maiorGasto_limites() {
        val three = listOf(exp("Aluguel", "1200", 1), exp("Mercado", "500", 3), exp("Farmácia", "300", 4))
        // dia 7: ainda primeira semana; dia 8 já fala
        assertFalse(ids(PerdidinhoBrain.monthTips(snap(today = LocalDate.of(2026, 11, 7)).copy(expenses = three))).contains("maior-gasto"))
        assertTrue(ids(PerdidinhoBrain.monthTips(snap(today = LocalDate.of(2026, 11, 8)).copy(expenses = three))).contains("maior-gasto"))
        // só 2 despesas: nada
        assertFalse(ids(PerdidinhoBrain.monthTips(snap().copy(expenses = three.take(2)))).contains("maior-gasto"))
        // 25% exatos conta; abaixo não
        val even = listOf(exp("A", "25"), exp("B", "25"), exp("C", "25"), exp("D", "25"))
        assertTrue(ids(PerdidinhoBrain.monthTips(snap().copy(expenses = even))).contains("maior-gasto"))
        val flat = (1..5).map { exp("Item $it", "20") }
        assertFalse(ids(PerdidinhoBrain.monthTips(snap().copy(expenses = flat))).contains("maior-gasto"))
        // despesas de outro mês são ignoradas
        val other = three.map { it.copy(date = LocalDate.of(2026, 10, 10)) }
        assertFalse(ids(PerdidinhoBrain.monthTips(snap().copy(expenses = other))).contains("maior-gasto"))
    }

    // Gasto repetido

    @Test fun gastoRepetido_ignoraMaiusculasAcentosEEspacos() {
        val s = snap().copy(
            expenses = listOf(
                exp("Uber", "25", 2), exp("UBER ", "30", 4), exp("ubér", "35", 6), exp(" U ber", "40", 8),
                exp("uber", "20", 10), exp("Uber", "30", 12), exp("Padaria", "15", 3),
            ),
        )
        val t = PerdidinhoBrain.monthTips(s).first { it.id.startsWith("gasto-repetido:") }
        assertEquals("gasto-repetido:uber", t.id)
        assertEquals(TipLevel.Info, t.level)
        assertEquals(PerdidinhoAction.OpenExpenses, t.action)
        assertTrue(t.text, t.text.startsWith("Uber apareceu 6 vezes este mês: R$\u00A0180 no total."))
    }

    @Test fun gastoRepetido_limiteDeQuatroEMaiorTotal() {
        val three = (1..3).map { exp("Café", "8", it) }
        assertTrue(ids(PerdidinhoBrain.monthTips(snap().copy(expenses = three))).none { it.startsWith("gasto-repetido:") })
        // dois grupos com 4+: fica o de maior total, só uma fala
        val s = snap().copy(expenses = (1..5).map { exp("Café", "8", it) } + (1..4).map { exp("iFood", "40", it) })
        val rep = PerdidinhoBrain.monthTips(s).filter { it.id.startsWith("gasto-repetido:") }
        assertEquals(listOf("gasto-repetido:ifood"), rep.map { it.id })
        // descrição em branco não forma grupo
        val blank = (1..5).map { exp("  ", "10", it) }
        assertTrue(ids(PerdidinhoBrain.monthTips(snap().copy(expenses = blank))).none { it.startsWith("gasto-repetido:") })
    }

    // Previsão das metas

    @Test fun previsao_dizQuandoTerminaEQuantoAdiantaComMais20() {
        // hoje nov/2026; faltam 3000; aporte 100 → previsão (API) mar/2029.
        // +20% = 20 → sobe para R$\u00A020; 3000 ÷ 120 = 25 meses → dez/2028
        val g = fgoal(9, "0", "3000", "100", YearMonth.of(2029, 3), "Viagem Europa")
        val t = PerdidinhoBrain.monthTips(snap(goals = listOf(g))).first { it.id == "previsao:9" }
        assertEquals(TipLevel.Info, t.level)
        assertEquals(PerdidinhoAction.OpenGoal(9), t.action)
        assertEquals("No ritmo planejado, \"Viagem Europa\" chega lá em Março 2029. Com +R$\u00A020 por mês, em Dezembro 2028.", t.text)
    }

    @Test fun previsao_aumentoArredondaParaCimaEmDezenas() {
        // aporte 333 → 20% = 66,60 → R$\u00A070; faltam 4000 ÷ 403 = 9,9 → 10 meses → set/2027
        val g = fgoal(2, "1000", "5000", "333", YearMonth.of(2028, 1))
        val t = PerdidinhoBrain.monthTips(snap(goals = listOf(g))).first { it.id == "previsao:2" }
        assertTrue(t.text, t.text.endsWith("Com +R$\u00A070 por mês, em Setembro 2027."))
    }

    @Test fun previsao_semAdiantarSoDizAData() {
        // previsão da API já é mais cedo que a conta com aumento: fala só a data
        val g = fgoal(2, "0", "1000", "500", YearMonth.of(2026, 12))
        val t = PerdidinhoBrain.monthTips(snap(goals = listOf(g))).first { it.id == "previsao:2" }
        assertEquals("No ritmo planejado, \"Meta 2\" chega lá em Dezembro 2026.", t.text)
        val now = fgoal(2, "0", "1000", "500", YearMonth.of(2026, 11))
        assertTrue(PerdidinhoBrain.monthTips(snap(goals = listOf(now))).first { it.id == "previsao:2" }.text.contains("ainda este mês"))
    }

    @Test fun previsao_escolheOQueTerminaPrimeiro() {
        val s = snap(
            goals = listOf(
                fgoal(1, "500", "1000", "50", YearMonth.of(2027, 9)),
                fgoal(2, "100", "1000", "300", YearMonth.of(2027, 2)),
                fgoal(3, "0", "1000", null, YearMonth.of(2026, 12)), // sem aporte: fora
            ),
        )
        assertEquals(listOf("previsao:2"), ids(PerdidinhoBrain.monthTips(s)).filter { it.startsWith("previsao:") })
    }

    @Test fun previsao_ausenteSemDadosOuQuaseConcluido() {
        fun none(vararg g: GoalStatus) =
            assertTrue(ids(PerdidinhoBrain.monthTips(snap(goals = g.toList()))).none { it.startsWith("previsao:") })
        none(fgoal(1, "0", "1000", null, YearMonth.of(2027, 5)))
        none(fgoal(1, "0", "1000", "100", null))
        none(fgoal(1, "0", "1000", "0", YearMonth.of(2027, 5)))
        none(fgoal(1, "1000", "1000", "100", YearMonth.of(2027, 5))) // concluído
        none(fgoal(1, "0", "1000", "100", YearMonth.of(2026, 10))) // previsão no passado
        none(fgoal(1, "900", "1000", "100", YearMonth.of(2026, 12))) // 90%: "Falta pouco" já fala
    }

    // Simulações salvas

    @Test fun simulacao_alcancaObjetivo_good() {
        val s = snap(goals = listOf(goal(1, "100", "1000"), goal(7, "0", "10000", "Viagem Europa"), goal(8, "0", "20000")))
            .copy(savedSimulations = listOf(sim(42, "300", 36, "12000"), sim(41, "1000", 60, "70000")))
        val t = PerdidinhoBrain.monthTips(s).first { it.id.startsWith("simulacao-objetivo:") }
        // a mais recente (42) alcança 1000 e 10000, não 20000: fica a maior meta alcançada
        assertEquals("simulacao-objetivo:42:7", t.id)
        assertEquals(TipLevel.Good, t.level)
        assertEquals(PerdidinhoAction.OpenGoal(7), t.action)
        assertEquals("Guardando R$\u00A0300/mês, você chega a R$\u00A012.000 em 36 meses. Dá para \"Viagem Europa\"!", t.text)
    }

    @Test fun simulacao_resultadoIgualAMetaConta_menorNao() {
        val exact = snap(goals = listOf(goal(1, "0", "1200"))).copy(savedSimulations = listOf(sim(1, "100", 12, "1200")))
        assertTrue(ids(PerdidinhoBrain.monthTips(exact)).contains("simulacao-objetivo:1:1"))
        val short = exact.copy(savedSimulations = listOf(sim(1, "100", 12, "1199.99")))
        val tips = ids(PerdidinhoBrain.monthTips(short))
        assertTrue(tips.none { it.startsWith("simulacao-objetivo:") || it.startsWith("simular:") })
        // objetivo concluído não conta
        val done = exact.copy(goals = listOf(goal(1, "1200", "1200")))
        assertTrue(ids(PerdidinhoBrain.monthTips(done)).none { it.startsWith("simulacao-objetivo:") })
        // 1 mês no singular
        val one = exact.copy(savedSimulations = listOf(sim(2, "1200", 1, "1200")))
        assertTrue(PerdidinhoBrain.monthTips(one).first { it.id == "simulacao-objetivo:2:1" }.text.contains("em 1 mês."))
    }

    @Test fun simular_semSimulacao_soNaSegundaComIdDaSemana() {
        val monday = LocalDate.of(2026, 11, 16)
        assertEquals(DayOfWeek.MONDAY, monday.dayOfWeek)
        val t = PerdidinhoBrain.monthTips(snap(today = monday)).first { it.id.startsWith("simular:") }
        assertEquals("simular:2026-W47", t.id)
        assertEquals(TipLevel.Info, t.level)
        assertEquals(PerdidinhoAction.OpenSimulate, t.action)
        assertEquals("simular:2026-W48", PerdidinhoBrain.monthTips(snap(today = monday.plusDays(7))).first { it.id.startsWith("simular:") }.id)
        // outros dias da semana: nada
        (1L..6L).forEach { d ->
            assertTrue(ids(PerdidinhoBrain.monthTips(snap(today = monday.plusDays(d)))).none { it.startsWith("simular:") })
        }
        // sem objetivo aberto: nada
        assertTrue(ids(PerdidinhoBrain.monthTips(snap(today = monday, goals = emptyList()))).none { it.startsWith("simular:") })
    }

    // Ordem e limite

    @Test fun limiteDeSeisFalas_alertasPrimeiroENovasCortadasAntes() {
        val s = snap(
            income = "1000",
            categories = listOf(cat("LAZER", "800", "300"), cat("ALIMENTACAO", "500", "200"), cat("SAUDE", "95", "100"), cat("EDUCACAO", "92", "100")),
            goals = listOf(fgoal(1, "0", "5000", "100", YearMonth.of(2030, 12))),
            today = LocalDate.of(2026, 11, 16),
        ).copy(
            previousMonth = MonthSummary(oct, bd("3000"), bd("2000")),
            expenses = (1..5).map { exp("Uber", "20", it) } + exp("Aluguel", "900", 1),
            savedSimulations = listOf(sim(1, "100", 60, "6000")),
        )
        val tips = PerdidinhoBrain.monthTips(s)
        assertEquals(6, tips.size)
        val levels = tips.map { it.level.ordinal }
        assertEquals(levels.sorted(), levels)
        assertEquals(
            listOf("passou-renda", "categoria-acima:LAZER", "categoria-acima:ALIMENTACAO", "categoria-perto:SAUDE", "categoria-perto:EDUCACAO", "previsao:1"),
            ids(tips),
        )
    }

    @Test fun ordemDasNovas_infoAntesDeGood() {
        val s = snap(
            goals = listOf(fgoal(1, "0", "5000", "100", YearMonth.of(2030, 12))),
            categories = listOf(cat("OUTROS", "300", null)),
        ).copy(
            previousMonth = MonthSummary(oct, bd("3000"), bd("2000")),
            expenses = (1..4).map { exp("Uber", "20", it) } + exp("Aluguel", "220", 1),
            savedSimulations = listOf(sim(1, "100", 60, "6000")),
        )
        val tips = PerdidinhoBrain.monthTips(s)
        assertTrue(tips.size <= 6)
        val levels = tips.map { it.level.ordinal }
        assertEquals(levels.sorted(), levels)
        assertEquals(listOf("aporte:1", "previsao:1", "gasto-repetido:uber", "maior-gasto", "tudo-certo", "mes-anterior"), ids(tips))
        assertFalse(ids(tips).contains("simulacao-objetivo:1:1")) // cortada pelo limite
    }

    @Test fun novasFalas_textosCurtosComNomesLongos() {
        val long = "Viagem para a Europa com toda a família em 2030"
        val s = snap(
            income = "100000",
            categories = listOf(cat("OUTROS", "90000", null)),
            goals = listOf(fgoal(1, "0", "100000", "1000", YearMonth.of(2035, 9), long)),
            today = LocalDate.of(2026, 11, 30),
        ).copy(
            previousMonth = MonthSummary(oct, bd("10000"), bd("20000")),
            expenses = (1..12).map { exp("Assinatura de streaming de filmes e séries", "1000", it) } + exp("Aluguel muito caro do apartamento grande", "90000", 1),
            savedSimulations = listOf(sim(1, "1000", 120, "120000")),
        )
        val tips = PerdidinhoBrain.monthTips(s) +
            PerdidinhoBrain.monthTips(snap(today = LocalDate.of(2026, 11, 16), goals = listOf(goal(1, "0", "1000", long))))
        val newOnes = tips.filter { t -> listOf("previsao:", "gasto-repetido:", "maior-gasto", "mes-anterior", "simula").any { t.id.startsWith(it) } }
        assertTrue(newOnes.size >= 4)
        newOnes.forEach {
            assertTrue(it.title, it.title.length <= 30)
            assertTrue(it.text, it.text.length <= 140)
            assertFalse(it.text, it.text.contains(long))
        }
    }

    @Test fun telas_simularEObjetivosFalamDasLigacoes() {
        assertTrue(PerdidinhoBrain.screenTips(PerdidinhoScreen.Goals).any { it.text.contains("simulação") })
        assertTrue(PerdidinhoBrain.screenTips(PerdidinhoScreen.Simulate).any { it.text.contains("objetivo") })
    }
}
