package com.unasp.sobra.screenshots

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.unasp.sobra.R
import com.unasp.sobra.data.CreditCardCatalog
import com.unasp.sobra.data.DemoData
import com.unasp.sobra.domain.Bill
import com.unasp.sobra.domain.BillStatus
import com.unasp.sobra.domain.BudgetLevel
import com.unasp.sobra.domain.BudgetUsage
import com.unasp.sobra.domain.MarketRates
import com.unasp.sobra.domain.MonthForecast
import com.unasp.sobra.perdidinho.Achievement
import com.unasp.sobra.perdidinho.MonthComparison
import com.unasp.sobra.perdidinho.MonthSummary
import com.unasp.sobra.perdidinho.Mood
import com.unasp.sobra.perdidinho.SaverLevel
import com.unasp.sobra.perdidinho.Tip
import com.unasp.sobra.perdidinho.TipLevel
import com.unasp.sobra.ui.model.Category
import com.unasp.sobra.ui.model.CategoryBudget
import com.unasp.sobra.ui.model.Expense
import com.unasp.sobra.ui.perdidinho.HubTab
import com.unasp.sobra.ui.perdidinho.PerdidinhoFloating
import com.unasp.sobra.ui.perdidinho.PreviewHubAnswered
import com.unasp.sobra.ui.perdidinho.PreviewHubOffers
import com.unasp.sobra.ui.perdidinho.PreviewHubRunning
import com.unasp.sobra.ui.perdidinho.PreviewLevel
import com.unasp.sobra.ui.perdidinho.PreviewTips
import com.unasp.sobra.ui.perdidinho.SaverLevelCard
import com.unasp.sobra.ui.perdidinho.StyleSheetContent
import com.unasp.sobra.ui.perdidinho.TipsSheetContent
import com.unasp.sobra.ui.screens.auth.LoginScreen
import com.unasp.sobra.ui.screens.auth.RecoverPasswordScreen
import com.unasp.sobra.ui.screens.auth.RegisterScreen
import com.unasp.sobra.ui.screens.bills.BillFormScreen
import com.unasp.sobra.ui.screens.bills.BillsScreen
import com.unasp.sobra.ui.screens.cards.CardAdvisorScreen
import com.unasp.sobra.ui.screens.cards.CardTab
import com.unasp.sobra.ui.screens.expenses.ExpensesScreen
import com.unasp.sobra.ui.screens.expenses.NewExpenseScreen
import com.unasp.sobra.ui.screens.goals.GoalDetailScreen
import com.unasp.sobra.ui.screens.goals.GoalsScreen
import com.unasp.sobra.ui.screens.goals.NewGoalScreen
import com.unasp.sobra.ui.screens.home.HomeScreen
import com.unasp.sobra.ui.screens.invest.InvestScreen
import com.unasp.sobra.ui.screens.invest.RatesState
import com.unasp.sobra.ui.screens.onboarding.OnboardingPage
import com.unasp.sobra.ui.screens.onboarding.OnboardingPages
import com.unasp.sobra.ui.screens.onboarding.SplashScreen
import com.unasp.sobra.ui.screens.profile.AchievementsScreen
import com.unasp.sobra.ui.screens.profile.DeleteAccountDialog
import com.unasp.sobra.ui.screens.profile.ProfileScreen
import com.unasp.sobra.ui.screens.setup.CategoriesScreen
import com.unasp.sobra.ui.screens.setup.CurrentCardScreen
import com.unasp.sobra.ui.screens.setup.IncomeScreen
import com.unasp.sobra.ui.screens.simulate.SavedSimulationsScreen
import com.unasp.sobra.ui.screens.simulate.SimulateScreen
import com.unasp.sobra.ui.screens.simulate.SimulationResultScreen
import com.unasp.sobra.ui.screens.states.ConfirmationModal
import com.unasp.sobra.ui.screens.states.ErrorScreen
import com.unasp.sobra.ui.screens.states.HomeSkeletonScreen
import com.unasp.sobra.ui.screens.states.SessionExpiredScreen
import com.unasp.sobra.ui.screens.summary.BillsRecap
import com.unasp.sobra.ui.screens.summary.GoalSaving
import com.unasp.sobra.ui.screens.summary.MonthReport
import com.unasp.sobra.ui.screens.summary.MonthSummaryScreen
import com.unasp.sobra.ui.screens.summary.TopCategory
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.theme.SobraColors
import com.unasp.sobra.ui.theme.SobraTheme
import com.unasp.sobra.ui.viewmodel.Load
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.math.BigDecimal
import java.time.Duration
import java.time.LocalDate
import java.time.YearMonth

