package com.example.utils

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.models.DashboardSummary
import java.io.File
import java.io.FileOutputStream

object ReportImageExporter {

  fun renderReportBitmap(
    context: Context,
    summary: DashboardSummary,
    userName: String,
    selectedMonth: String = Formatters.currentMonthKey(),
  ): Bitmap {
    val width = 1080
    val height = 1420
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val cairoTypeface =
      runCatching { ResourcesCompat.getFont(context, R.font.cairo) }.getOrNull()
        ?: Typeface.DEFAULT_BOLD
    val tajawalTypeface =
      runCatching { ResourcesCompat.getFont(context, R.font.tajawal) }.getOrNull()
        ?: Typeface.DEFAULT

    // Background
    canvas.drawColor(Color.parseColor("#F5F7FB"))

    // Top gradient banner
    val headerPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader =
          LinearGradient(
            0f,
            0f,
            width.toFloat(),
            280f,
            Color.parseColor("#667EEA"),
            Color.parseColor("#764BA2"),
            Shader.TileMode.CLAMP,
          )
      }
    canvas.drawRoundRect(RectF(40f, 40f, width - 40f, 270f), 28f, 28f, headerPaint)

    drawRtlText(
      canvas = canvas,
      text = "تقرير الإيرادات والخصومات",
      x = 80f,
      y = 78f,
      maxWidth = width - 160,
      size = 46f,
      color = Color.WHITE,
      typeface = cairoTypeface,
      bold = true,
    )
    drawRtlText(
      canvas = canvas,
      text = "الشهر: ${Formatters.formatMonthArabic(selectedMonth)}   •   المستخدم: $userName",
      x = 80f,
      y = 165f,
      maxWidth = width - 160,
      size = 28f,
      color = Color.parseColor("#E0E7FF"),
      typeface = tajawalTypeface,
      bold = false,
    )

    // Card 1: Revenue Summary
    drawCardBackground(canvas, 40f, 305f, width - 40f, 700f)
    drawRtlText(
      canvas,
      "ملخص الإيرادات",
      80f,
      335f,
      width - 160,
      36f,
      Color.parseColor("#667EEA"),
      cairoTypeface,
      true,
    )
    drawMetricLine(
      canvas,
      "إجمالي الإيجارات (${summary.totalTenantsCount} مستأجر)",
      Formatters.formatCurrency(summary.totalRentAmount),
      415f,
      width,
      Color.parseColor("#1E293B"),
      tajawalTypeface,
      cairoTypeface,
    )
    drawMetricLine(
      canvas,
      "الإيجارات المدفوعة (${summary.paidTenantsCount} مستأجر)",
      Formatters.formatCurrency(summary.paidRentAmount),
      505f,
      width,
      Color.parseColor("#10B981"),
      tajawalTypeface,
      cairoTypeface,
    )
    drawMetricLine(
      canvas,
      "الإيجارات غير المدفوعة (${summary.unpaidTenantsCount} مستأجر)",
      Formatters.formatCurrency(summary.unpaidRentAmount),
      595f,
      width,
      Color.parseColor("#EF4444"),
      tajawalTypeface,
      cairoTypeface,
    )

    // Card 2: Discounts
    drawCardBackground(canvas, 40f, 735f, width - 40f, 975f)
    drawRtlText(
      canvas,
      "الخصومات",
      80f,
      765f,
      width - 160,
      36f,
      Color.parseColor("#764BA2"),
      cairoTypeface,
      true,
    )
    drawMetricLine(
      canvas,
      "إجمالي الخصومات (${summary.discountsCount} خصم)",
      Formatters.formatCurrency(summary.totalDiscountsAmount),
      845f,
      width,
      Color.parseColor("#764BA2"),
      tajawalTypeface,
      cairoTypeface,
    )

