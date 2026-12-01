package com.unasp.sobra.ui.viewmodel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue

/**
 * Evento de uma vez só (ex.: "despesa salva, pode sair da tela"), guardado no ViewModel.
 *
 * Por que não um callback? O ViewModel sobrevive à rotação da tela, mas o NavController não:
 * um callback guardado na corrotina navegaria no controller antigo, a navegação se perderia e a
 * pessoa, ainda no formulário, salvaria de novo (registro duplicado). Com o evento, quem navega
 * é a tela que está visível agora, lendo o valor pendente.
 */
class Event<T : Any> {
    var pending by mutableStateOf<T?>(null)
        private set

    fun send(value: T) {
        pending = value
    }

    /** Devolve o valor pendente e o apaga (para não ser tratado duas vezes). */
    fun consume(): T? = pending.also { pending = null }
}

/** Trata o evento assim que ele chega, com o `handler` mais recente (o da tela atual). */
@Composable
fun <T : Any> OnEvent(event: Event<T>, handler: (T) -> Unit) {
    val currentHandler by rememberUpdatedState(handler)
    val value = event.pending
    LaunchedEffect(value) {
        if (value != null) event.consume()?.let { currentHandler(it) }
    }
}
