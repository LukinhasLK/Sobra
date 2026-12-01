package com.unasp.sobra.ui.perdidinho

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Diz se a pessoa pediu para "reduzir movimento" no aparelho.
 *
 * O Android não tem uma chave única "prefers-reduced-motion" como a web. O mais próximo é a
 * opção "Remover animações" (Acessibilidade) ou "Escala de duração do animador = desligada"
 * (Opções do desenvolvedor): as duas gravam ANIMATOR_DURATION_SCALE = 0.
 *
 * Com `true`, os componentes do Perdidinho não se mexem: nada de piscar, balançar, confete
 * ou entradas animadas. Tudo aparece direto no estado final.
 *
 * Observação: o valor é lido uma vez por composição (remember). Se a pessoa mudar a opção
 * com o app aberto, vale a partir da próxima vez que o componente entrar na tela.
 */
@Composable
fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    // remember(context): só lê de novo se o Context mudar (ex.: Activity recriada).
    return remember(context) {
        // runCatching: no @Preview do Android Studio o ContentResolver pode não existir;
        // nesse caso assumimos "movimento permitido" (escala 1).
        val scale = runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
        scale == 0f
    }
}