    // Card 3: Net Revenue (gradient)
    val netPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader =
          LinearGradient(
            40f,
            1015f,
            width - 40f,
            1285f,
            Color.parseColor("#667EEA"),
            Color.parseColor("#764BA2"),
            Shader.TileMode.CLAMP,
          )
      }
    canvas.drawRoundRect(RectF(40f, 1015f, width - 40f, 1285f), 28f, 28f, netPaint)
    drawRtlText(
      canvas,
      "الصافي (صافي الإيرادات)",
      80f,
      1055f,
      width - 160,
      36f,
      Color.parseColor("#E0E7FF"),
      cairoTypeface,
      true,
    )
    drawRtlText(
      canvas,
      Formatters.formatCurrency(summary.netRevenue),
      80f,
      1130f,
      width - 160,
      58f,
      Color.WHITE,
      cairoTypeface,
      true,
    )

    // Footer
    drawRtlText(
      canvas,
      "تم الإنشاء بواسطة تطبيق إدارة الإيجارات",
      80f,
      1335f,
      width - 160,
      24f,
      Color.parseColor("#64748B"),
      tajawalTypeface,
      false,
    )

    return bitmap
  }

  private fun drawCardBackground(
    canvas: Canvas,
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
  ) {
    val shadowPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(20, 15, 23, 42) }
    canvas.drawRoundRect(RectF(left, top + 6f, right, bottom + 6f), 26f, 26f, shadowPaint)

    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    canvas.drawRoundRect(RectF(left, top, right, bottom), 26f, 26f, cardPaint)
  }

  private fun drawMetricLine(
    canvas: Canvas,
    label: String,
    value: String,
    y: Float,
    width: Int,
    valueColor: Int,
    labelFont: Typeface,
    valueFont: Typeface,
  ) {
    drawRtlText(
      canvas = canvas,
      text = label,
      x = 80f,
      y = y,
      maxWidth = width - 160,
      size = 30f,
      color = Color.parseColor("#475569"),
      typeface = labelFont,
      bold = false,
      align = Layout.Alignment.ALIGN_NORMAL,
    )
    drawRtlText(
      canvas = canvas,
      text = value,
      x = 80f,
      y = y,
      maxWidth = width - 160,
      size = 32f,
      color = valueColor,
      typeface = valueFont,
      bold = true,
      align = Layout.Alignment.ALIGN_OPPOSITE,
    )
  }

  private fun drawRtlText(
    canvas: Canvas,
    text: String,
    x: Float,
    y: Float,
    maxWidth: Int,
    size: Float,
    color: Int,
    typeface: Typeface,
    bold: Boolean,
    align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
  ) {
    val paint =
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        this.textSize = size
        this.typeface =
          if (bold) Typeface.create(typeface, Typeface.BOLD) else Typeface.create(typeface, Typeface.NORMAL)
      }
    val layout =
      StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidth)
        .setAlignment(align)
        .setIncludePad(false)
        .build()
    canvas.save()
    canvas.translate(x, y)
    layout.draw(canvas)
    canvas.restore()
  }

  fun saveToMediaStoreOrNull(
    context: Context,
    bitmap: Bitmap,
    selectedMonth: String = Formatters.currentMonthKey(),
  ): Uri? {
    val fileName = "تقرير_الإيرادات_${selectedMonth}_${System.currentTimeMillis() % 10000}.png"
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
      return null
    }
    val values =
      ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/TenantManager")
        put(MediaStore.Images.Media.IS_PENDING, 1)
      }
    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
    return runCatching {
        resolver.openOutputStream(uri)?.use { out ->
          bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        uri
      }
      .getOrNull()
  }

  fun writeBitmapToUri(context: Context, uri: Uri, bitmap: Bitmap): Boolean {
    return runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
          bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        true
      }
      .getOrDefault(false)
  }

  fun createShareUri(context: Context, bitmap: Bitmap): Uri? {
    return runCatching {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "revenue_report_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
      }
      .getOrNull()
  }
}
