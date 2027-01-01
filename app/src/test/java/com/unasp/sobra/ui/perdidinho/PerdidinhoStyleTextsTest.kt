package com.unasp.sobra.ui.perdidinho

import com.unasp.sobra.perdidinho.PerdidinhoSkins
import com.unasp.sobra.perdidinho.Persona
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Confere que catálogo, desenhos e textos andam juntos (ninguém ficou sem desenho ou sem nome). */
class PerdidinhoStyleTextsTest {

    @Test fun todaPecaDoCatalogoTemDesenho_eNenhumDesenhoSobra() {
        assertEquals(PerdidinhoSkins.partSlots.keys, drawnPartIds)
    }

    @Test fun todaFantasiaTemNomeEPecasEmPortugues() {
        assertEquals(PerdidinhoSkins.all.map { it.id }.toSet(), SkinTexts.keys)
        assertEquals("cada fantasia com recursos próprios", SkinTexts.size * 2, SkinTexts.values.flatMap { it.toList() }.toSet().size)
    }

    @Test fun todaPersonalidadeTemNomeEDescricao() {
        assertEquals(Persona.entries.toSet(), PersonaTexts.keys)
        assertTrue(PersonaTexts.values.flatMap { it.toList() }.toSet().size == Persona.entries.size * 2)
    }
}
