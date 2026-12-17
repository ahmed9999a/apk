package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BrandPrimary
import com.example.utils.Formatters

@Composable
fun MonthNavigationBar(
  selectedMonth: String,
  onPreviousMonth: () -> Unit,
  onNextMonth: () -> Unit,
  onGoCurrentMonth: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val currentMonth = Formatters.currentMonthKey()
  val isCurrent = selectedMonth == currentMonth
  val canGoNext = selectedMonth < currentMonth

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(15.dp),
    color = BrandPrimary.copy(alpha = 0.09f),
    border = BorderStroke(1.dp, BrandPrimary.copy(alpha = 0.28f)),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Button(
          onClick = onPreviousMonth,
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary, contentColor = Color.White),
          modifier = Modifier.heightIn(min = 48.dp).testTag("prev_month_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "الشهر السابق",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
          )
        }

        Column(
          modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.CalendarMonth,
              contentDescription = null,
              tint = BrandPrimary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = Formatters.formatMonthArabic(selectedMonth),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              textAlign = TextAlign.Center,
              modifier = Modifier.testTag("selected_month_label"),
            )
          }

          Surface(
            shape = RoundedCornerShape(999.dp),
            color =
              if (isCurrent) BrandPrimary.copy(alpha = 0.16f)
              else Color(0xFFD97706).copy(alpha = 0.18f),
          ) {
            Text(
              text = if (isCurrent) "الشهر الحالي" else "أرشيف محفوظ",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = if (isCurrent) BrandPrimary else Color(0xFFB45309),
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp).testTag("selected_month_badge"),
            )
          }
        }

        Button(
          onClick = onNextMonth,
          enabled = canGoNext,
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = BrandPrimary,
              contentColor = Color.White,
              disabledContainerColor = BrandPrimary.copy(alpha = 0.28f),
              disabledContentColor = Color.White.copy(alpha = 0.65f),
            ),
          modifier = Modifier.heightIn(min = 48.dp).testTag("next_month_button"),
        ) {
          Text(
            text = "الشهر التالي",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
          )
          Spacer(modifier = Modifier.width(4.dp))
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      if (!isCurrent) {
        OutlinedButton(
          onClick = onGoCurrentMonth,
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, BrandPrimary.copy(alpha = 0.45f)),
          modifier = Modifier.heightIn(min = 48.dp).testTag("go_current_month_button"),
        ) {
          Text(
            text = "العودة للشهر الحالي (${Formatters.formatMonthArabic(currentMonth)})",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = BrandPrimary,
          )
        }
      }
    }
  }
}
