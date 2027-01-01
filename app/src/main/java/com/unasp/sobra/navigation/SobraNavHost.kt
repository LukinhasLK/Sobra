package com.unasp.sobra.navigation

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.IntOffset
import com.unasp.sobra.ui.components.LocalFormScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.unasp.sobra.ui.theme.Dimens
import com.unasp.sobra.ui.perdidinho.PerdidinhoTipsSheet
import com.unasp.sobra.ui.perdidinho.PerdidinhoStage
import com.unasp.sobra.ui.perdidinho.PerdidinhoFloating
import com.unasp.sobra.perdidinho.PerdidinhoScreen
import com.unasp.sobra.perdidinho.PerdidinhoAction
import com.unasp.sobra.perdidinho.withoutActionOn
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import com.unasp.sobra.ui.components.MessageDialog
import com.unasp.sobra.ui.components.DialogField
import com.unasp.sobra.ui.components.DialogBody
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.unasp.sobra.R
import com.unasp.sobra.data.Graph
import java.time.LocalDate
import com.unasp.sobra.ui.viewmodel.PerdidinhoViewModel
import com.unasp.sobra.ui.viewmodel.MonthSummaryViewModel
import com.unasp.sobra.ui.screens.summary.MonthSummaryScreen
import com.unasp.sobra.ui.screens.summary.totalSaved
import com.unasp.sobra.perdidinho.MonthComparison
import com.unasp.sobra.perdidinho.PerdidinhoSummary
import com.unasp.sobra.perdidinho.buildSnapshot
import com.unasp.sobra.perdidinho.buildCardHint
import com.unasp.sobra.data.clearAccountLocalData
import com.unasp.sobra.perdidinho.notify.PerdidinhoReminders
import com.unasp.sobra.perdidinho.notify.rememberNotificationPermissionRequest
import com.unasp.sobra.perdidinho.Achievement
import com.unasp.sobra.ui.screens.profile.AchievementsScreen
import com.unasp.sobra.ui.screens.profile.DeleteAccountDialog
import com.unasp.sobra.data.ApiConfig
import androidx.compose.ui.platform.LocalUriHandler
import org.json.JSONException
import com.unasp.sobra.ui.viewmodel.OnEvent
import com.unasp.sobra.data.remote.ApiException
import com.unasp.sobra.ui.components.BottomTab
import com.unasp.sobra.ui.components.FloatingBarClearance
import com.unasp.sobra.ui.components.AddContributionDialog
import com.unasp.sobra.ui.components.CategoryAmountDialog
import com.unasp.sobra.ui.components.LoadingScreen
import com.unasp.sobra.ui.components.ExpenseDatePickerDialog
import com.unasp.sobra.data.CreditCardCatalog
import com.unasp.sobra.data.DemoData
import com.unasp.sobra.data.MarketRatesRepository
import com.unasp.sobra.data.UserPreferences
import com.unasp.sobra.ui.screens.cards.CardAdvisorScreen
import com.unasp.sobra.ui.screens.cards.CardTab
import com.unasp.sobra.ui.screens.invest.InvestScreen
import com.unasp.sobra.ui.screens.invest.RatesState
import com.unasp.sobra.ui.model.Category
import com.unasp.sobra.ui.screens.auth.LoginScreen
import com.unasp.sobra.ui.screens.auth.RecoverPasswordScreen
import com.unasp.sobra.ui.screens.auth.RegisterScreen
import com.unasp.sobra.bills.notify.BillReminders
import com.unasp.sobra.budget.notify.BudgetAlertNotifications
import com.unasp.sobra.domain.Bill
import com.unasp.sobra.perdidinho.notify.rememberNotificationPermissionRequest
import com.unasp.sobra.ui.screens.bills.BillFormScreen
import com.unasp.sobra.ui.screens.bills.BillsScreen
import com.unasp.sobra.ui.viewmodel.BillArgs
import com.unasp.sobra.ui.viewmodel.BillFormViewModel
import com.unasp.sobra.ui.viewmodel.BillsViewModel
import com.unasp.sobra.ui.screens.expenses.ExpensesScreen
import com.unasp.sobra.ui.screens.expenses.NewExpenseScreen
import com.unasp.sobra.ui.screens.goals.GoalDetailScreen
import com.unasp.sobra.ui.screens.goals.GoalsScreen
import com.unasp.sobra.ui.screens.goals.NewGoalScreen
import com.unasp.sobra.ui.screens.home.HomeScreen
import com.unasp.sobra.ui.screens.onboarding.OnboardingPage
import com.unasp.sobra.ui.screens.onboarding.OnboardingPages
import com.unasp.sobra.ui.screens.onboarding.SplashScreen
import com.unasp.sobra.ui.screens.profile.ProfileScreen
import com.unasp.sobra.ui.screens.setup.CategoriesScreen
import com.unasp.sobra.ui.screens.setup.CurrentCardScreen
import com.unasp.sobra.ui.screens.setup.IncomeScreen
import com.unasp.sobra.ui.screens.simulate.SavedSimulationsScreen
import com.unasp.sobra.ui.screens.simulate.SimulateScreen
import com.unasp.sobra.ui.screens.simulate.SimulationResultScreen
import com.unasp.sobra.ui.screens.states.ConfirmationDialogProperties
import com.unasp.sobra.ui.screens.states.ConfirmationModal
import com.unasp.sobra.ui.screens.states.ErrorScreen
import com.unasp.sobra.ui.screens.states.HomeSkeletonScreen
import com.unasp.sobra.ui.screens.states.SessionExpiredScreen
import com.unasp.sobra.ui.viewmodel.AuthViewModel
import com.unasp.sobra.ui.viewmodel.ExpensesViewModel
import com.unasp.sobra.ui.viewmodel.GoalDetailViewModel
import com.unasp.sobra.ui.viewmodel.GoalsViewModel
import com.unasp.sobra.ui.viewmodel.NewGoalViewModel
import com.unasp.sobra.ui.viewmodel.SavedSimulationsViewModel
import com.unasp.sobra.ui.viewmodel.SimulationViewModel
import com.unasp.sobra.ui.viewmodel.Load
import com.unasp.sobra.ui.viewmodel.NewExpenseViewModel
import com.unasp.sobra.ui.viewmodel.ExpenseArgs
import com.unasp.sobra.ui.model.Expense
import com.unasp.sobra.ui.format.toBrl
import com.unasp.sobra.data.categoryToCode
import com.unasp.sobra.data.toMoney
import android.net.Uri
import com.unasp.sobra.ui.viewmodel.ProfileViewModel
import com.unasp.sobra.ui.viewmodel.SetupViewModel
import com.unasp.sobra.ui.viewmodel.HomeViewModel
import java.io.IOException
import java.math.BigDecimal
import java.time.YearMonth
import kotlinx.coroutines.delay

/** Uma rota por tela do Figma (24 no total). */
object Routes {
    const val ARG_GOAL_ID = "goalId"

    const val SPLASH = "splash"                         // 01
    const val ONBOARDING_1 = "onboarding/1"             // 02
    const val ONBOARDING_2 = "onboarding/2"             // 03
    const val ONBOARDING_3 = "onboarding/3"             // 04
    const val LOGIN = "login"                           // 05
    const val REGISTER = "register"                     // 06
    const val RECOVER_PASSWORD = "recover_password"     // 07
    const val INCOME = "setup/income"                   // 08
    const val SETUP_CARD = "setup/card"                 // passo 2 de 3 (fora do Figma): cartão atual
    const val CATEGORIES = "setup/categories"           // 09
    const val HOME = "home"                             // 10
    const val EXPENSES = "expenses"                     // 11
    const val NEW_EXPENSE = "expenses/new"              // 12
    const val GOALS = "goals"                           // 13
    const val NEW_GOAL = "goals/new"                    // 14
    const val GOAL_DETAIL = "goals/{$ARG_GOAL_ID}"      // 15

