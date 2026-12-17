package com.example.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Discount
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.models.DashboardSummary
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.BrandSecondary
import com.example.ui.theme.SemanticDanger
import com.example.ui.theme.SemanticSuccess
import com.example.utils.Formatters

private data class SummaryCardSpec(
  val title: String,
  val amountText: String,
  val countText: String,
  val icon: ImageVector,
  val accentColor: Color,
  val isFeaturedNet: Boolean = false,
)

@Composable
fun DashboardSection(
  summary: DashboardSummary,
  onOpenReportDialog: () -> Unit,
  onDownloadWord: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    if (summary.isLoading) {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(24.dp),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          CircularProgressIndicator(color = BrandPrimary, modifier = Modifier.size(28.dp))
          Spacer(modifier = Modifier.size(12.dp))
          Text(
            text = "جاري حساب الإحصائيات...",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    } else {
      val cards =
        listOf(
          SummaryCardSpec(
            title = "إجمالي كل الإيجارات",
            amountText = Formatters.formatCurrency(summary.totalRentAmount),
            countText = "عدد المستأجرين: ${summary.totalTenantsCount}",
            icon = Icons.Filled.AttachMoney,
            accentColor = BrandPrimary,
          ),
          SummaryCardSpec(
            title = "إجمالي الإيجارات المدفوعة",
            amountText = Formatters.formatCurrency(summary.paidRentAmount),
            countText = "المستأجرون المدفوعون: ${summary.paidTenantsCount}",
            icon = Icons.Filled.CheckCircle,
            accentColor = SemanticSuccess,
          ),
          SummaryCardSpec(
            title = "إجمالي الإيجارات غير المدفوعة",
            amountText = Formatters.formatCurrency(summary.unpaidRentAmount),
            countText = "غير المدفوعين: ${summary.unpaidTenantsCount}",
            icon = Icons.Filled.MoneyOff,
            accentColor = SemanticDanger,
          ),
          SummaryCardSpec(
            title = "ما تم خصمه من المدفوع",
            amountText = Formatters.formatCurrency(summary.totalDiscountsAmount),
            countText = "عدد الخصومات: ${summary.discountsCount}",
            icon = Icons.Filled.Discount,
            accentColor = BrandSecondary,
          ),
          SummaryCardSpec(
            title = "الصافي",
            amountText = Formatters.formatCurrency(summary.netRevenue),
            countText = "المدفوع مطروحاً منه الخصومات",
            icon = Icons.Filled.AccountBalanceWallet,
            accentColor = BrandPrimary,
            isFeaturedNet = true,
          ),
        )

      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columns =
          when {
            maxWidth >= 820.dp -> 3
            maxWidth >= 500.dp -> 2
            else -> 2
          }

        val rows = cards.chunked(columns)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          rows.forEach { rowItems ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              rowItems.forEach { item ->
                SummaryMetricCard(
                  spec = item,
                  modifier = Modifier.weight(1f),
                )
              }
              if (rowItems.size < columns && rowItems.none { it.isFeaturedNet }) {
                repeat(columns - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
              }
            }
          }
        }
      }
    }

    // Dashboard Action Buttons
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Button(
        onClick = onOpenReportDialog,
        enabled = !summary.isLoading,
        shape = RoundedCornerShape(12.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = BrandPrimary,
            contentColor = Color.White,
          ),
        modifier = Modifier.weight(1f).height(48.dp).testTag("capture_report_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.PhotoCamera,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.size(6.dp))
        Text(
          text = "📸 التقاط صورة للتقرير",
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          style = MaterialTheme.typography.labelLarge,
        )
      }

      OutlinedButton(
        onClick = onDownloadWord,
        enabled = !summary.isLoading,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.weight(0.85f).height(48.dp).testTag("download_word_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.Description,
          contentDescription = null,
          tint = BrandSecondary,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.size(6.dp))
        Text(
          text = "تحميل Word",
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}

@Composable
private fun SummaryMetricCard(
  spec: SummaryCardSpec,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(15.dp),
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (spec.isFeaturedNet) Color.Transparent else MaterialTheme.colorScheme.surface
      ),
    elevation = CardDefaults.cardElevation(defaultElevation = if (spec.isFeaturedNet) 4.dp else 2.dp),
  ) {
    val contentModifier =
      if (spec.isFeaturedNet) {
        Modifier.fillMaxWidth()
          .background(Brush.linearGradient(listOf(BrandPrimary, BrandSecondary)))
          .padding(14.dp)
      } else {
        Modifier.fillMaxWidth().padding(14.dp)
      }

    Box(modifier = contentModifier) {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = spec.title,
            style = MaterialTheme.typography.labelLarge,
            color =
              if (spec.isFeaturedNet) Color.White.copy(alpha = 0.92f)
              else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Surface(
            shape = RoundedCornerShape(10.dp),
            color =
              if (spec.isFeaturedNet) Color.White.copy(alpha = 0.2f)
              else spec.accentColor.copy(alpha = 0.14f),
          ) {
            Icon(
              imageVector = spec.icon,
              contentDescription = spec.title,
              tint = if (spec.isFeaturedNet) Color.White else spec.accentColor,
              modifier = Modifier.padding(6.dp).size(18.dp),
            )
          }
        }

        Text(
          text = spec.amountText,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = if (spec.isFeaturedNet) Color.White else spec.accentColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )

        Text(
          text = spec.countText,
          style = MaterialTheme.typography.bodySmall,
          color =
            if (spec.isFeaturedNet) Color.White.copy(alpha = 0.85f)
            else MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
