package com.unasp.sobra.perdidinho

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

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
        assertTrue(t.text, t.text.contains("R$ 250,50"))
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
        assertTrue(a.text, a.text.contains("R$ 900,00") && a.text.contains("R$ 600,00") && a.text.contains("R$ 300,00"))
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
        assertTrue(near[1].text, near[1].text.contains("90%") && near[1].text.contains("R$ 100,00"))
        assertTrue(ids(tips).none { it.startsWith("categoria-acima:") })
    }

    @Test fun aporte_metadeArredondadaParaBaixoEmDezenas() {
        // sobra 3000 - 1135 = 1865 → metade 932,50 → R$ 930
        val s = snap(categories = listOf(cat("MORADIA", "1135", null)), goals = listOf(goal(12, "0", "5000")))
        val t = PerdidinhoBrain.monthTips(s).first { it.id == "aporte:12" }
        assertTrue(t.text, t.text.contains("R$ 930,00"))
        assertTrue(t.text, t.text.contains("R$ 1.865,00"))
        assertEquals(PerdidinhoAction.OpenGoal(12), t.action)
        assertTrue(t.level == TipLevel.Info || t.level == TipLevel.Good)
    }

    @Test fun aporte_minimoDeDezReais() {
        // sobra 12 → metade 6 → sobe para 10
        val s = snap(income = "1000", categories = listOf(cat("OUTROS", "988", null)), today = LocalDate.of(2026, 11, 29))
        val t = PerdidinhoBrain.monthTips(s).first { it.id.startsWith("aporte:") }
        assertTrue(t.text, t.text.contains("mandar R$ 10,00"))
    }

    @Test fun aporte_sobraMenorQueDez_naoSugere() {
        val s = snap(income = "1000", categories = listOf(cat("OUTROS", "992", null)), today = LocalDate.of(2026, 11, 29))
        assertTrue(ids(PerdidinhoBrain.monthTips(s)).none { it.startsWith("aporte:") })
    }

    @Test fun aporte_naoPassaDoQueFalta() {
        // metade de 2500 = 1250, mas faltam 333,33
        val s = snap(goals = listOf(goal(3, "666.67", "1000")))
        val t = PerdidinhoBrain.monthTips(s).first { it.id == "aporte:3" }
        assertTrue(t.text, t.text.contains("Com R$ 333,33 você conclui"))
    }

    @Test fun aporte_depoisDoDia25SugereParteMaior() {
        // sobra 2500; dia 26 → 75% = 1875 → 1870
        val s = snap(goals = listOf(goal(1, "0", "10000")), today = LocalDate.of(2026, 11, 26))
        val t = PerdidinhoBrain.monthTips(s).first { it.id == "aporte:1" }
        assertTrue(t.text, t.text.contains("R$ 1.870,00"))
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
        assertTrue(fp[0].text, fp[0].text.contains("R$ 100,00"))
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
        assertTrue(good.text, good.text.contains("R$ 2.500,00"))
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
        assertTrue(tips.last().text.contains("R$ 3.000,00"))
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
        assertTrue(t.text, t.text.contains("R$ 30,00"))
    }

    @Test fun despesa_jaEstavaAcimaDaRenda_naoRepeteAlerta() {
        val s = snap(income = "1000", categories = listOf(cat("LAZER", "1100", null)))
        val t = PerdidinhoBrain.afterExpense(s, "LAZER", bd("50"), mid)
        assertEquals("despesa-anotada", t.id)
        assertTrue(t.text, t.text.contains("R$ 150,00"))
    }

    @Test fun despesa_categoriaPassouDaEstimativaAgora() {
        val s = snap(categories = listOf(cat("ALIMENTACAO", "550", "600", "Alimentação")))
        val t = PerdidinhoBrain.afterExpense(s, "ALIMENTACAO", bd("100"), mid)
        assertEquals("despesa-categoria-acima:ALIMENTACAO", t.id)
        assertEquals(TipLevel.Warning, t.level)
        assertTrue(t.text, t.text.contains("R$ 650,00") && t.text.contains("R$ 600,00"))
    }

    @Test fun despesa_categoriaChegouA90() {
        val s = snap(categories = listOf(cat("LAZER", "80", "100")))
        val t = PerdidinhoBrain.afterExpense(s, "LAZER", bd("12"), mid)
        assertEquals("despesa-categoria-perto:LAZER", t.id)
        assertEquals(TipLevel.Info, t.level)
        assertTrue(t.text, t.text.contains("92%"))
    }

    @Test fun despesa_normal_anotadoComSobra() {
        val s = snap(categories = listOf(cat("MORADIA", "500", "1000")))
        val t = PerdidinhoBrain.afterExpense(s, "MORADIA", bd("100"), mid)
        assertEquals("despesa-anotada", t.id)
        assertEquals(TipLevel.Good, t.level)
        assertEquals("Anotado!", t.title)
        assertTrue(t.text, t.text.contains("R$ 2.400,00"))
    }

    @Test fun despesa_rendaTemPrioridadeSobreCategoria() {
        val s = snap(income = "1000", categories = listOf(cat("LAZER", "90", "100"), cat("MORADIA", "880", null)))
        assertEquals("despesa-passou-renda", PerdidinhoBrain.afterExpense(s, "LAZER", bd("50"), mid).id)
    }

    @Test fun despesa_categoriaDesconhecida_semExcecao() {
        val s = snap()
        val t = PerdidinhoBrain.afterExpense(s, "NAO_EXISTE", bd("10"), mid)
        assertEquals("despesa-anotada", t.id)
        assertTrue(t.text, t.text.contains("R$ 2.490,00"))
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
        assertTrue(tip.text, tip.text.contains("R$ 120,00") && tip.text.contains("R$ 180,00") && tip.text.contains("82%"))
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
        assertTrue(st.lines[0].text.contains("R$ 300,00"))
    }

    @Test fun stage_mesControladoDepoisDo25() {
        val s = snap(today = LocalDate.of(2026, 11, 26))
        val st = PerdidinhoBrain.monthStage(s)!!
        assertEquals(StageTone.Great, st.tone)
        assertEquals("mes-controlado:2026-11", st.id)
        assertTrue(st.lines[0].text, st.lines[0].text.contains("4 dias") && st.lines[0].text.contains("R$ 2.500,00"))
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
}