    // 12 em modo edição. O id vai no caminho; os dados atuais da despesa vão como parâmetros
    // (`?nome=valor`), porque a API não tem "buscar uma despesa" e a lista de Gastos já os tem.
    const val EDIT_EXPENSE = "expenses/{${ExpenseArgs.ID}}/edit" +
        "?${ExpenseArgs.DESCRIPTION}={${ExpenseArgs.DESCRIPTION}}" +
        "&${ExpenseArgs.CATEGORY}={${ExpenseArgs.CATEGORY}}" +
        "&${ExpenseArgs.DATE}={${ExpenseArgs.DATE}}" +
        "&${ExpenseArgs.AMOUNT}={${ExpenseArgs.AMOUNT}}"

    // Contas do mês (fora do Figma): contas fixas com dia de vencimento. Mesmo esquema das despesas:
    // a edição leva os dados atuais da conta na rota.
    const val BILLS = "bills"
    const val NEW_BILL = "bills/new"
    const val EDIT_BILL = "bills/{${BillArgs.ID}}/edit" +
        "?${BillArgs.DESCRIPTION}={${BillArgs.DESCRIPTION}}" +
        "&${BillArgs.CATEGORY}={${BillArgs.CATEGORY}}" +
        "&${BillArgs.DAY}={${BillArgs.DAY}}" +
        "&${BillArgs.AMOUNT}={${BillArgs.AMOUNT}}"
    const val SIMULATE = "simulate"                     // 16
    const val SIMULATION_RESULT = "simulate/result"     // 17
    const val SAVED_SIMULATIONS = "simulate/saved"      // 18
    const val PROFILE = "profile"                       // 19
    const val ACHIEVEMENTS = "profile/achievements"     // Conquistas do Perdidinho (fora do Figma)
    const val GOALS_EMPTY = "goals/empty"               // 20
    const val HOME_SKELETON = "home/loading"            // 21
    const val ERROR = "error"                           // 22
    const val CONFIRMATION = "confirmation"             // 23
    const val SESSION_EXPIRED = "session_expired"       // 24
    const val CARD_ADVISOR = "profile/card_advisor"     // fora do Figma: cartão ideal
    const val INVEST = "profile/invest"                 // fora do Figma: onde investir
    const val ARG_SUMMARY_MONTH = "mes"
    const val SUMMARY = "summary?$ARG_SUMMARY_MONTH={$ARG_SUMMARY_MONTH}" // fora do Figma: resumo de um mês fechado

    fun goalDetail(goalId: Long) = "goals/$goalId"

    /** Resumo do mês; sem mês, abre o mês passado. */
    fun summary(month: YearMonth? = null) = if (month == null) "summary" else "summary?$ARG_SUMMARY_MONTH=$month"

    /**
     * Rota de edição já preenchida. `Uri.encode` troca espaços, acentos, "&", "?" e "/" da
     * descrição por códigos `%XX`; sem isso, "Pão & leite" quebraria a rota no "&". A Navigation
     * desfaz a codificação antes de entregar o texto ao ViewModel.
     */
    fun editBill(bill: Bill) = "bills/${bill.id}/edit" +
        "?${BillArgs.DESCRIPTION}=${Uri.encode(bill.description)}" +
        "&${BillArgs.CATEGORY}=${categoryToCode(bill.category)}" +
        "&${BillArgs.DAY}=${bill.dueDay}" +
        "&${BillArgs.AMOUNT}=${bill.amount.toMoney()}"

    fun editExpense(expense: Expense) = "expenses/${expense.id}/edit" +
        "?${ExpenseArgs.DESCRIPTION}=${Uri.encode(expense.title)}" +
        "&${ExpenseArgs.CATEGORY}=${categoryToCode(expense.category)}" +
        "&${ExpenseArgs.DATE}=${expense.date}" +
        "&${ExpenseArgs.AMOUNT}=${expense.amount.toMoney()}"
}

// Tempo da tela de marca antes de seguir para o onboarding.
// TODO: tempo de exibição e transição da Splash não definidos no Figma.
private const val SPLASH_DURATION_MS = 1200L

private const val LOG_TAG = "Sobra"

// Valor inicial da tela "Onde investir".
private val DEFAULT_INVEST_AMOUNT = BigDecimal("1000.00")

private val onboardingRoutes = listOf(Routes.ONBOARDING_1, Routes.ONBOARDING_2, Routes.ONBOARDING_3)

// `when` é o switch do Kotlin; como cobre todos os valores do enum, não precisa de default.
private val BottomTab.route: String
    get() = when (this) {
        BottomTab.Home -> Routes.HOME
        BottomTab.Expenses -> Routes.EXPENSES
        BottomTab.Goals -> Routes.GOALS
        BottomTab.Simulate -> Routes.SIMULATE
        BottomTab.Profile -> Routes.PROFILE
    }

/** Troca de aba mantendo o estado de cada uma (posição de rolagem, campos preenchidos). */
private fun NavHostController.navigateToTab(tab: BottomTab) {
    navigate(tab.route) {
        // A Home é a raiz das abas (o início do grafo é a Splash, que já saiu da pilha):
        // voltamos até ela para não empilhar uma aba em cima da outra.
        popUpTo(Routes.HOME) { saveState = true }
        launchSingleTop = true  // não cria uma segunda cópia se a aba já está no topo
        restoreState = true     // devolve o estado salvo da aba de destino
    }
}

/** Navega e esvazia a pilha: "voltar" não retorna para as telas anteriores (login, logout). */
private fun NavHostController.navigateClearingStack(route: String) {
    navigate(route) {
        popUpTo(graph.id) { inclusive = true }
    }
}

/** Abas cujo estado a Navigation guarda ao trocar de aba (`saveState`/`restoreState`). */
private val tabRoutes = listOf(Routes.EXPENSES, Routes.GOALS, Routes.SIMULATE, Routes.PROFILE)

/**
 * Começa do zero ao trocar de conta (login, cadastro, sair, sessão expirada).
 * Sem isso, a Navigation devolveria as abas salvas da conta anterior, com o ViewModel dela:
 * no Perfil, o nome e o e-mail de outra pessoa continuariam na tela.
 */
private fun NavHostController.startSession(route: String) {
    tabRoutes.forEach { clearBackStack(it) }
    navigateClearingStack(route)
}

/**
 * Com sessão salva, para onde a Splash leva: Home se a configuração inicial está completa,
 * Renda se não está (ex.: a pessoa criou a conta e fechou o app antes de terminar).
 * Devolve null se a sessão venceu: o coletor de sessão expirada já abre a tela 24.
 * Sem conexão, segue para a Home, que mostra o erro com "Tentar novamente".
 */
private suspend fun routeForSavedSession(): String? = try {
    if (Graph.setup.isComplete()) Routes.HOME else Routes.INCOME
} catch (e: ApiException) {
    if (e.isSessionExpired) null else Routes.HOME
} catch (e: JSONException) {
    Routes.HOME
}

// TODO: duração e tipo das transições entre telas não definidos no design (hoje: padrão
//  do Navigation Compose).

/**
 * Grafo de navegação do app.
 *
 * As telas são "sem estado": cada bloco `composable(...)` abaixo guarda o estado mínimo
 * da tela com `remember` ou ViewModel. Todas as telas com dados já usam a API; o DemoData
 * ficou só para os @Preview.
 */
