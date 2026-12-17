package com.example.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.models.DashboardSummary
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.BrandSecondary
import com.example.ui.theme.SemanticDanger
import com.example.ui.theme.SemanticSuccess
import com.example.utils.Formatters

@Composable
fun RevenueReportDialog(
  summary: DashboardSummary,
  selectedMonth: String = Formatters.currentMonthKey(),
  onSaveImage: () -> Unit,
  onShareImage: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(15.dp),
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "تقرير الإيرادات والخصومات",
            style = MaterialTheme.typography.titleLarge,
          )
          Text(
            text = "الشهر: ${Formatters.formatMonthArabic(selectedMonth)}",
            style = MaterialTheme.typography.bodySmall,
            color = BrandPrimary,
            fontWeight = FontWeight.SemiBold,
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(imageVector = Icons.Filled.Close, contentDescription = "إغلاق")
        }
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Card 1: Revenue Summary
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(15.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "ملخص الإيرادات",
              style = MaterialTheme.typography.titleMedium,
              color = BrandPrimary,
              fontWeight = FontWeight.Bold,
            )
            ReportRow(
              label = "إجمالي الإيجارات (${summary.totalTenantsCount}):",
              value = Formatters.formatCurrency(summary.totalRentAmount),
              valueColor = MaterialTheme.colorScheme.onSurface,
            )
            ReportRow(
              label = "الإيجارات المدفوعة (${summary.paidTenantsCount}):",
              value = Formatters.formatCurrency(summary.paidRentAmount),
              valueColor = SemanticSuccess,
            )
            ReportRow(
              label = "الإيجارات غير المدفوعة (${summary.unpaidTenantsCount}):",
              value = Formatters.formatCurrency(summary.unpaidRentAmount),
              valueColor = SemanticDanger,
            )
          }
        }

        // Card 2: Discounts
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(15.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "الخصومات",
              style = MaterialTheme.typography.titleMedium,
              color = BrandSecondary,
              fontWeight = FontWeight.Bold,
            )
            ReportRow(
              label = "إجمالي الخصومات (${summary.discountsCount}):",
              value = Formatters.formatCurrency(summary.totalDiscountsAmount),
              valueColor = BrandSecondary,
            )
          }
        }

        // Card 3: Net
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(15.dp),
          colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        ) {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .background(Brush.linearGradient(listOf(BrandPrimary, BrandSecondary)))
                .padding(16.dp)
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "الصافي",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.9f),
              )
              Text(
                text = Formatters.formatCurrency(summary.netRevenue),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
              )
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onSaveImage,
        colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary, contentColor = Color.White),
        modifier = Modifier.testTag("save_report_image_button"),
      ) {
        Icon(imageVector = Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("حفظ كصورة")
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onShareImage,
        modifier = Modifier.testTag("share_report_image_button"),
      ) {
        Icon(imageVector = Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("مشاركة")
      }
    },
  )
}

@Composable
private fun ReportRow(label: String, value: String, valueColor: Color) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.Bold,
      color = valueColor,
    )
  }
}
