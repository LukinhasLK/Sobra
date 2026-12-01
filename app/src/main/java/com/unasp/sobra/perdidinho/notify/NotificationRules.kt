package com.unasp.sobra.perdidinho.notify

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/*
 * Regras puras da notificação diária (sem Android), para poder testar com JUnit comum.
 */

/** Hora do dia em que a dica costuma chegar (20h: depois do horário do lembrete de anotar gastos). */
internal const val REMINDER_HOUR = 20

/** Quantos ids de dicas já enviadas guardar (os mais antigos saem; evita a lista crescer para sempre). */
internal const val MAX_REMEMBERED_IDS = 100

/**
 * Milissegundos de [now] até a próxima vez em que o relógio marca [hour]:00.
 * Se já passou dessa hora hoje (ou é exatamente ela), conta até amanhã.
 */
fun millisUntilNext(now: LocalDateTime, hour: Int): Long {
    var next = now.toLocalDate().atTime(LocalTime.of(hour, 0))
    if (!next.isAfter(now)) next = next.plusDays(1)
    return Duration.between(now, next).toMillis()
}

/**
 * Pode mandar a dica [tipId] hoje? Só se nada foi enviado [today] (no máximo uma por dia) e
 * essa dica nunca foi enviada antes (os ids já trazem mês/data quando a dica pode se repetir).
 */
fun shouldNotify(lastDate: LocalDate?, notifiedIds: List<String>, tipId: String, today: LocalDate): Boolean =
    lastDate != today && tipId !in notifiedIds

/** Lista de ids depois de enviar [tipId]: entra no fim e só ficam os [max] mais recentes. */
fun rememberId(notifiedIds: List<String>, tipId: String, max: Int = MAX_REMEMBERED_IDS): List<String> =
    (notifiedIds - tipId + tipId).takeLast(max)