@Composable
fun SobraNavHost(modifier: Modifier = Modifier) {
    val nav = rememberNavController()
    val onTab: (BottomTab) -> Unit = { nav.navigateToTab(it) }

    // Renda guardada no aparelho: preenche o cadastro e a tela de cartões.
    val context = LocalContext.current
    val userPreferences = remember { UserPreferences(context.applicationContext) }
    val savedIncome by userPreferences.income.collectAsState()

    // Simular (telas 16 e 17): entradas e resultado compartilhados; sobrevive à rotação da tela.
    val simulation: SimulationViewModel = viewModel()

    // Renda e categorias da configuração inicial: um só estado para os dois passos.
    val setup: SetupViewModel = viewModel()

    // Perdidinho, o mascote guia: um só para o app inteiro (ele acompanha a pessoa entre as telas).
    val perdidinho: PerdidinhoViewModel = viewModel()

    val activity = LocalActivity.current

    // "Voltar" seguro: volta se houver tela anterior; se esta for a única da pilha (ex.: Login
    // depois de sair, ou Renda depois do cadastro), fecha o app em vez de deixar a tela em branco.
    val back: () -> Unit = {
        if (nav.previousBackStackEntry != null) nav.popBackStack() else activity?.finish()
    }

    // "Sua conta foi excluída.": mostrado uma vez na tela de login, logo depois da exclusão.
    var accountDeletedNotice by rememberSaveable { mutableStateOf(false) }

    // Troca de conta: zera os estados compartilhados e o estado salvo das abas.
    val appContext = LocalContext.current.applicationContext
    val resetSession: (String) -> Unit = { route ->
        setup.reset()
        simulation.reset()
        nav.startSession(route)
        // Agenda a dica diária no celular já depois do login (sem esperar reabrir o app).
        // Se não houver sessão (sair, sessão vencida), o próprio worker não faz nada.
        PerdidinhoReminders.schedule(appContext)
    }

    // Quando a API diz que a sessão venceu (qualquer tela), abre a tela 24 e limpa a pilha.
    LaunchedEffect(Unit) {
        Graph.session.expired.collect { resetSession(Routes.SESSION_EXPIRED) }
    }

    // Eventos da simulação (ViewModel compartilhado): quem navega é a tela atual, mesmo
    // depois de girar o aparelho no meio do cálculo.
    // Botões das falas do Perdidinho: cada ação leva a uma tela.
    val onPerdidinhoAction: (PerdidinhoAction) -> Unit = { action ->
        perdidinho.dismissBubble()
        when (action) {
            PerdidinhoAction.AddExpense -> nav.navigate(Routes.NEW_EXPENSE)
            PerdidinhoAction.OpenExpenses -> onTab(BottomTab.Expenses)
            PerdidinhoAction.OpenGoals -> onTab(BottomTab.Goals)
            PerdidinhoAction.NewGoal -> nav.navigate(Routes.NEW_GOAL)
            is PerdidinhoAction.OpenGoal -> nav.navigate(Routes.goalDetail(action.goalId))
            PerdidinhoAction.OpenSimulate -> onTab(BottomTab.Simulate)
            PerdidinhoAction.OpenCardAdvisor -> nav.navigate(Routes.CARD_ADVISOR)
            is PerdidinhoAction.OpenMonthSummary -> nav.navigate(Routes.summary(action.month))
            // Reaproveita a configuração inicial: renda e depois categorias (também serve para corrigir).
            PerdidinhoAction.OpenIncome -> {
                setup.loadCurrent() // já preenchida: não apaga as estimativas ao concluir
                nav.navigate(Routes.INCOME)
            }
            // Troquinho: grava o aporte Extra na hora (sem trocar de tela); o Perdidinho confirma no balão.
            is PerdidinhoAction.QuickSave -> perdidinho.quickSave(action.goalId, action.amount)
        }
    }

    OnEvent(simulation.calculated) { nav.navigate(Routes.SIMULATION_RESULT) }
    OnEvent(simulation.saved) { nav.navigate(Routes.SAVED_SIMULATIONS) }

    // Rota visível agora: o Perdidinho aparece nas abas e nas telas de adicionar/editar (não em login, cadastro, splash e diálogos).
    val currentRoute = nav.currentBackStackEntryAsState().value?.destination?.route
    val perdidinhoScreen = perdidinhoScreenFor(currentRoute)
    // Ao entrar em Gastos, Objetivos ou Simular, o Perdidinho pode puxar uma dica do mês.
    // (A chave é a rota: roda de novo só quando a tela visível muda.)
    LaunchedEffect(currentRoute) {
        perdidinhoScreen?.let(perdidinho::onScreenShown)
    }

    // Rolagem do formulário visível (publicada pelo FormScreen): o mascote compacto sobe junto.
    val formScroll = remember { mutableIntStateOf(0) }
    CompositionLocalProvider(LocalFormScroll provides formScroll) {
    Box(modifier = modifier.fillMaxSize()) {
    // Transição curta: a tela nova entra por cima em 120 ms e a antiga não some aos poucos. O Perdidinho
    // muda de canto entre abas e formulários; com o fade padrão (~700 ms) ele "pulava" sobre a tela velha
    // (ex.: em cima do botão Contas). Assim a troca de posição acompanha a troca de tela.
    NavHost(
        navController = nav,
        startDestination = Routes.SPLASH,
        modifier = Modifier.fillMaxSize(),
        enterTransition = { fadeIn(tween(NAV_FADE_MS)) },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { fadeOut(tween(NAV_FADE_MS)) },
    ) {

        // ---- 01 Splash ----
        composable(Routes.SPLASH) {
            LightStatusBarIcons()
            // LaunchedEffect(Unit) roda uma única vez quando a tela entra; delay não trava a UI.
            LaunchedEffect(Unit) {
                val started = System.currentTimeMillis()
                // Com token salvo, pula onboarding e login, mas confere se a configuração inicial
                // foi concluída (a consulta corre enquanto a marca está na tela).
                val next = if (Graph.session.token == null) {
                    Routes.ONBOARDING_1
                } else {
                    routeForSavedSession() ?: return@LaunchedEffect
                }
                delay((SPLASH_DURATION_MS - (System.currentTimeMillis() - started)).coerceAtLeast(0))
                nav.navigate(next) { popUpTo(Routes.SPLASH) { inclusive = true } }
            }
            SplashScreen()
        }

        // ---- 02, 03, 04 Onboarding ----
        onboardingRoutes.forEachIndexed { index, route ->
            composable(route) {
                OnboardingPage(
                    content = OnboardingPages[index],
                    pageIndex = index,
                    pageCount = OnboardingPages.size,
                    onSkip = { nav.navigate(Routes.LOGIN) },
                    // getOrNull devolve null depois da última página: aí seguimos para o login.
                    onNext = { nav.navigate(onboardingRoutes.getOrNull(index + 1) ?: Routes.LOGIN) },
                )
            }
        }

        // ---- 05 Login ----
        composable(Routes.LOGIN) {
            // rememberSaveable sobrevive à rotação da tela; remember sozinho, não.
            var email by rememberSaveable { mutableStateOf("") }
            // A senha fica só em memória de propósito (não é salva no estado da Activity).
            var password by remember { mutableStateOf("") }
            var passwordVisible by rememberSaveable { mutableStateOf(false) }
            val auth: AuthViewModel = viewModel()
            LoginScreen(
                errorMessage = auth.error,
                loading = auth.loading,
                // Ao editar, a mensagem de erro antiga some (ela falava do valor anterior).
                email = email, onEmailChange = { email = it; auth.clearError(); accountDeletedNotice = false },
                password = password, onPasswordChange = { password = it; auth.clearError(); accountDeletedNotice = false },
                passwordVisible = passwordVisible,
                onTogglePasswordVisibility = { passwordVisible = !passwordVisible },
                onBack = back,
                onForgotPassword = { nav.navigate(Routes.RECOVER_PASSWORD) },
                onLogin = { auth.login(email, password) },
                onCreateAccount = { nav.navigate(Routes.REGISTER) },
                // Aviso de "conta excluída": some quando a pessoa começa a digitar ou sai do login.
                infoMessage = if (accountDeletedNotice) stringResource(R.string.login_account_deleted) else null,
            )
            DisposableEffect(Unit) { onDispose { accountDeletedNotice = false } }
            // Outra pessoa pode ter usado o app antes: começa a sessão do zero.
            // Conta sem configuração concluída segue para renda e categorias.
            OnEvent(auth.loggedIn) { setupDone -> resetSession(if (setupDone) Routes.HOME else Routes.INCOME) }
        }

        // ---- 06 Cadastro ----
        composable(Routes.REGISTER) {
            var name by rememberSaveable { mutableStateOf("") }
            var email by rememberSaveable { mutableStateOf("") }
            var password by remember { mutableStateOf("") }
            var confirmPassword by remember { mutableStateOf("") }
            var passwordVisible by rememberSaveable { mutableStateOf(false) }
            val auth: AuthViewModel = viewModel()
            RegisterScreen(
                errorMessage = auth.error,
                loading = auth.loading,
                passwordVisible = passwordVisible,
                onTogglePasswordVisibility = { passwordVisible = !passwordVisible },
                name = name, onNameChange = { name = it; auth.clearError() },
                email = email, onEmailChange = { email = it; auth.clearError() },
                password = password, onPasswordChange = { password = it; auth.clearError() },
                confirmPassword = confirmPassword, onConfirmPasswordChange = { confirmPassword = it; auth.clearError() },
                onBack = back,
                onCreateAccount = { auth.register(name, email, password, confirmPassword) },
                onGoToLogin = { nav.popBackStack(Routes.LOGIN, inclusive = false) },
            )
            // Limpa a pilha: "voltar" na Renda não deve reabrir o cadastro de uma conta que já existe.
            OnEvent(auth.registered) {
                perdidinho.resetForNewAccount() // conta nova: boas-vindas do Perdidinho de novo
                clearAccountLocalData(appContext, userPreferences)
                resetSession(Routes.INCOME)
            }
        }

        // ---- 07 Recuperar senha ----
        composable(Routes.RECOVER_PASSWORD) {
            var email by rememberSaveable { mutableStateOf("") }
            val auth: AuthViewModel = viewModel()
            RecoverPasswordScreen(
                email = email, onEmailChange = { email = it; auth.clearError() },
                errorMessage = auth.error,
                infoMessage = auth.info,
                loading = auth.loading,
                onBack = back,
                // O estado pós-envio não existe no Figma: a confirmação aparece abaixo do campo.
                onSend = { auth.requestPasswordReset(email) },
                onBackToLogin = back,
            )
        }

        // ---- 08 Renda mensal ----
        composable(Routes.INCOME) {
            IncomeScreen(
                income = setup.income, onIncomeChange = setup::changeIncome,
                errorMessage = setup.error,
                loading = setup.loading,
                onBack = back,
                onContinue = { setup.saveIncome() },
            )
            OnEvent(setup.incomeSaved) {
                userPreferences.saveIncome(setup.income) // cópia local: preenche a tela de cartões
                nav.navigate(Routes.SETUP_CARD)
            }
        }

        // ---- Passo 2 de 3: cartão que a pessoa usa hoje (só local, não vai ao servidor) ----
        composable(Routes.SETUP_CARD) {
            val saved by userPreferences.currentCard.collectAsState()
            // Começa na escolha já salva (útil ao refazer o cadastro) e sobrevive à rotação.
            var picked by rememberSaveable { mutableStateOf(saved) }
            CurrentCardScreen(
                selectedId = picked,
                onSelect = { picked = it },
                onBack = back,
                onContinue = {
                    picked?.let(userPreferences::saveCurrentCard)
                    nav.navigate(Routes.CATEGORIES)
                },
                onSkip = { nav.navigate(Routes.CATEGORIES) },
            )
        }

        // ---- 09 Categorias ----
        composable(Routes.CATEGORIES) {
            // Tocar num chip abre um pequeno diálogo para informar o valor estimado da categoria.
            var editing by remember { mutableStateOf<Category?>(null) }
            CategoriesScreen(
                budgets = setup.budgets,
                income = setup.income,
                errorMessage = setup.error,
                loading = setup.loading,
                onCategoryClick = { editing = it },
                onBack = back,
                onFinish = { setup.saveCategories() },
            )
            OnEvent(setup.categoriesSaved) { nav.navigateClearingStack(Routes.HOME) }
            editing?.let { category ->
                CategoryAmountDialog(
                    category = category,
                    initial = setup.budgets.firstOrNull { it.category == category }?.amount,
                    onConfirm = { setup.setBudget(category, it) },
                    onDismiss = { editing = null },
                )
            }
        }

        // ---- 10 Home ----
        composable(Routes.HOME) {
            val vm: HomeViewModel = viewModel()
            // Roda toda vez que a Home volta a aparecer (ex.: depois de salvar uma despesa) e
            // quando o Perdidinho guarda um troquinho (dataVersion muda).
            LaunchedEffect(perdidinho.dataVersion) { vm.refresh() }
            // Liga o aviso de vencimento de contas (uma tarefa por dia; chamar de novo não duplica).
            val context = LocalContext.current
            LaunchedEffect(Unit) { BillReminders.schedule(context) }
            // Toda vez que os dados do mês chegam, o Perdidinho analisa e decide se fala algo.
            val loaded = vm.state as? Load.Success
            LaunchedEffect(loaded) {
                loaded?.data?.let { ui ->
                    perdidinho.onMonthLoaded(
                        buildSnapshot(
                            LocalDate.now(), ui.summary, ui.estimates, ui.goals,
                            ui.previousMonth, ui.expenses, ui.simulations, ui.history,
                            cardHint = buildCardHint(userPreferences.currentCard.value, ui.summary.income),
                            forecast = ui.summary.forecast,
                        ),
                        ui.summary.firstName,
                    )
                }
            }
            // Notificação local de orçamento: só a primeira vez que cada categoria passa de 80% e de 100%.
            LaunchedEffect(loaded) { loaded?.data?.let { BudgetAlertNotifications.notifyNew(context, it.budgetAlerts) } }
            // As três telas que o design já tinha: skeleton (21), erro (22) e a Home (10).
            when (val state = vm.state) {
                Load.Loading -> HomeSkeletonScreen(onTabSelected = onTab)
                Load.Error -> ErrorScreen(
                    onBack = vm::load, // a Home é a raiz: não há tela anterior, então "voltar" recarrega
                    onRetry = vm::load,
                    onTabSelected = onTab,
                )
                is Load.Success -> HomeScreen(
                    userName = state.data.summary.firstName,
                    avatar = R.drawable.img_avatar, // TODO: a API devolve avatar_url (catálogo de imagens)
                    income = state.data.summary.income,
                    spending = state.data.summary.spending,
                    goals = state.data.goals,
                    onGoalClick = { nav.navigate(Routes.goalDetail(it.id)) },
                    onSeeAllGoals = { onTab(BottomTab.Goals) },
                    onAddGoal = { nav.navigate(Routes.NEW_GOAL) },
                    onNotificationsClick = { /* TODO: tela de notificações não existe no Figma */ },
                    onTabSelected = onTab,
                    upcomingBills = state.data.upcomingBills,
                    hasBills = state.data.hasBills,
                    allBillsPaid = state.data.billsAllPaid,
                    onBillsClick = { nav.navigate(Routes.BILLS) },
                    forecast = state.data.summary.forecast,
                    budgetAlerts = state.data.budgetAlerts,
                    budgetUsages = state.data.budgetUsages,
                    summaryMonth = state.data.summaryMonth,
                    onSummaryClick = { nav.navigate(Routes.summary(state.data.summaryMonth)) },
                    onSummaryDismiss = vm::dismissSummaryCard,
                )
            }
        }

        // ---- 11 Gastos ----
        composable(Routes.EXPENSES) {
            val vm: ExpensesViewModel = viewModel()
            LaunchedEffect(Unit) { vm.refresh() }
            when (val state = vm.state) {
                Load.Error -> ErrorScreen(onBack = vm::load, onRetry = vm::load, onTabSelected = onTab)
                else -> ExpensesScreen(
                    month = vm.month,
                    expenses = (state as? Load.Success)?.data?.expenses.orEmpty(),
                    loading = state == Load.Loading,
                    monthsAhead = vm.monthsAhead,
                    receivedBack = (state as? Load.Success)?.data?.receivedBack ?: java.math.BigDecimal.ZERO,
                    onMonthSelected = vm::selectMonth,
                    onAddExpense = { nav.navigate(Routes.NEW_EXPENSE) },
                    onExpenseClick = { nav.navigate(Routes.editExpense(it)) },
                    onBillsClick = { nav.navigate(Routes.BILLS) },
                    onTabSelected = onTab,
                )
            }
        }

        // ---- 12 Nova despesa ----
        composable(Routes.NEW_EXPENSE) {
            // Sem argumentos na rota: o ViewModel fica no modo de criação.
            val vm: NewExpenseViewModel = viewModel()
            ExpenseForm(vm, back)
            OnEvent(vm.saved) { expense ->
                perdidinho.onExpenseSaved(expense.categoryCode, expense.amount, expense.date)
                // O modal de confirmação do Figma aparece sobre a Home: voltamos até
                // ela e abrimos o modal por cima. A Home e os Gastos se atualizam sozinhos.
                nav.popBackStack(Routes.HOME, inclusive = false)
                nav.navigate(Routes.CONFIRMATION)
            }
        }

        // ---- 12 Editar despesa (mesma tela, aberta ao tocar numa despesa em Gastos) ----
        composable(
            route = Routes.EDIT_EXPENSE,
            // Os parâmetros depois do "?" são opcionais para a Navigation: precisam aceitar null.
            arguments = listOf(
                navArgument(ExpenseArgs.ID) { type = NavType.LongType },
                navArgument(ExpenseArgs.DESCRIPTION) { type = NavType.StringType; nullable = true },
                navArgument(ExpenseArgs.CATEGORY) { type = NavType.StringType; nullable = true },
                navArgument(ExpenseArgs.DATE) { type = NavType.StringType; nullable = true },
                navArgument(ExpenseArgs.AMOUNT) { type = NavType.StringType; nullable = true },
            ),
        ) {
            // Os argumentos chegam ao ViewModel pelo SavedStateHandle: ele entra no modo de edição.
            val vm: NewExpenseViewModel = viewModel()
            ExpenseForm(vm, back)
            // Alterou ou apagou: volta para Gastos, que recarrega ao reaparecer. Sem o modal
            // "Gasto adicionado!" e sem o Perdidinho (ele só comenta despesas novas).
            OnEvent(vm.changed) { back() }
        }

        // ---- Contas do mês (fora do Figma) ----
        composable(Routes.BILLS) {
            val vm: BillsViewModel = viewModel()
            LaunchedEffect(Unit) { vm.refresh() }
            // Primeira vez que a lista do mês chega: o Perdidinho avisa das contas atrasadas.
            // (A chave é só "chegou?" e o mês: atualizar depois de pagar não dispara de novo.)
            val billsLoaded = vm.state as? Load.Success
            LaunchedEffect(billsLoaded != null, vm.month) { billsLoaded?.data?.let(perdidinho::onBillsShown) }
            OnEvent(vm.paid) { paid -> perdidinho.onBillPaid(paid.bill, paid.monthBills, paid.month) }
            when (val state = vm.state) {
                Load.Error -> ErrorScreen(onBack = back, onRetry = vm::load, onTabSelected = onTab)
                else -> BillsScreen(
                    month = vm.month,
                    bills = (state as? Load.Success)?.data.orEmpty(),
                    loading = state == Load.Loading,
                    busyId = vm.busyId,
                    errorMessage = vm.error,
                    onMonthSelected = vm::selectMonth,
                    onBack = back,
                    onAddBill = { nav.navigate(Routes.NEW_BILL) },
                    onBillClick = { nav.navigate(Routes.editBill(it)) },
                    onToggle = vm::togglePaid,
                    onTabSelected = onTab,
                )
            }
        }

        composable(Routes.NEW_BILL) {
            val vm: BillFormViewModel = viewModel()
            BillForm(vm, back)
            // Conta criada: pede a licença de notificação (Android 13+) para o aviso de vencimento e volta.
            val askNotifications = rememberNotificationPermissionRequest { back() }
            OnEvent(vm.created) { created ->
                perdidinho.onBillCreated(created.description, created.dueDay)
                askNotifications()
            }
        }

        composable(
            route = Routes.EDIT_BILL,
            arguments = listOf(
                navArgument(BillArgs.ID) { type = NavType.LongType },
                navArgument(BillArgs.DESCRIPTION) { type = NavType.StringType; nullable = true },
                navArgument(BillArgs.CATEGORY) { type = NavType.StringType; nullable = true },
                navArgument(BillArgs.DAY) { type = NavType.StringType; nullable = true },
                navArgument(BillArgs.AMOUNT) { type = NavType.StringType; nullable = true },
            ),
        ) {
            val vm: BillFormViewModel = viewModel()
            BillForm(vm, back)
            OnEvent(vm.changed) { back() }
        }

        // ---- 13 Objetivos (e 20 Estado vazio, quando a lista vem vazia) ----
        composable(Routes.GOALS) {
            val vm: GoalsViewModel = viewModel()
            LaunchedEffect(perdidinho.dataVersion) { vm.refresh() }
            when (val state = vm.state) {
                Load.Loading -> LoadingScreen(BottomTab.Goals, onTab)
                Load.Error -> ErrorScreen(onBack = vm::load, onRetry = vm::load, onTabSelected = onTab)
                is Load.Success -> GoalsScreen(
                    goals = state.data,
                    onGoalClick = { nav.navigate(Routes.goalDetail(it.id)) },
                    onAddGoal = { nav.navigate(Routes.NEW_GOAL) },
                    onTabSelected = onTab,
                )
            }
        }

        // ---- 14 Novo objetivo ----
        composable(Routes.NEW_GOAL) {
            val vm: NewGoalViewModel = viewModel()
            val startMonth = remember { YearMonth.now() }
            NewGoalScreen(
                name = vm.name, onNameChange = vm::changeName,
                target = vm.target, onTargetChange = vm::changeTarget,
                months = vm.months, onMonthsChange = vm::changeMonths,
                startMonth = startMonth,
                errorMessage = vm.error,
                saving = vm.loading,
                onBack = back,
                onCreate = { vm.create() },
            )
            OnEvent(vm.created) { goal ->
                perdidinho.onGoalCreated(goal.name, goal.target, goal.months)
                back() // a lista se atualiza ao reaparecer
            }
        }

        // ---- 15 Detalhe do objetivo ----
        composable(
            route = Routes.GOAL_DETAIL,
            arguments = listOf(navArgument(Routes.ARG_GOAL_ID) { type = NavType.LongType }),
        ) {
            // O id da rota chega ao ViewModel pelo SavedStateHandle.
            val vm: GoalDetailViewModel = viewModel()
            var adding by remember { mutableStateOf(false) }
            when (val state = vm.state) {
                Load.Loading -> LoadingScreen()
                Load.Error -> ErrorScreen(onBack = back, onRetry = vm::load, onTabSelected = onTab)
                is Load.Success -> GoalDetailScreen(
                    goal = state.data.goal,
                    monthlyContribution = state.data.monthlyContribution,
                    forecast = state.data.forecast,
                    contributions = state.data.contributions,
                    onBack = back,
                    // Sem onEdit: editar objetivo não existe no Figma nem na API (só criar e listar).
                    onAddContribution = { vm.clearError(); adding = true },
                )
            }
            OnEvent(vm.contributed) { done -> perdidinho.onContribution(done.goal, done.amount, done.date) }
            if (adding) {
                AddContributionDialog(
                    errorMessage = vm.error,
                    saving = vm.saving,
                    onConfirm = { type, amount, date -> vm.addContribution(type, amount, date) { adding = false } },
                    onDismiss = { adding = false },
                )
            }
        }

        // ---- 16 Simular ----
        composable(Routes.SIMULATE) {
            SimulateScreen(
                initial = simulation.initial, onInitialChange = simulation::changeInitial,
                monthly = simulation.monthly, onMonthlyChange = simulation::changeMonthly,
                months = simulation.months, onMonthsChange = simulation::changeMonths,
                errorMessage = simulation.error,
                // O cálculo é feito pela API (a mesma regra da simulação salva).
                onSimulate = { simulation.calculate() }, // o resultado abre pelo evento `calculated`
                onOpenSaved = { nav.navigate(Routes.SAVED_SIMULATIONS) },
                loading = simulation.loading,
                onTabSelected = onTab,
            )
        }

        // ---- 17 Resultado da simulação ----
        composable(Routes.SIMULATION_RESULT) {
            val result = simulation.result
            if (result == null) {
                // Não deveria acontecer (o ViewModel guarda o resultado); volta para o formulário.
                LaunchedEffect(Unit) { nav.popBackStack() }
            } else {
                SimulationResultScreen(
                    result = result,
                    errorMessage = simulation.error,
                    saving = simulation.loading,
                    onBack = back,
                    onSave = { simulation.save() }, // a lista abre pelo evento `saved`
                    onNewSimulation = { simulation.clearError(); nav.popBackStack() },
                )
            }
        }

        // ---- 18 Simulações salvas ----
        composable(Routes.SAVED_SIMULATIONS) {
            val vm: SavedSimulationsViewModel = viewModel()
            when (val state = vm.state) {
                Load.Loading -> LoadingScreen(BottomTab.Simulate, onTab)
                Load.Error -> ErrorScreen(onBack = back, onRetry = vm::load, onTabSelected = onTab)
                is Load.Success -> SavedSimulationsScreen(
                    simulations = state.data,
                    onBack = back,
                    // Refaz o cálculo pela API com os mesmos valores e abre o resultado.
                    onSimulationClick = { saved ->
                        simulation.prefill(saved.initial, saved.monthlyContribution, saved.months)
                        simulation.calculate()
                    },
                    onTabSelected = onTab,
                )
            }
        }

        // ---- 19 Perfil ----
        composable(Routes.PROFILE) {
            val vm: ProfileViewModel = viewModel()
            LaunchedEffect(Unit) { vm.refresh() }
            var dialog by remember { mutableStateOf<ProfileDialog?>(null) }
            val uriHandler = LocalUriHandler.current
            // Android 13+: ao ligar as notificações, pede a permissão do sistema primeiro.
            val requestNotificationPermission = rememberNotificationPermissionRequest { _ ->
                // A preferência vale mesmo se a pessoa negar a permissão: ela pode liberar
                // depois nas configurações do celular, e o worker confere isso antes de avisar.
                vm.setNotifications(true)
                PerdidinhoReminders.schedule(appContext)
            }
            val profile = when (val state = vm.state) {
                Load.Loading -> { LoadingScreen(BottomTab.Profile, onTab); return@composable }
                Load.Error -> {
                    ErrorScreen(onBack = vm::load, onRetry = vm::load, onTabSelected = onTab)
                    return@composable
                }
                is Load.Success -> state.data
            }
            ProfileScreen(
                initials = profile.initials,
                name = profile.name,
                email = profile.email,
                notificationsEnabled = profile.notificationsEnabled,
                onNotificationsChange = { on ->
                    if (on) {
                        requestNotificationPermission()
                    } else {
                        vm.setNotifications(false)
                        PerdidinhoReminders.cancel(appContext)
                    }
                },
                perdidinhoEnabled = perdidinho.enabled,
                onPerdidinhoChange = perdidinho::changeEnabled,
                achievementsUnlocked = perdidinho.achievements.size,
                achievementsTotal = Achievement.entries.size,
                onAchievementsClick = { nav.navigate(Routes.ACHIEVEMENTS) },
                // Mesmas telas da configuração inicial (08 e 09), já com os valores atuais.
                onCardAdvisorClick = { nav.navigate(Routes.CARD_ADVISOR) },
                onInvestClick = { nav.navigate(Routes.INVEST) },
                onSummariesClick = { nav.navigate(Routes.summary()) },
                onBudgetClick = {
                    setup.loadCurrent()
                    nav.navigate(Routes.INCOME)
                },
                // As quatro linhas abrem diálogos (não há telas para elas no Figma).
                onPersonalDataClick = { dialog = ProfileDialog.PersonalData },
                onSecurityClick = { dialog = ProfileDialog.Security },
                onAboutClick = { dialog = ProfileDialog.About },
                onTermsClick = { dialog = ProfileDialog.Terms },
                // Sair pede confirmação: um toque acidental não derruba a sessão.
                onLogout = { dialog = ProfileDialog.Logout },
                onDeleteAccountClick = { dialog = ProfileDialog.DeleteAccount },
                onTabSelected = onTab,
            )
            // Conta excluída no servidor: limpa tudo o que é dela no aparelho e volta ao login.
            OnEvent(vm.accountDeleted) {
                dialog = null
                Graph.auth.forgetLocalSession() // não chama o logout: a sessão já não existe no servidor
                perdidinho.resetForNewAccount()
                PerdidinhoReminders.cancel(appContext)
                accountDeletedNotice = true
                resetSession(Routes.LOGIN)
            }
            val close = { dialog = null }
            when (dialog) {
                ProfileDialog.PersonalData -> MessageDialog(
                    title = stringResource(R.string.profile_personal_data),
                    primaryText = stringResource(R.string.action_close_dialog),
                    onPrimary = close, onDismiss = close,
                ) {
                    DialogField(stringResource(R.string.profile_data_name), profile.name)
                    DialogField(stringResource(R.string.profile_data_email), profile.email)
                    DialogBody(stringResource(R.string.profile_data_note))
                }
                ProfileDialog.Security -> MessageDialog(
                    title = stringResource(R.string.profile_security),
                    primaryText = stringResource(R.string.profile_security_action),
                    // Reaproveita a tela 07: o link de troca é o mesmo da recuperação de senha.
                    onPrimary = { dialog = null; nav.navigate(Routes.RECOVER_PASSWORD) },
                    onDismiss = close,
                    secondaryText = stringResource(R.string.action_cancel),
                ) { DialogBody(stringResource(R.string.profile_security_body)) }
                ProfileDialog.About -> MessageDialog(
                    title = stringResource(R.string.profile_about),
                    primaryText = stringResource(R.string.action_close_dialog),
                    onPrimary = close, onDismiss = close,
                ) {
                    DialogBody(stringResource(R.string.profile_about_body))
                    DialogBody(stringResource(R.string.profile_about_version, appVersion()))
                }
                ProfileDialog.Terms -> MessageDialog(
                    title = stringResource(R.string.profile_terms),
                    primaryText = stringResource(R.string.action_close_dialog),
                    onPrimary = close, onDismiss = close,
                    // A política completa fica no servidor (<servidor>/privacidade.html) e abre no navegador.
                    secondaryText = stringResource(R.string.profile_privacy_link),
                    onSecondary = {
                        dialog = null
                        // Sem navegador instalado, openUri lança exceção: aí só fecha o diálogo.
                        runCatching { uriHandler.openUri(ApiConfig.PRIVACY_URL) }
                    },
                ) { DialogBody(stringResource(R.string.profile_terms_body)) }
                ProfileDialog.Logout -> MessageDialog(
                    title = stringResource(R.string.profile_logout_title),
                    // A ação recomendada é ficar; sair é a alternativa.
                    primaryText = stringResource(R.string.profile_logout_stay),
                    onPrimary = close,
                    onDismiss = close,
                    secondaryText = stringResource(R.string.profile_logout),
                    onSecondary = {
                        dialog = null
                        Graph.auth.logout()
                        // Saiu de propósito: a próxima pessoa ganha as boas-vindas. (Sessão expirada
                        // não zera: costuma ser a mesma pessoa entrando de novo.)
                        perdidinho.resetForNewAccount()
                        clearAccountLocalData(appContext, userPreferences)
                        resetSession(Routes.LOGIN)
                    },
                ) { DialogBody(stringResource(R.string.profile_logout_body)) }
                ProfileDialog.DeleteAccount -> DeleteAccountDialog(
                    deleting = vm.deleting,
                    passwordError = vm.deletePasswordError,
                    errorMessage = vm.deleteError,
                    onConfirm = vm::deleteAccount,
                    onPasswordChange = vm::clearDeleteErrors,
                    onDismiss = { vm.clearDeleteErrors(); dialog = null },
                )
                null -> Unit
            }
        }

        // ---- Resumo do mês (fora do Figma): aberto pelo card da Home, pelo Perdidinho ou pelo Perfil ----
        composable(
            route = Routes.SUMMARY,
            arguments = listOf(navArgument(Routes.ARG_SUMMARY_MONTH) { type = NavType.StringType; nullable = true }),
        ) { entry ->
            val vm: MonthSummaryViewModel = viewModel()
            // "2026-11" -> YearMonth; texto inválido vira null (o ViewModel cai no mês passado).
            val requested = entry.arguments?.getString(Routes.ARG_SUMMARY_MONTH)
                ?.let { runCatching { YearMonth.parse(it) }.getOrNull() }
            LaunchedEffect(requested) { vm.open(requested) }
            MonthSummaryScreen(
                state = vm.state,
                months = vm.months,
                selected = vm.month,
                onSelectMonth = vm::select,
                onRetry = vm::retry,
                onBack = back,
                // A frase passa pela personalidade escolhida (a mesma das falas do Perdidinho).
                recap = { report ->
                    perdidinho.summaryVoice(
                        PerdidinhoSummary.recap(
                            month = report.month,
                            income = report.income,
                            spent = report.spent,
                            saved = report.goals?.totalSaved(),
                            comparison = report.comparison ?: MonthComparison.NoBase,
                            previous = report.month.minusMonths(1),
                        ),
                    )
                },
                onTabSelected = onTab,
            )
        }

        // ---- Cartão ideal (fora do Figma) ----
        composable(Routes.CARD_ADVISOR) {
            var typed by rememberSaveable { mutableStateOf<BigDecimal?>(null) }
            val income = typed ?: savedIncome ?: DemoData.setupIncome
            // Renda usada na última indicação; null = o usuário ainda não pediu.
            var recommendedFor by rememberSaveable { mutableStateOf<BigDecimal?>(null) }
            var tab by rememberSaveable { mutableStateOf(CardTab.ForYou) }
            val currentCard by userPreferences.currentCard.collectAsState()
            CardAdvisorScreen(
                income = income, onIncomeChange = { typed = it },
                currentCardId = currentCard,
                onCurrentCardChange = {
                    userPreferences.saveCurrentCard(it)
                    perdidinho.onCardChanged(it, income) // elogia ou sugere o melhor para a renda
                },
                recommendation = recommendedFor?.let { CreditCardCatalog.recommend(it) },
                tab = tab, onTabChange = { tab = it },
                // Ao pedir a indicação, volta para a aba "Para você" para mostrar o resultado.
                onRecommend = {
                    userPreferences.saveIncome(income)
                    recommendedFor = income
                    tab = CardTab.ForYou
                },
                onBack = { nav.popBackStack() },
            )
        }

        // ---- Onde investir (fora do Figma) ----
        composable(Routes.INVEST) {
            var amount by rememberSaveable { mutableStateOf(DEFAULT_INVEST_AMOUNT) }
            var ratesState by remember { mutableStateOf<RatesState>(RatesState.Loading) }
            // Mudar a chave faz o LaunchedEffect rodar de novo: é assim que o "Tentar novamente" funciona.
            var attempt by remember { mutableIntStateOf(0) }
            val repository = remember { MarketRatesRepository() }
            LaunchedEffect(attempt) {
                ratesState = RatesState.Loading
                ratesState = try {
                    RatesState.Success(repository.fetchRates())
                } catch (e: IOException) {
                    Log.w(LOG_TAG, "Falha ao buscar taxas do Banco Central", e) // aparece no Logcat
                    RatesState.Error
                } catch (e: JSONException) {
                    Log.w(LOG_TAG, "Resposta inesperada do Banco Central", e)
                    RatesState.Error
                }
            }
            InvestScreen(
                amount = amount, onAmountChange = { amount = it },
                ratesState = ratesState,
                onRetry = { attempt++ },
                onBack = { nav.popBackStack() },
            )
        }

        // ---- Conquistas (aberta pelo Perfil) ----
        composable(Routes.ACHIEVEMENTS) {
            AchievementsScreen(
                unlocked = perdidinho.achievements,
                level = perdidinho.hub.level,
                onBack = back,
                onTabSelected = onTab,
            )
        }

        // ---- 20 Estado vazio de Objetivos ----
        composable(Routes.GOALS_EMPTY) {
            GoalsScreen(
                goals = emptyList(),
                onGoalClick = {},
                onAddGoal = { nav.navigate(Routes.NEW_GOAL) },
                onTabSelected = onTab,
            )
        }

        // ---- 21 Skeleton da Home ----
        // TODO(back end): mostrar enquanto os dados da Home carregam.
        composable(Routes.HOME_SKELETON) { HomeSkeletonScreen(onTabSelected = onTab) }

        // ---- 22 Estado de erro ----
        // TODO(back end): navegar para cá quando o carregamento falhar.
        composable(Routes.ERROR) {
            ErrorScreen(
                onBack = back,
                onRetry = { nav.popBackStack() }, // TODO: política de retry não definida
                onTabSelected = onTab,
            )
        }

        // ---- 23 Confirmação ----
        // `dialog` abre o destino como janela por cima da tela atual, que continua visível.
        dialog(Routes.CONFIRMATION, dialogProperties = ConfirmationDialogProperties) {
            ConfirmationModal(onDismiss = { nav.popBackStack() })
        }

        // ---- 24 Sessão expirada ----
        // TODO(back end): navegar para cá (limpando a pilha) quando o token expirar.
        composable(Routes.SESSION_EXPIRED) {
            SessionExpiredScreen(onLogin = { nav.navigateClearingStack(Routes.LOGIN) })
        }
    }

    // ---- Perdidinho, por cima de tudo ----
    if (perdidinho.enabled && perdidinhoScreen != null) {
        val compact = isPerdidinhoCompact(perdidinhoScreen)
        // Teclado aberto = alguém digitando: nos formulários o mascote e o balão se escondem.
        val imeOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
        PerdidinhoFloating(
            mood = perdidinho.bubble?.mood ?: perdidinho.mood,
            // Botão que levaria para a própria tela some (ex.: "Ver gastos" dentro de Gastos).
            bubble = perdidinho.bubble?.withoutActionOn(perdidinhoScreen),
            onTap = { perdidinho.openTips(perdidinhoScreen) },
            onBubbleAction = onPerdidinhoAction,
            onBubbleDismiss = perdidinho::dismissBubble,
            alignEnd = compact,
            compact = compact,
            visible = !(compact && imeOpen),
            modifier = if (compact) {
                // Formulário: pequeno, no canto de cima à direita (longe dos campos e do botão principal).
                Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(
                        top = Dimens.Space8,
                        end = if (hasCloseButtonCorner(perdidinhoScreen)) PERDIDINHO_FORM_END_WITH_CLOSE else Dimens.Space16,
                    )
                    // Rola junto com o conteúdo (cabeçalho): ao descer o formulário ele sai pelo topo
                    // e não cobre mais os campos. offset{} lê o valor só ao posicionar (sem recompor).
                    .offset { IntOffset(0, -formScroll.intValue) }
            } else {
                Modifier
                    .align(Alignment.BottomStart)
                    .navigationBarsPadding()
                    // Acima da barra flutuante (64 + margem 12) com folga de 16: nunca cobre a barra
                    // nem o FAB (que fica à direita, na mesma altura).
                    .padding(start = Dimens.Space16, end = Dimens.ScreenMargin, bottom = FloatingBarClearance)
            },
        )
    }
    perdidinho.sheetTips?.let { tips ->
        PerdidinhoTipsSheet(
            tips = tips.map { it.withoutActionOn(perdidinhoScreen) },
            hub = perdidinho.hub,
            onAsk = perdidinho::ask,
            onAcceptChallenge = perdidinho::acceptChallenge,
            onGiveUpChallenge = perdidinho::giveUpChallenge,
            onAction = { perdidinho.closeTips(); onPerdidinhoAction(it) },
            onDismiss = perdidinho::closeTips,
            onTurnOff = { perdidinho.closeTips(); perdidinho.changeEnabled(false) },
        )
    }
    perdidinho.stage?.let { stage ->
        PerdidinhoStage(
            stage,
            onDismiss = perdidinho::dismissStage,
            // O botão extra (ex.: "Ver o resumo") fecha a apresentação e abre a tela.
            onAction = { perdidinho.dismissStage(); onPerdidinhoAction(it) },
        )
    }
    }
    }
}


