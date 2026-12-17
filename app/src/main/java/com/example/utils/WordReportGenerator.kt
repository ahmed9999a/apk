package com.example.utils

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.models.DashboardSummary
import com.example.data.models.Discount
import com.example.data.models.Tenant
import java.io.File
import java.io.FileOutputStream

object WordReportGenerator {
  const val REPORT_FILE_NAME = "تقرير_المستأجرين.doc"

  fun reportFileName(selectedMonth: String): String = "تقرير_المستأجرين_${selectedMonth}.doc"

  fun buildWordDocumentBytes(
    summary: DashboardSummary,
    tenants: List<Tenant>,
    discounts: List<Discount>,
    userName: String,
    selectedMonth: String = Formatters.currentMonthKey(),
  ): ByteArray {
    val html = buildString {
      append("<html xmlns:o='urn:schemas-microsoft-com:office:office' ")
      append("xmlns:w='urn:schemas-microsoft-com:office:word' ")
      append("xmlns='http://www.w3.org/TR/REC-html40' dir='rtl' lang='ar'>")
      append("<head><meta charset='UTF-8'>")
      append("<style>")
      append("body { font-family: Arial, Tahoma, sans-serif; direction: rtl; text-align: right; color: #1E293B; padding: 24px; }")
      append("h1 { color: #667EEA; border-bottom: 2px solid #667EEA; padding-bottom: 8px; }")
      append("h2 { color: #764BA2; margin-top: 24px; }")
      append("table { width: 100%; border-collapse: collapse; margin-top: 12px; }")
      append("th, td { border: 1px solid #CBD5E1; padding: 8px 10px; text-align: right; }")
      append("th { background-color: #667EEA; color: #FFFFFF; }")
      append(".paid { color: #10B981; font-weight: bold; }")
      append(".unpaid { color: #EF4444; font-weight: bold; }")
      append(".summary-box { background-color: #F8FAFC; border: 1px solid #E2E8F0; padding: 12px; margin-bottom: 16px; }")
      append("</style></head><body>")

      append("<h1>تقرير المستأجرين والإيرادات — ${escapeHtml(Formatters.formatMonthArabic(selectedMonth))}</h1>")
      append("<p>المستخدم: ${escapeHtml(userName)} &nbsp;|&nbsp; الشهر: ${escapeHtml(selectedMonth)} &nbsp;|&nbsp; تاريخ الإنشاء: ${Formatters.todayIsoDate()}</p>")

      append("<h2>الملخص المالي</h2>")
      append("<table>")
      append("<tr><th>البند</th><th>المبلغ</th><th>التفاصيل</th></tr>")
      append("<tr><td>إجمالي الإيجارات</td><td>${Formatters.formatCurrency(summary.totalRentAmount)}</td><td>عدد المستأجرين: ${summary.totalTenantsCount}</td></tr>")
      append("<tr><td>الإيجارات المدفوعة</td><td class='paid'>${Formatters.formatCurrency(summary.paidRentAmount)}</td><td>عدد المدفوعين: ${summary.paidTenantsCount}</td></tr>")
      append("<tr><td>الإيجارات غير المدفوعة</td><td class='unpaid'>${Formatters.formatCurrency(summary.unpaidRentAmount)}</td><td>عدد غير المدفوعين: ${summary.unpaidTenantsCount}</td></tr>")
      append("<tr><td>إجمالي الخصومات</td><td>${Formatters.formatCurrency(summary.totalDiscountsAmount)}</td><td>عدد الخصومات: ${summary.discountsCount}</td></tr>")
      append("<tr><th>صافي الإيرادات</th><th colspan='2'>${Formatters.formatCurrency(summary.netRevenue)}</th></tr>")
      append("</table>")

      append("<h2>تفاصيل المستأجرين (${tenants.size})</h2>")
      if (tenants.isEmpty()) {
        append("<p>لا توجد بيانات مستأجرين.</p>")
      } else {
        append("<table>")
        append("<tr><th>#</th><th>الاسم</th><th>المبلغ (جنيه)</th><th>التاريخ</th><th>الحالة</th></tr>")
        tenants.forEachIndexed { idx, tenant ->
          val cls = if (tenant.state.apiValue == "paid") "paid" else "unpaid"
          append("<tr>")
          append("<td>${idx + 1}</td>")
          append("<td>${escapeHtml(tenant.name)}</td>")
          append("<td>${Formatters.formatCurrency(tenant.price)}</td>")
          append("<td>${escapeHtml(tenant.createdAt)}</td>")
          append("<td class='$cls'>${tenant.state.arabicLabel}</td>")
          append("</tr>")
        }
        append("</table>")
      }

      append("<h2>تفاصيل الخصومات (${discounts.size})</h2>")
      if (discounts.isEmpty()) {
        append("<p>لا توجد خصومات مسجلة.</p>")
      } else {
        append("<table>")
        append("<tr><th>#</th><th>الاسم</th><th>المبلغ (جنيه)</th><th>التاريخ</th></tr>")
        discounts.forEachIndexed { idx, discount ->
          append("<tr>")
          append("<td>${idx + 1}</td>")
          append("<td>${escapeHtml(discount.name)}</td>")
          append("<td>${Formatters.formatCurrency(discount.price)}</td>")
          append("<td>${escapeHtml(discount.createdAt)}</td>")
          append("</tr>")
        }
        append("</table>")
      }

      append("</body></html>")
    }
    // Include UTF-8 BOM so Microsoft Word renders Arabic characters cleanly
    val bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
    return bom + html.toByteArray(Charsets.UTF_8)
  }

  fun saveToDownloadsOrNull(
    context: Context,
    bytes: ByteArray,
    fileName: String = REPORT_FILE_NAME,
  ): Uri? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
    val values =
      ContentValues().apply {
        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
        put(MediaStore.Downloads.MIME_TYPE, "application/msword")
        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        put(MediaStore.Downloads.IS_PENDING, 1)
      }
    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
    return runCatching {
        resolver.openOutputStream(uri)?.use { it.write(bytes) }
        values.clear()
        values.put(MediaStore.Downloads.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        uri
      }
      .getOrNull()
  }

  fun writeBytesToUri(context: Context, uri: Uri, bytes: ByteArray): Boolean {
    return runCatching {
        context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
        true
      }
      .getOrDefault(false)
  }

  fun createShareUri(
    context: Context,
    bytes: ByteArray,
    fileName: String = REPORT_FILE_NAME,
  ): Uri? {
    return runCatching {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { it.write(bytes) }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
      }
      .getOrNull()
  }

  private fun escapeHtml(input: String): String {
    return input
      .replace("&", "&amp;")
      .replace("<", "&lt;")
      .replace(">", "&gt;")
      .replace("\"", "&quot;")
  }
}