/**
 * Capturas de TODAS as telas do app, desenhadas no JVM (Robolectric + Roborazzi), sem emulador.
 *
 * Cada @Test gera um PNG com o nome da tela (home.png, gastos.png...). Não mude os nomes das
 * funções nem dos arquivos: o redesign roda este mesmo teste para gerar o "depois" e comparar
 * lado a lado com o "antes" (docs/redesign/antes). Veja docs/redesign/COMO-CAPTURAR.md.
 *
 * Tela de celular: 393 x 852 dp em xxhdpi (1179 x 2556 px). As telas longas têm também uma
 * versão "-completa" numa tela mais alta, para mostrar o conteúdo que fica abaixo da dobra.
 *
 * Dados: um mesmo usuário pt-BR (renda R$ 5.200, gastos R$ 3.480, disponível R$ 1.720).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = PHONE)
class ScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    // ------------------------------------------------------------------ auth

    @Test fun login() = snap("login") {
        LoginScreen(
            email = "lucas@email.com", onEmailChange = {}, password = "segredo123", onPasswordChange = {},
            passwordVisible = false, onTogglePasswordVisibility = {},
            onBack = {}, onForgotPassword = {}, onLogin = {}, onCreateAccount = {},
        )
    }

    @Test fun loginErro() = snap("login-erro") {
        LoginScreen(
            email = "lucas@email.com", onEmailChange = {}, password = "errada", onPasswordChange = {},
            passwordVisible = false, onTogglePasswordVisibility = {},
            onBack = {}, onForgotPassword = {}, onLogin = {}, onCreateAccount = {},
            errorMessage = "E-mail ou senha incorretos.",
        )
    }

    @Test fun cadastro() = snap("cadastro") {
        RegisterScreen(
            name = "Lucas Costa", onNameChange = {}, email = "lucas@email.com", onEmailChange = {},
            password = "segredo123", onPasswordChange = {}, confirmPassword = "segredo123", onConfirmPasswordChange = {},
            onBack = {}, onCreateAccount = {}, onGoToLogin = {},
        )
    }

    @Test fun recuperarSenha() = snap("recuperar-senha") {
        RecoverPasswordScreen(email = "lucas@email.com", onEmailChange = {}, onBack = {}, onSend = {}, onBackToLogin = {})
    }

    // ------------------------------------------------------------------ onboarding

    @Test fun splash() = snap("splash") { SplashScreen() }

    @Test fun onboarding1() = snap("onboarding-1") { onboarding(0) }

    @Test fun onboarding2() = snap("onboarding-2") { onboarding(1) }

    @Test fun onboarding3() = snap("onboarding-3") { onboarding(2) }

    // ------------------------------------------------------------------ setup (configuração inicial)

    @Test fun setupRenda() = snap("setup-renda") {
        IncomeScreen(income = Data.income, onIncomeChange = {}, onBack = {}, onContinue = {})
    }

    @Test fun setupCartao() = snap("setup-cartao") {
        CurrentCardScreen(selectedId = "inter_gold", onSelect = {}, onBack = {}, onContinue = {}, onSkip = {})
    }

    @Test fun setupCategorias() = snap("setup-categorias") {
        CategoriesScreen(budgets = Data.budgets, onCategoryClick = {}, onBack = {}, onFinish = {}, income = Data.income)
    }

    // ------------------------------------------------------------------ home

    @Test fun home() = snap("home") { Home() }

    @Test @Config(qualifiers = PHONE_TALL)
    fun homeCompleta() = snap("home-completa") { Home() }

    @Test fun homeContaNova() = snap("home-conta-nova") {
        HomeScreen(
            userName = "Ana", avatar = R.drawable.img_avatar, income = Data.income,
            spending = emptyList(), goals = emptyList(),
            onGoalClick = {}, onSeeAllGoals = {}, onAddGoal = {}, onNotificationsClick = {}, onTabSelected = {},
            hasBills = false,
        )
    }

    @Test fun homePerdidinho() = snap("home-perdidinho") {
        Box(Modifier.fillMaxSize()) {
            Home()
            PerdidinhoFloating(
                mood = Mood.Worried,
                bubble = PreviewTips.first(),
                onTap = {}, onBubbleAction = {}, onBubbleDismiss = {},
                alignEnd = false,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = Dimens.Space16, bottom = BOTTOM_NAV_CLEARANCE),
            )
        }
    }

    // ------------------------------------------------------------------ gastos

    @Test fun gastos() = snap("gastos") {
        ExpensesScreen(month = Data.month, expenses = Data.expenses, onMonthSelected = {}, onAddExpense = {}, onTabSelected = {})
    }

    @Test fun gastosVazio() = snap("gastos-vazio") {
        ExpensesScreen(month = Data.month.plusMonths(1), expenses = emptyList(), onMonthSelected = {}, onAddExpense = {}, onTabSelected = {})
    }

    @Test fun novoGasto() = snap("novo-gasto") {
        NewExpenseScreen(
            amount = BigDecimal("120.00"), onAmountChange = {},
            description = "Supermercado do mês", onDescriptionChange = {},
            category = Category.Food, onCategorySelected = {},
            date = Data.today, onDateSelected = {}, onPickOtherDate = {},
            onClose = {}, onSave = {}, onCancel = {},
        )
    }

    @Test fun editarGasto() = snap("editar-gasto") {
        NewExpenseScreen(
            amount = BigDecimal("230.00"), onAmountChange = {},
            description = "Restaurante", onDescriptionChange = {},
            category = Category.Food, onCategorySelected = {},
            date = Data.today.minusDays(1), onDateSelected = {}, onPickOtherDate = {},
            onClose = {}, onSave = {}, onCancel = {},
            editing = true,
        )
    }

    // ------------------------------------------------------------------ objetivos

    @Test fun objetivos() = snap("objetivos") {
        GoalsScreen(DemoData.goals, onGoalClick = {}, onAddGoal = {}, onTabSelected = {})
    }

    @Test fun objetivosVazio() = snap("objetivos-vazio") {
        GoalsScreen(emptyList(), onGoalClick = {}, onAddGoal = {}, onTabSelected = {})
    }

    @Test fun novoObjetivo() = snap("novo-objetivo") {
        NewGoalScreen(
            name = "Notebook novo", onNameChange = {},
            target = BigDecimal("4500.00"), onTargetChange = {},
            months = 10, startMonth = Data.month.plusMonths(1),
            onMonthsChange = {}, onBack = {}, onCreate = {},
        )
    }

    @Test fun objetivoDetalhe() = snap("objetivo-detalhe") {
        GoalDetailScreen(
            goal = DemoData.goals[0],
            monthlyContribution = DemoData.goalMonthlyContribution,
            forecast = YearMonth.of(2028, 2),
            contributions = DemoData.contributions,
            onBack = {}, onAddContribution = {},
        )
    }

    // ------------------------------------------------------------------ simular

    @Test fun simular() = snap("simular") {
        SimulateScreen(
            initial = DemoData.simulationInitial, onInitialChange = {},
            monthly = DemoData.simulationMonthly, onMonthlyChange = {},
            months = DemoData.SIMULATION_MONTHS, onMonthsChange = {},
            onSimulate = {}, onOpenSaved = {}, onTabSelected = {},
        )
    }

    @Test fun simulacaoResultado() = snap("simulacao-resultado") {
        // Mesma regra do app (juros compostos a 0,96% ao mês): R$ 1.000 + R$ 500/mês em 24 meses = R$ 14.680,67.
        val resultado = com.unasp.sobra.domain.simulate(BigDecimal("1000.00"), BigDecimal("500.00"), 24, BigDecimal("0.0096"))
        SimulationResultScreen(resultado, onBack = {}, onSave = {}, onNewSimulation = {})
    }

    @Test fun simulacoesSalvas() = snap("simulacoes-salvas") {
        SavedSimulationsScreen(DemoData.savedSimulations, onBack = {}, onSimulationClick = {}, onTabSelected = {})
    }

    // ------------------------------------------------------------------ perfil

    @Test fun perfil() = snap("perfil") { Profile() }

    @Test @Config(qualifiers = PHONE_TALL)
    fun perfilCompleto() = snap("perfil-completo") { Profile() }

    @Test fun conquistas() = snap("conquistas") {
        AchievementsScreen(
            unlocked = setOf(Achievement.FirstExpense, Achievement.FirstGoal, Achievement.FirstContribution, Achievement.MonthInGreen),
            level = Data.level,
            onBack = {}, onTabSelected = {},
        )
    }

    /** Diálogo de verdade (janela própria): captura a tela inteira, com o Perfil atrás. */
    @Test fun excluirConta() = snapScreen("excluir-conta") {
        Profile()
        DeleteAccountDialog(
            deleting = false, passwordError = null, errorMessage = null,
            onConfirm = {}, onPasswordChange = {}, onDismiss = {},
        )
    }

    // ------------------------------------------------------------------ cartões

    @Test fun cartoes() = snap("cartoes") { Cards(CardTab.ForYou) }

    @Test @Config(qualifiers = PHONE_TALL)
    fun cartoesCompleto() = snap("cartoes-completo") { Cards(CardTab.ForYou) }

    @Test fun cartoesTodos() = snap("cartoes-todos") { Cards(CardTab.All) }

    // ------------------------------------------------------------------ investir

    @Test fun investir() = snap("investir") { Invest(RatesState.Success(Data.rates)) }

    @Test @Config(qualifiers = PHONE_TALL)
    fun investirCompleto() = snap("investir-completo") { Invest(RatesState.Success(Data.rates)) }

    @Test fun investirErro() = snap("investir-erro") { Invest(RatesState.Error) }

    // ------------------------------------------------------------------ contas do mês

    @Test fun contas() = snap("contas") {
        BillsScreen(
            month = Data.currentMonth, bills = Data.bills,
            onMonthSelected = {}, onBack = {}, onAddBill = {}, onBillClick = {}, onToggle = {}, onTabSelected = {},
        )
    }

    @Test fun contasVazio() = snap("contas-vazio") {
        BillsScreen(
            month = Data.currentMonth, bills = emptyList(),
            onMonthSelected = {}, onBack = {}, onAddBill = {}, onBillClick = {}, onToggle = {}, onTabSelected = {},
        )
    }

    @Test fun novaConta() = snap("nova-conta") {
        BillFormScreen(
            amount = BigDecimal("119.90"), onAmountChange = {},
            description = "Internet", onDescriptionChange = {},
            category = Category.Housing, onCategorySelected = {},
            dueDay = "10", onDueDayChange = {},
            onClose = {}, onSave = {}, onCancel = {},
        )
    }

    @Test fun editarConta() = snap("editar-conta") {
        BillFormScreen(
            amount = BigDecimal("186.40"), onAmountChange = {},
            description = "Luz", onDescriptionChange = {},
            category = Category.Housing, onCategorySelected = {},
            dueDay = "18", onDueDayChange = {},
            onClose = {}, onSave = {}, onCancel = {},
            editing = true,
        )
    }

    // ------------------------------------------------------------------ resumo do mês

    @Test fun resumoMes() = snap("resumo-mes") { Summary() }

    @Test @Config(qualifiers = PHONE_TALL)
    fun resumoMesCompleto() = snap("resumo-mes-completo") { Summary() }

    // ------------------------------------------------------------------ estados

    @Test fun carregando() = snap("carregando") { HomeSkeletonScreen(onTabSelected = {}) }

    @Test fun erro() = snap("erro") { ErrorScreen(onBack = {}, onRetry = {}, onTabSelected = {}) }

    @Test fun confirmacao() = snap("confirmacao") {
        Box(Modifier.fillMaxSize()) {
            Home()
            ConfirmationModal(onDismiss = {})
        }
    }

    @Test fun sessaoExpirada() = snap("sessao-expirada") { SessionExpiredScreen(onLogin = {}) }

    // ------------------------------------------------------------------ Perdidinho (mascote)

    @Test fun perdidinhoDicas() = snap("perdidinho-dicas") { TipsSheet(PreviewHubOffers, HubTab.Tips) }

    @Test fun perdidinhoDicasVazio() = snap("perdidinho-dicas-vazio") {
        TipsSheet(PreviewHubOffers, HubTab.Tips, tips = emptyList())
    }

    @Test fun perdidinhoPerguntar() = snap("perdidinho-perguntar") { TipsSheet(PreviewHubAnswered, HubTab.Ask) }

    @Test fun perdidinhoDesafios() = snap("perdidinho-desafios") { TipsSheet(PreviewHubOffers, HubTab.Challenge) }

    @Test fun perdidinhoDesafioAtivo() = snap("perdidinho-desafio-ativo") { TipsSheet(PreviewHubRunning, HubTab.Challenge) }

    @Test fun perdidinhoEstilo() = snap("perdidinho-estilo") {
        Box(Modifier.fillMaxSize()) {
            Home()
            StyleSheetContent(onDismiss = {})
        }
    }

    @Test fun perdidinhoNivel() = snap("perdidinho-nivel") {
        Column(
            Modifier
                .fillMaxSize()
                .background(SobraColors.Background)
                .padding(Dimens.Space16),
            verticalArrangement = Arrangement.spacedBy(Dimens.Space12),
        ) {
            SaverLevelCard(PreviewLevel)
            SaverLevelCard(SaverLevel(5, "Mestre da Sobra", BigDecimal("12500"), null, 1f))
        }
    }

    // =================================================================== telas compartilhadas

    @Composable
    private fun onboarding(index: Int) {
        OnboardingPage(OnboardingPages[index], pageIndex = index, pageCount = OnboardingPages.size, onSkip = {}, onNext = {})
    }

    @Composable
    private fun Home() {
        HomeScreen(
            userName = "Lucas",
            avatar = R.drawable.img_avatar,
            income = Data.income,
            spending = DemoData.homeSpending, // soma R$ 3.480
            goals = DemoData.goals,
            onGoalClick = {}, onSeeAllGoals = {}, onAddGoal = {}, onNotificationsClick = {}, onTabSelected = {},
            // Só contas em dia na tela inicial (sem o selo vermelho de "Atrasada").
            upcomingBills = Data.bills.filter { it.status == BillStatus.Upcoming || it.status == BillStatus.DueToday },
            forecast = Data.forecast,
            budgetUsages = emptyList(), // sem avisos de limite na tela inicial
            today = java.time.LocalDate.of(2026, 12, 18), // mesmo dia da previsão do mês
        )
    }

    @Composable
    private fun Profile() {
        ProfileScreen(
            initials = "LC", name = "Lucas Costa", email = "lucas@email.com",
            notificationsEnabled = true, onNotificationsChange = {}, onCardAdvisorClick = {}, onInvestClick = {},
            onPersonalDataClick = {}, onSecurityClick = {}, onAboutClick = {}, onTermsClick = {},
            onLogout = {}, onTabSelected = {},
            achievementsUnlocked = 4, achievementsTotal = Achievement.entries.size,
        )
    }

    @Composable
    private fun Cards(tab: CardTab) {
        CardAdvisorScreen(
            income = Data.income, onIncomeChange = {},
            recommendation = CreditCardCatalog.recommend(Data.income),
            tab = tab, onTabChange = {},
            onRecommend = {}, onBack = {},
            currentCardId = "inter_gold",
        )
    }

    @Composable
    private fun Invest(state: RatesState) {
        InvestScreen(amount = BigDecimal("1720.00"), onAmountChange = {}, ratesState = state, onRetry = {}, onBack = {})
    }

    @Composable
    private fun Summary() {
        MonthSummaryScreen(
            state = Load.Success(Data.report),
            months = (0 until 6).map { Data.month.minusMonths(it.toLong()) },
            selected = Data.month,
            onSelectMonth = {}, onRetry = {}, onBack = {},
            recap = {
                Tip(
                    "resumo-frase:2026-12", TipLevel.Good, "Dezembro fechou no azul!",
                    "Sobraram R\$ 1.720,00. Que orgulho de você!", Mood.Happy,
                )
            },
            onTabSelected = {},
        )
    }

    @Composable
    private fun TipsSheet(hub: com.unasp.sobra.ui.viewmodel.PerdidinhoHub, tab: HubTab, tips: List<Tip> = PreviewTips) {
        Box(Modifier.fillMaxSize()) {
            Home()
            TipsSheetContent(
                tips, hub,
                onAsk = { _, _ -> }, onAcceptChallenge = {}, onGiveUpChallenge = {},
                onAction = {}, onDismiss = {}, onTurnOff = {},
                initialTab = tab,
            )
        }
    }

    // =================================================================== captura

    /** Desenha [content] no tema do app (como num @Preview) e grava `<nome>.png`. */
    private fun snap(name: String, content: @Composable () -> Unit) {
        compose.setContent { Themed(content) }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage(outputFile(name).path)
    }

    /** Igual a [snap], mas captura a tela inteira (necessário quando há um Dialog, que tem janela própria). */
    @OptIn(ExperimentalRoborazziApi::class)
    private fun snapScreen(name: String, content: @Composable () -> Unit) {
        // Com um Dialog aberto, o setContent da regra espera um "ocioso" que nunca chega no
        // Robolectric. Então o conteúdo vai direto na Activity e o Looper anda à mão.
        compose.activity.setContent { Themed(content) }
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(SETTLE_MS))
        captureScreenRoboImage(outputFile(name).path)
    }

    @Composable
    private fun Themed(content: @Composable () -> Unit) {
        // LocalInspectionMode = true: o mesmo modo dos @Preview. As telas pulam animações de
        // entrada e não criam ViewModels (ex.: rememberExpensesActions devolve o padrão vazio).
        CompositionLocalProvider(LocalInspectionMode provides true) {
            SobraTheme(content = content)
        }
    }

    private fun outputFile(name: String): File {
        val dir = File(System.getProperty("sobra.screenshots.dir") ?: "build/screenshots")
        dir.mkdirs()
        return File(dir, "$name.png")
    }

    /** Um só usuário, coerente em todas as telas. */
    private object Data {
        val today: LocalDate = LocalDate.of(2026, 12, 18)
        val month: YearMonth = YearMonth.of(2026, 12)
        // Mesmo mês das outras telas, para as datas não dependerem do dia em que o teste roda.
        val currentMonth: YearMonth = month
        val income = BigDecimal("5200.00")
        val level = SaverLevel(3, "Poupador", BigDecimal("820.00"), BigDecimal("2000"), 0.41f)

        val budgets = listOf(
            CategoryBudget(Category.Housing, BigDecimal("1300")),
            CategoryBudget(Category.Food, BigDecimal("900")),
            CategoryBudget(Category.Transport, BigDecimal("450")),
            CategoryBudget(Category.Health, BigDecimal("400")),
            CategoryBudget(Category.Education, null),
            CategoryBudget(Category.Leisure, BigDecimal("300")),
            CategoryBudget(Category.Other, BigDecimal("300")),
        )

        // Soma R$ 3.480,00, com as mesmas categorias da Home.
        val expenses = listOf(
            expense(1, "Aluguel", Category.Housing, 5, "1200.00"),
            expense(2, "Supermercado", Category.Food, 3, "620.00"),
            expense(3, "Uber", Category.Transport, 8, "280.00"),
            expense(4, "Farmácia", Category.Health, 7, "190.00"),
            expense(5, "Restaurante", Category.Food, 12, "230.00"),
            expense(6, "Show", Category.Leisure, 13, "255.90"),
            expense(7, "Combustível", Category.Transport, 14, "150.00"),
            expense(8, "Netflix", Category.Leisure, 15, "55.90"),
            expense(9, "Consulta", Category.Health, 16, "160.00"),
            expense(10, "Cinema", Category.Leisure, 17, "38.20"),
            expense(11, "Presente de Natal", Category.Other, 18, "300.00"),
        )

        val bills: List<Bill> = listOf(
            bill(1, "Aluguel", 5, BillStatus.Paid, "1200.00", Category.Housing),
            bill(2, "Internet", 10, BillStatus.Overdue, "119.90", Category.Housing),
            bill(3, "Luz", 18, BillStatus.DueToday, "186.40", Category.Housing),
            bill(4, "Academia", 25, BillStatus.Upcoming, "99.90", Category.Health),
        )

        val forecast = MonthForecast(
            stable = true, dayOfMonth = 18, daysRemaining = 13,
            dailyAverage = BigDecimal("45.00"), projectedVariable = BigDecimal("585.00"),
            billsToPay = BigDecimal("406.20"), projectedLeft = BigDecimal("728.80"),
        )

        val budgetUsages = listOf(
            BudgetUsage("LAZER", "Lazer", 116, BudgetLevel.ESTOUROU),
            BudgetUsage("TRANSPORTE", "Transporte", 95, BudgetLevel.ATENCAO),
            BudgetUsage("ALIMENTACAO", "Alimentação", 94, BudgetLevel.ATENCAO),
            BudgetUsage("MORADIA", "Moradia", 92, BudgetLevel.ATENCAO),
            BudgetUsage("SAUDE", "Saúde", 87, BudgetLevel.ATENCAO),
        )

        val rates = MarketRates(BigDecimal("15.00"), BigDecimal("14.90"), BigDecimal("4.68"), "17/12/2026")

        val report = MonthReport(
            month = month,
            income = income,
            spent = BigDecimal("3480.00"),
            topCategories = listOf(
                TopCategory(Category.Housing, BigDecimal("1200"), 34, 1f),
                TopCategory(Category.Food, BigDecimal("850"), 24, 0.71f),
                TopCategory(Category.Transport, BigDecimal("430"), 12, 0.36f),
            ),
            previous = MonthSummary(month.minusMonths(1), income, BigDecimal("3910.00")),
            comparison = MonthComparison.Less(11),
            goals = listOf(
                GoalSaving(1, "Reserva de emergência", BigDecimal("500"), BigDecimal("8400"), BigDecimal("15000")),
                GoalSaving(2, "Viagem Europa", BigDecimal("300"), BigDecimal("3200"), BigDecimal("12000")),
                GoalSaving(3, "Notebook novo", BigDecimal("200"), BigDecimal("1800"), BigDecimal("4500")),
            ),
            bills = BillsRecap(paidOnTime = 3, paidLate = 1, overdue = 0),
            billsFailed = false,
        )

        private fun expense(id: Long, title: String, category: Category, day: Int, amount: String) =
            Expense(id, title, category, month.atDay(day), BigDecimal(amount))

        private fun bill(id: Long, name: String, day: Int, status: BillStatus, amount: String, category: Category): Bill {
            val due = currentMonth.atDay(day.coerceAtMost(currentMonth.lengthOfMonth()))
            return Bill(
                id = id, description = name, amount = BigDecimal(amount), category = category, dueDay = day,
                dueDate = due, paidOn = if (status == BillStatus.Paid) due else null, status = status,
            )
        }
    }
}

/** Tempo para o diálogo abrir e assentar antes da captura. */
private const val SETTLE_MS = 2_000L

/** Celular padrão (393 x 852 dp, xxhdpi = 1179 x 2556 px). */
private const val PHONE = "w393dp-h852dp-xxhdpi"

/** Mesma largura, bem mais alto: mostra a tela rolável inteira numa imagem só. */
private const val PHONE_TALL = "w393dp-h2400dp-xxhdpi"

/** Espaço da barra de navegação inferior, para o Perdidinho flutuante ficar acima dela. */
private val BOTTOM_NAV_CLEARANCE = 96.dp