/** Duração do fade entre telas (ms). */
private const val NAV_FADE_MS = 120

/** Formulário com botão de fechar: margem (24) + botão (48) + folga, para o mascote ficar ao lado dele. */
private val PERDIDINHO_FORM_END_WITH_CLOSE = 76.dp

/**
 * Formulário de despesa com os diálogos que ele abre (calendário, confirmação de apagar e
 * "despesa não existe mais"). Fica numa função só porque as rotas de criar e editar usam o
 * mesmo formulário; cada rota trata depois o seu próprio evento de saída.
 */
@Composable
private fun ExpenseForm(vm: NewExpenseViewModel, back: () -> Unit) {
    var pickingDate by remember { mutableStateOf(false) }
    // rememberSaveable: a pergunta "Apagar?" continua aberta se o aparelho girar.
    var confirmingDelete by rememberSaveable { mutableStateOf(false) }
    NewExpenseScreen(
        amount = vm.amount, onAmountChange = vm::changeAmount,
        description = vm.description, onDescriptionChange = vm::changeDescription,
        category = vm.category, onCategorySelected = vm::changeCategory,
        date = vm.date, onDateSelected = vm::changeDate,
        onPickOtherDate = { pickingDate = true },
        errorMessage = vm.error,
        saving = vm.loading,
        onClose = back,
        onSave = { vm.save() },
        onCancel = back,
        editing = vm.isEditing,
        onDelete = { confirmingDelete = true },
        deleting = vm.deleting,
    )
    if (pickingDate) {
        ExpenseDatePickerDialog(vm.date, vm::changeDate) { pickingDate = false }
    }
    if (confirmingDelete) {
        val cancel = { confirmingDelete = false }
        MessageDialog(
            title = stringResource(R.string.edit_expense_delete_title),
            // Mesmo padrão do "Sair da conta": a ação recomendada (botão em destaque) é a segura.
            primaryText = stringResource(R.string.edit_expense_delete_keep),
            onPrimary = cancel,
            onDismiss = cancel,
            secondaryText = stringResource(R.string.edit_expense_delete),
            onSecondary = {
                confirmingDelete = false
                vm.delete()
            },
        ) {
            // Mostra o que vai sumir: confirma que é a despesa certa antes de apagar.
            DialogBody(stringResource(R.string.edit_expense_delete_body, vm.description.trim(), vm.amount.toBrl()))
        }
    }
    if (vm.missing) {
        // 404: não há o que corrigir no formulário. Avisa e volta para a lista (que já não a terá).
        MessageDialog(
            title = stringResource(R.string.edit_expense_missing_title),
            primaryText = stringResource(R.string.edit_expense_back_to_list),
            onPrimary = back,
            onDismiss = back,
        ) { DialogBody(stringResource(R.string.edit_expense_missing_body)) }
    }
}

