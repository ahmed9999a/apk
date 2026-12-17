package com.example.ui.discounts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Discount
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.models.Discount
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RecordSyncBadge
import com.example.ui.theme.BrandSecondary
import com.example.ui.theme.SemanticDanger
import com.example.utils.Formatters
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@Composable
fun DiscountsSection(
  discounts: List<Discount>,
  onAddClick: () -> Unit,
  onDeleteClick: (Discount) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "إدارة الخصومات (${discounts.size})",
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Button(
        onClick = onAddClick,
        shape = RoundedCornerShape(12.dp),
        colors =
          ButtonDefaults.buttonColors(containerColor = BrandSecondary, contentColor = Color.White),
        modifier = Modifier.height(48.dp).testTag("add_discount_button"),
      ) {
        Icon(imageVector = Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = "+ إضافة خصم", style = MaterialTheme.typography.labelLarge)
      }
    }

    if (discounts.isEmpty()) {
      EmptyStateCard(
        icon = Icons.Filled.Discount,
        title = "لا توجد خصومات",
        subtitle = "اضغط على \"+ إضافة خصم\" لتسجيل خصم أو مصروف جديد",
      )
    } else {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "الاسم",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.weight(1.4f),
            )
            Text(
              text = "المبلغ (جنيه)",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.weight(1f),
            )
            Text(
              text = "التاريخ",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.weight(1f),
            )
            Text(
              text = "الإجراءات",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.width(56.dp),
            )
          }

          discounts.forEachIndexed { index, discount ->
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(
                modifier = Modifier.weight(1.4f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = discount.name,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
                RecordSyncBadge(syncState = discount.syncState)
              }

              Text(
                text = Formatters.formatAmountNumber(discount.price),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = BrandSecondary,
                modifier = Modifier.weight(1f),
              )

              Text(
                text = discount.createdAt,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
              )

              IconButton(
                onClick = { onDeleteClick(discount) },
                modifier = Modifier.width(56.dp).testTag("delete_discount_${discount.localId}"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Delete,
                  contentDescription = "حذف ${discount.name}",
                  tint = SemanticDanger,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
            if (index < discounts.lastIndex) {
              HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscountFormDialog(
  defaultDate: String = Formatters.todayIsoDate(),
  isSaving: Boolean,
  onSave: (name: String, price: Double, createdAt: String) -> Unit,
  onDismiss: () -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var priceText by remember { mutableStateOf("") }
  var dateText by remember(defaultDate) { mutableStateOf(defaultDate) }
  var validationError by remember { mutableStateOf<String?>(null) }
  var showDatePicker by remember { mutableStateOf(false) }

  if (showDatePicker) {
    val datePickerState = rememberDatePickerState()
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { millis ->
              dateText =
                Instant.ofEpochMilli(millis)
                  .atZone(ZoneOffset.UTC)
                  .toLocalDate()
                  .format(DateTimeFormatter.ISO_LOCAL_DATE)
            }
            showDatePicker = false
          }
        ) {
          Text("تأكيد")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) { Text("إلغاء") }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(15.dp),
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(text = "إضافة خصم جديد", style = MaterialTheme.typography.titleLarge)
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
        OutlinedTextField(
          value = name,
          onValueChange = {
            name = it
            validationError = null
          },
          label = { Text("الاسم") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("discount_name_input"),
        )

        OutlinedTextField(
          value = priceText,
          onValueChange = {
            priceText = it
            validationError = null
          },
          label = { Text("المبلغ (جنيه)") },
          singleLine = true,
          keyboardOptions =
            KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("discount_amount_input"),
        )

        OutlinedTextField(
          value = dateText,
          onValueChange = {
            dateText = it
            validationError = null
          },
          label = { Text("التاريخ (YYYY-MM-DD)") },
          singleLine = true,
          trailingIcon = {
            IconButton(onClick = { showDatePicker = true }) {
              Icon(imageVector = Icons.Filled.CalendarToday, contentDescription = "اختر التاريخ")
            }
          },
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("discount_date_input"),
        )

        if (!validationError.isNullOrBlank()) {
          Text(
            text = validationError!!,
            style = MaterialTheme.typography.bodySmall,
            color = SemanticDanger,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val trimmedName = name.trim()
          val parsedPrice = priceText.trim().replace(",", "").toDoubleOrNull()
          val trimmedDate = dateText.trim()
          when {
            trimmedName.isEmpty() -> validationError = "يرجى إدخال اسم الخصم"
            parsedPrice == null || parsedPrice <= 0.0 ->
              validationError = "يرجى إدخال مبلغ صحيح أكبر من صفر"
            !Formatters.isValidIsoDate(trimmedDate) ->
              validationError = "يرجى إدخال التاريخ بصيغة YYYY-MM-DD"
            else -> onSave(trimmedName, parsedPrice, trimmedDate)
          }
        },
        enabled = !isSaving,
        colors =
          ButtonDefaults.buttonColors(containerColor = BrandSecondary, contentColor = Color.White),
        modifier = Modifier.testTag("save_discount_button"),
      ) {
        Text("حفظ")
      }
    },
    dismissButton = {
      OutlinedButton(onClick = onDismiss, enabled = !isSaving) { Text("إلغاء") }
    },
  )
}
