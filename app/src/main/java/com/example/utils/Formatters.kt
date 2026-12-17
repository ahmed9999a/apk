package com.example.utils

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

object Formatters {
  private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)
  private val monthFormatter = DateTimeFormatter.ofPattern("yyyy-MM", Locale.US)
  private val monthRegex = Regex("""^\d{4}-\d{2}.*""")
  private val currencySymbols = DecimalFormatSymbols(Locale.US)
  private val integerCurrencyFormat = DecimalFormat("#,##0", currencySymbols)
  private val decimalCurrencyFormat = DecimalFormat("#,##0.##", currencySymbols)

  private val ARABIC_MONTHS =
    listOf(
      "يناير",
      "فبراير",
      "مارس",
      "أبريل",
      "مايو",
      "يونيو",
      "يوليو",
      "أغسطس",
      "سبتمبر",
      "أكتوبر",
      "نوفمبر",
      "ديسمبر",
    )

  fun todayIsoDate(): String = LocalDate.now().format(dateFormatter)

  fun currentMonthKey(): String = YearMonth.now().format(monthFormatter)

  fun getMonthKey(dateStr: String?): String {
    val s = dateStr?.trim().orEmpty()
    return if (monthRegex.matches(s)) s.substring(0, 7) else currentMonthKey()
  }

  fun formatMonthArabic(ym: String): String {
    val parts = ym.trim().split("-")
    if (parts.size < 2) return ym
    val year = parts[0]
    val monthIdx = parts[1].toIntOrNull()?.minus(1) ?: return ym
    val monthName = ARABIC_MONTHS.getOrNull(monthIdx) ?: parts[1]
    return "$monthName $year"
  }

  fun shiftMonthKey(ym: String, deltaMonths: Long): String {
    val parsed = runCatching { YearMonth.parse(ym.trim(), monthFormatter) }.getOrElse { YearMonth.now() }
    return parsed.plusMonths(deltaMonths).format(monthFormatter)
  }

  fun defaultDateForMonth(selectedMonth: String): String {
    return if (selectedMonth == currentMonthKey()) todayIsoDate() else "$selectedMonth-01"
  }

  fun cleanApiDate(raw: String?): String {
    if (raw.isNullOrBlank()) return todayIsoDate()
    val beforeT = raw.substringBefore('T').substringBefore(' ').trim()
    return beforeT.ifBlank { todayIsoDate() }
  }

  fun isValidIsoDate(value: String): Boolean {
    return runCatching { LocalDate.parse(value.trim(), dateFormatter) }.isSuccess
  }

  fun formatAmountNumber(amount: Double): String {
    val rounded = kotlin.math.abs(amount - amount.toLong())
    return if (rounded < 0.005) {
      integerCurrencyFormat.format(amount.toLong())
    } else {
      decimalCurrencyFormat.format(amount)
    }
  }

  fun formatCurrency(amount: Double): String {
    return "${formatAmountNumber(amount)} جنيه"
  }

  fun formatSyncTimestamp(millis: Long?): String {
    if (millis == null || millis <= 0L) return "لم تتم المزامنة بعد"
    val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    return formatter.format(Date(millis))
  }

  fun formatShareTimestamp(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    return runCatching {
        val instant = Instant.parse(trimmed)
        val dt = instant.atZone(ZoneId.systemDefault()).toLocalDateTime()
        dt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US))
      }
      .getOrElse { trimmed.replace('T', ' ').take(16) }
  }
}