/** Formulário de conta fixa com os diálogos dele (desativar e "conta não existe mais"). */
@Composable
private fun BillForm(vm: BillFormViewModel, back: () -> Unit) {
    var confirmingDeactivate by rememberSaveable { mutableStateOf(false) }
    BillFormScreen(
        amount = vm.amount, onAmountChange = vm::changeAmount,
        description = vm.description, onDescriptionChange = vm::changeDescription,
        category = vm.category, onCategorySelected = vm::changeCategory,
        dueDay = vm.dueDay, onDueDayChange = vm::changeDueDay,
        errorMessage = vm.error,
        saving = vm.loading,
        onClose = back,
        onSave = { vm.save() },
        onCancel = back,
        editing = vm.isEditing,
        onDeactivate = { confirmingDeactivate = true },
        deactivating = vm.deleting,
    )
    if (confirmingDeactivate) {
        val cancel = { confirmingDeactivate = false }
        MessageDialog(
            title = stringResource(R.string.edit_bill_deactivate_title),
            primaryText = stringResource(R.string.edit_bill_keep), // a ação em destaque é a segura
            onPrimary = cancel,
            onDismiss = cancel,
            secondaryText = stringResource(R.string.edit_bill_deactivate),
            onSecondary = {
                confirmingDeactivate = false
                vm.deactivate()
            },
        ) { DialogBody(stringResource(R.string.edit_bill_deactivate_body, vm.description.trim())) }
    }
    if (vm.missing) {
        MessageDialog(
            title = stringResource(R.string.edit_bill_missing_title),
            primaryText = stringResource(R.string.edit_bill_back_to_list),
            onPrimary = back,
            onDismiss = back,
        ) { DialogBody(stringResource(R.string.edit_bill_missing_body)) }
    }
}

