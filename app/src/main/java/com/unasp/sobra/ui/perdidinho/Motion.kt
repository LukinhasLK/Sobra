package com.unasp.sobra.ui.perdidinho

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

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

/**
 * `true` enquanto o app está visível (STARTED ou mais). Em segundo plano vira `false`: as animações
 * em loop e a "vida própria" do Perdidinho usam isso para parar e não gastar bateria.
 * (Parecido com registrar um LifecycleObserver numa Activity Java, mas já devolvido como estado.)
 */
@Composable
fun rememberAppVisible(): Boolean {
    val owner = LocalLifecycleOwner.current
    var visible by remember(owner) { mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, _ ->
            visible = owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    return visible
}
