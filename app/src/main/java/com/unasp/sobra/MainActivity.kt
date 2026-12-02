package com.unasp.sobra

import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.unasp.sobra.data.Graph
import com.unasp.sobra.navigation.SobraNavHost
import com.unasp.sobra.perdidinho.notify.PerdidinhoReminders
import com.unasp.sobra.ui.theme.SobraTheme

class MainActivity : ComponentActivity() {
    // Pedido de permissão em tela: precisa ser registrado antes da Activity iniciar (por isso é um campo).
    // Se a pessoa negar, o app segue; as chamadas ao back end mostram o erro de conexão de sempre.
    private val localNetworkPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Splash de sistema (SplashScreen API): precisa vir antes do super.onCreate.
        // Fundo Teal e ícone são definidos em res/values/themes.xml.
        installSplashScreen()
        Graph.init(this) // token da sessão e cliente da API
        // Agenda a dica diária do Perdidinho (KEEP: se já estava agendada, nada muda). Ao sair da
        // conta não é preciso cancelar: o próprio worker não faz nada sem sessão.
        if (Graph.session.token != null) PerdidinhoReminders.schedule(this)
        super.onCreate(savedInstanceState)
        // Edge-to-edge: o app desenha por baixo da status bar e da barra de gestos; as
        // telas usam statusBarsPadding()/navigationBarsPadding() para não ficar atrás delas.
        // "light" = barras transparentes com ícones escuros, pois o app só tem tema claro.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        // Só na primeira abertura: ao girar a tela a Activity é recriada e o pedido não deve repetir.
        if (savedInstanceState == null) requestLocalNetworkIfNeeded()
        setContent {
            SobraTheme {
                SobraNavHost()
            }
        }
    }

    /**
     * Android 17+ (API 37): o acesso à rede local é uma permissão de tempo de execução. O back end
     * de desenvolvimento fica em 10.0.2.2 (rede local do emulador), então sem ela o app não o alcança.
     */
    private fun requestLocalNetworkIfNeeded() {
        if (Build.VERSION.SDK_INT < 37) return // versões antigas não têm essa permissão
        val permission = "android.permission.ACCESS_LOCAL_NETWORK" // string: a constante só existe no SDK 37
        if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
            localNetworkPermission.launch(permission)
        }
    }
}