/**
 * Em quais telas o Perdidinho aparece, e com quais dicas: nas abas e nas telas de adicionar/editar.
 * Fica escondido em login, cadastro, splash, configuração inicial e diálogos (rota nula aqui).
 */
private fun perdidinhoScreenFor(route: String?): PerdidinhoScreen? = when (route) {
    Routes.HOME -> PerdidinhoScreen.Home
    Routes.EXPENSES -> PerdidinhoScreen.Expenses
    Routes.NEW_EXPENSE, Routes.EDIT_EXPENSE -> PerdidinhoScreen.NewExpense
    Routes.GOALS -> PerdidinhoScreen.Goals
    Routes.NEW_GOAL -> PerdidinhoScreen.NewGoal
    Routes.BILLS -> PerdidinhoScreen.Bills
    Routes.NEW_BILL -> PerdidinhoScreen.NewBill
    Routes.EDIT_BILL -> PerdidinhoScreen.EditBill
    Routes.SIMULATE -> PerdidinhoScreen.Simulate
    Routes.PROFILE -> PerdidinhoScreen.Profile
    Routes.CARD_ADVISOR -> PerdidinhoScreen.CardAdvisor
    else -> null
}

/** Telas de formulário: o Perdidinho fica pequeno no canto de cima e some com o teclado aberto. */
private fun isPerdidinhoCompact(screen: PerdidinhoScreen?): Boolean = when (screen) {
    PerdidinhoScreen.NewExpense, PerdidinhoScreen.NewGoal, PerdidinhoScreen.NewBill,
    PerdidinhoScreen.EditBill, PerdidinhoScreen.CardAdvisor -> true
    else -> false
}

