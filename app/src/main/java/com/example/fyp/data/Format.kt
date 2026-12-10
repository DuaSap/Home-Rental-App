package com.example.fyp.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Vietnamese formatting helpers: 2.450.000đ, "Tháng 12 / 2026", 05/01/2027. */
object Fmt {
    private val vi = Locale("vi", "VN")

    fun money(v: Number): String {
        val s = String.format(Locale.US, "%,d", Math.round(v.toDouble()))
        return s.replace(',', '.')
    }

    fun vnd(v: Number) = money(v) + "đ"

    /** "18,6" million for stat tiles. */
    fun millions(v: Number): String {
        val m = v.toDouble() / 1_000_000.0
        return if (m >= 100) String.format(Locale.US, "%.0f", m) else String.format(Locale.US, "%.1f", m).replace('.', ',')
    }

    fun date(ms: Long): String = if (ms <= 0) "—" else SimpleDateFormat("dd/MM/yyyy", vi).format(Date(ms))
    fun dayMonth(ms: Long): String = if (ms <= 0) "—" else SimpleDateFormat("dd/MM", vi).format(Date(ms))
    fun time(ms: Long): String = if (ms <= 0) "" else SimpleDateFormat("HH:mm", vi).format(Date(ms))
    fun dateTime(ms: Long): String = if (ms <= 0) "—" else SimpleDateFormat("HH:mm, dd/MM/yyyy", vi).format(Date(ms))

    /** "Hôm nay", "Hôm qua", otherwise dd/MM. */
    fun relativeDay(ms: Long): String {
        val d = Calendar.getInstance().apply { timeInMillis = ms }
        val now = Calendar.getInstance()
        val days = ((startOfDay(now) - startOfDay(d)) / 86_400_000L).toInt()
        return when (days) { 0 -> "Hôm nay"; 1 -> "Hôm qua"; else -> dayMonth(ms) }
    }

    private fun startOfDay(c: Calendar): Long = (c.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    /** "Vừa xong", "5 phút trước", "2 giờ trước", "Hôm qua", "dd/MM". */
    fun ago(ms: Long): String {
        if (ms <= 0) return ""
        val diff = System.currentTimeMillis() - ms
        return when {
            diff < 60_000 -> "Vừa xong"
            diff < 3_600_000 -> "${diff / 60_000} phút trước"
            relativeDay(ms) == "Hôm nay" -> "${diff / 3_600_000} giờ trước"
            else -> relativeDay(ms)
        }
    }

    /** Short time for lists: HH:mm today, "Hôm qua", else dd/MM. */
    fun listTime(ms: Long): String = when (val d = relativeDay(ms)) { "Hôm nay" -> time(ms); else -> d }

    fun daysUntil(ms: Long): Int {
        val now = Calendar.getInstance()
        val d = Calendar.getInstance().apply { timeInMillis = ms }
        return ((startOfDay(d) - startOfDay(now)) / 86_400_000L).toInt()
    }
}

/** A calendar month, stored in Firestore as "yyyy-MM". */
data class YearMonth(val year: Int, val month: Int) : Comparable<YearMonth> {
    val key get() = String.format(Locale.US, "%04d-%02d", year, month)
    val label get() = "Tháng $month / $year"
    val short get() = "T$month"
    fun prev() = if (month == 1) YearMonth(year - 1, 12) else YearMonth(year, month - 1)
    fun next() = if (month == 12) YearMonth(year + 1, 1) else YearMonth(year, month + 1)
    override fun compareTo(other: YearMonth) = compareValuesBy(this, other, { it.year }, { it.month })

    /** Due date for this month's bill: the 5th of the following month. */
    fun dueDate(): Long = Calendar.getInstance().apply {
        val n = next(); set(n.year, n.month - 1, 5, 23, 59, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    companion object {
        fun now(): YearMonth = Calendar.getInstance().let { YearMonth(it.get(Calendar.YEAR), it.get(Calendar.MONTH) + 1) }
        fun parse(key: String): YearMonth? {
            val p = key.take(7).split("-")
            return if (p.size == 2) YearMonth(p[0].toIntOrNull() ?: return null, p[1].toIntOrNull() ?: return null) else null
        }
        fun labelOf(key: String) = parse(key)?.label ?: key
        fun monthNumberOf(key: String) = parse(key)?.month ?: 0
    }
}
