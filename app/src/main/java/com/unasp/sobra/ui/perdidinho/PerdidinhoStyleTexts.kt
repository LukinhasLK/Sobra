package com.unasp.sobra.ui.perdidinho

import com.unasp.sobra.R
import com.unasp.sobra.perdidinho.Persona

// Ligação entre os ids (fantasias e personalidades) e os textos em res/values/strings_perdidinho_extra.xml.
// Fica num arquivo próprio, sem estilos de texto, para o teste de unidade conferir que nenhum id ficou
// sem texto (o arquivo do seletor tem estilos com fontes, que não carregam fora do Android).

/** Textos de cada fantasia: (nome, peças em português para o leitor de tela). */
internal val SkinTexts: Map<String, Pair<Int, Int>> = mapOf(
    "classico" to (R.string.perdidinho_skin_classico to R.string.perdidinho_skin_classico_pieces),
    "cavalheiro" to (R.string.perdidinho_skin_cavalheiro to R.string.perdidinho_skin_cavalheiro_pieces),
    "executivo" to (R.string.perdidinho_skin_executivo to R.string.perdidinho_skin_executivo_pieces),
    "formando" to (R.string.perdidinho_skin_formando to R.string.perdidinho_skin_formando_pieces),
    "mago" to (R.string.perdidinho_skin_mago to R.string.perdidinho_skin_mago_pieces),
    "foco" to (R.string.perdidinho_skin_foco to R.string.perdidinho_skin_foco_pieces),
    "investidor" to (R.string.perdidinho_skin_investidor to R.string.perdidinho_skin_investidor_pieces),
    "cofrinho" to (R.string.perdidinho_skin_cofrinho to R.string.perdidinho_skin_cofrinho_pieces),
    "analista" to (R.string.perdidinho_skin_analista to R.string.perdidinho_skin_analista_pieces),
    "pirata" to (R.string.perdidinho_skin_pirata to R.string.perdidinho_skin_pirata_pieces),
    "astronauta" to (R.string.perdidinho_skin_astronauta to R.string.perdidinho_skin_astronauta_pieces),
    "chef" to (R.string.perdidinho_skin_chef to R.string.perdidinho_skin_chef_pieces),
    "detetive" to (R.string.perdidinho_skin_detetive to R.string.perdidinho_skin_detetive_pieces),
    "ninja" to (R.string.perdidinho_skin_ninja to R.string.perdidinho_skin_ninja_pieces),
    "rockstar" to (R.string.perdidinho_skin_rockstar to R.string.perdidinho_skin_rockstar_pieces),
    "treinador" to (R.string.perdidinho_skin_treinador to R.string.perdidinho_skin_treinador_pieces),
    "natal" to (R.string.perdidinho_skin_natal to R.string.perdidinho_skin_natal_pieces),
    "halloween" to (R.string.perdidinho_skin_halloween to R.string.perdidinho_skin_halloween_pieces),
    "junina" to (R.string.perdidinho_skin_junina to R.string.perdidinho_skin_junina_pieces),
    "copa" to (R.string.perdidinho_skin_copa to R.string.perdidinho_skin_copa_pieces),
)

/** Textos de cada personalidade: (nome, descrição). */
internal val PersonaTexts: Map<Persona, Pair<Int, Int>> = mapOf(
    Persona.Calmo to (R.string.perdidinho_persona_calmo to R.string.perdidinho_persona_calmo_desc),
    Persona.Animado to (R.string.perdidinho_persona_animado to R.string.perdidinho_persona_animado_desc),
    Persona.Professor to (R.string.perdidinho_persona_professor to R.string.perdidinho_persona_professor_desc),
    Persona.Treinador to (R.string.perdidinho_persona_treinador to R.string.perdidinho_persona_treinador_desc),
    Persona.Zen to (R.string.perdidinho_persona_zen to R.string.perdidinho_persona_zen_desc),
    Persona.Piadista to (R.string.perdidinho_persona_piadista to R.string.perdidinho_persona_piadista_desc),
)