/** Nessas telas o canto de cima à direita tem o botão de fechar (48): o mascote fica ao lado dele. */
private fun hasCloseButtonCorner(screen: PerdidinhoScreen?): Boolean = when (screen) {
    PerdidinhoScreen.NewExpense, PerdidinhoScreen.NewBill, PerdidinhoScreen.EditBill -> true
    else -> false
}

/** Diálogos abertos pelas linhas do Perfil. */
private enum class ProfileDialog { PersonalData, Security, About, Terms, Logout, DeleteAccount }

/** Versão do app (versionName do build.gradle), mostrada em "Sobre". */
@Composable
private fun appVersion(): String {
    val context = LocalContext.current
    return remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull() ?: "1.0"
    }
}

/**
 * Deixa os ícones da status bar brancos enquanto a tela de fundo Teal (Splash) está visível
 * e devolve os ícones escuros ao sair.
 */
@Composable
private fun LightStatusBarIcons() {
    val activity = LocalActivity.current as? ComponentActivity ?: return
    // DisposableEffect: o bloco roda ao entrar na tela e `onDispose` roda ao sair.
    DisposableEffect(activity) {
        val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        controller.isAppearanceLightStatusBars = false // false = ícones claros
        onDispose { controller.isAppearanceLightStatusBars = true }
    }
}
