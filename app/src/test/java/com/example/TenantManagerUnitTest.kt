package com.example

import com.example.data.models.DashboardSummary
import com.example.data.models.Discount
import com.example.data.models.RecordSyncState
import com.example.data.models.Tenant
import com.example.data.models.TenantState
import com.example.utils.Formatters
import com.example.utils.WordReportGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TenantManagerUnitTest {

  @Test
  fun `cleanApiDate strips time after T`() {
    assertEquals("2026-12-17", Formatters.cleanApiDate("2026-12-17T14:22:09.123Z"))
    assertEquals("2026-12-17", Formatters.cleanApiDate("2026-12-17"))
  }

  @Test
  fun `formatCurrency formats with thousands separator and egp label`() {
    assertEquals("12,500 جنيه", Formatters.formatCurrency(12500.0))
    assertEquals("1,250.5 جنيه", Formatters.formatCurrency(1250.5))
  }

  @Test
  fun `wordReportGenerator includes totals and tables in RTL arabic`() {
    val summary =
      DashboardSummary(
        totalRentAmount = 4000.0,
        totalTenantsCount = 2,
        paidRentAmount = 2500.0,
        paidTenantsCount = 1,
        unpaidRentAmount = 1500.0,
        unpaidTenantsCount = 1,
        totalDiscountsAmount = 300.0,
        discountsCount = 1,
        netRevenue = 2200.0,
        isLoading = false,
      )
    val tenants =
      listOf(
        Tenant("l1", 1L, "سارة محمود", 2500.0, TenantState.PAID, "2026-12-17", RecordSyncState.SYNCED, 1L)
      )
    val discounts =
      listOf(Discount("d1", 2L, "نظافة", 300.0, "2026-12-17", RecordSyncState.SYNCED, 1L))

    val bytes =
      WordReportGenerator.buildWordDocumentBytes(summary, tenants, discounts, "أحمد", "2026-12")
    val content = String(bytes, Charsets.UTF_8)
    assertTrue(content.contains("dir='rtl'"))
    assertTrue(content.contains("2,200 جنيه"))
    assertTrue(content.contains("سارة محمود"))
    assertTrue(content.contains("نظافة"))
    assertTrue(content.contains("ديسمبر 2026"))
    assertEquals("تقرير_المستأجرين_2026-11.doc", WordReportGenerator.reportFileName("2026-11"))
  }

  @Test
  fun `monthly helpers extract shift and format Arabic month labels`() {
    assertEquals("2026-11", Formatters.getMonthKey("2026-11-15T10:30:00"))
    assertEquals("نوفمبر 2026", Formatters.formatMonthArabic("2026-11"))
    assertEquals("ديسمبر 2026", Formatters.formatMonthArabic("2026-12"))
    assertEquals("2026-11", Formatters.shiftMonthKey("2026-12", -1L))
    assertEquals("2027-01", Formatters.shiftMonthKey("2026-12", 1L))
    assertEquals("2026-02-01", Formatters.defaultDateForMonth("2026-02"))
  }
}
