package com.unasp.sobra.ui.perdidinho

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.unasp.sobra.perdidinho.PerdidinhoSkins
import com.unasp.sobra.perdidinho.PerdidinhoStore
import com.unasp.sobra.perdidinho.Persona
import com.unasp.sobra.perdidinho.Skin
import java.time.LocalDate

/**
 * A "aparência" do Perdidinho que vale no app inteiro: qual fantasia e qual personalidade.
 *
 * É um objeto único (`object` = singleton, como uma classe Java com só membros static) com estado do
 * Compose: quem lê [skinChoice] ou [persona] dentro de uma tela é redesenhado sozinho quando a
 * pessoa troca. Assim cada Perdidinho (canto da tela, central, conquistas) muda na hora, sem
 * precisar passar parâmetro por todas as telas.
 *
 * Precisa de [attach] uma vez (o PerdidinhoViewModel faz isso ao nascer); antes disso (ex.: nos
 * @Preview) vale o padrão: Clássico e Calmo.
 */
object PerdidinhoLook {
    private var store: PerdidinhoStore? = null

    /** Escolha guardada: id de fantasia ou [PerdidinhoSkins.AUTO]. */
    var skinChoice by mutableStateOf(PerdidinhoSkins.DEFAULT)
        private set

    var persona by mutableStateOf(Persona.DEFAULT)
        private set

    /** Liga ao armazenamento e carrega o que estava salvo. Pode ser chamado várias vezes. */
    fun attach(store: PerdidinhoStore) {
        if (this.store === store) return
        this.store = store
        skinChoice = store.skinChoice
        persona = store.persona
    }

    fun chooseSkin(id: String) {
        if (!PerdidinhoSkins.isValidChoice(id)) return
        skinChoice = id
        store?.skinChoice = id
    }

    fun choosePersona(value: Persona) {
        persona = value
        store?.persona = value
    }
}

/** A fantasia que vale hoje, de acordo com a escolha (datas fora da época e "Automática" já resolvidas). */
@Composable
fun rememberCurrentSkin(): Skin {
    val choice = PerdidinhoLook.skinChoice
    return remember(choice) { PerdidinhoSkins.resolve(choice, LocalDate.now()) }
}
