package com.unasp.sobra.data

import android.content.Context
import com.unasp.sobra.data.remote.ApiClient
import com.unasp.sobra.perdidinho.PerdidinhoStore

/**
 * "Caixa de ferramentas" do app: cria uma vez e entrega onde precisar (injeção de dependência
 * manual, sem biblioteca). Iniciada em MainActivity.onCreate e também pelo worker da notificação
 * diária, que pode rodar com o app fechado (aí a MainActivity nem chegou a ser criada).
 */
object Graph {
    lateinit var session: SessionStore
        private set
    lateinit var api: ApiClient
        private set
    lateinit var auth: AuthRepository
        private set
    lateinit var home: HomeRepository
        private set
    lateinit var setup: SetupRepository
        private set
    lateinit var expenses: ExpensesRepository
        private set
    lateinit var profile: ProfileRepository
        private set
    lateinit var goals: GoalsRepository
        private set
    lateinit var simulation: SimulationRepository
        private set
    lateinit var perdidinho: PerdidinhoStore
        private set

    /** Já foi iniciada? (`perdidinho` é o último a ser criado em [init]). */
    val isInitialized: Boolean get() = this::perdidinho.isInitialized

    /**
     * Pode ser chamada várias vezes: só a primeira cria os objetos. @Synchronized (igual ao
     * `synchronized` do Java) porque a Activity e o worker podem chamar ao mesmo tempo.
     */
    @Synchronized
    fun init(context: Context) {
        if (isInitialized) return
        session = SessionStore(context.applicationContext)
        api = ApiClient(ApiConfig.BASE_URL, tokenProvider = { session.token }, onSessionExpired = { session.expire() })
        auth = AuthRepository(api, session)
        home = HomeRepository(api)
        setup = SetupRepository(api)
        expenses = ExpensesRepository(api)
        profile = ProfileRepository(api)
        goals = GoalsRepository(api)
        simulation = SimulationRepository(api)
        perdidinho = PerdidinhoStore(context.applicationContext)
    }
}
