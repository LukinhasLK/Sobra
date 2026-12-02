package com.unasp.sobra.bills.notify

import java.time.Duration
import java.time.LocalDateTime

/** Hora do dia (9h) em que o lembrete de contas roda. */
internal const val BILL_REMINDER_HOUR = 9

/** Milissegundos até a próxima [hour] em ponto: hoje se ainda não passou, senão amanhã. */
internal fun millisUntilNextHour(now: LocalDateTime, hour: Int): Long {
    var next = now.toLocalDate().atTime(hour, 0)
    if (!next.isAfter(now)) next = next.plusDays(1)
    return Duration.between(now, next).toMillis()
}
