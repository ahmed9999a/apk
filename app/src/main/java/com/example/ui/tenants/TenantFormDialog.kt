package com.example.ui.tenants

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.models.Tenant
import com.example.data.models.TenantState
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.SemanticDanger
import com.example.ui.theme.SemanticSuccess
import com.example.utils.Formatters
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TenantFormDialog(
  initialTenant: Tenant?,
  defaultDate: String = Formatters.todayIsoDate(),
  isSaving: Boolean,
  onSave: (name: String, price: Double, state: TenantState, createdAt: String) -> Unit,
  onDismiss: () -> Unit,
) {
  var name by remember(initialTenant) { mutableStateOf(initialTenant?.name ?: "") }
  var priceText by remember(initialTenant) {
    mutableStateOf(
      initialTenant?.let {
        if (it.price % 1.0 == 0.0) it.price.toLong().toString() else it.price.toString()
      } ?: ""
    )
  }
  var dateText by remember(initialTenant, defaultDate) {
    mutableStateOf(initialTenant?.createdAt ?: defaultDate)
  }
  var selectedState by remember(initialTenant) {
    mutableStateOf(initialTenant?.state ?: TenantState.PAID)
  }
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
              val formatted =
                Instant.ofEpochMilli(millis)
                  .atZone(ZoneOffset.UTC)
                  .toLocalDate()
                  .format(DateTimeFormatter.ISO_LOCAL_DATE)
              dateText = formatted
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
        Text(
          text = if (initialTenant == null) "إضافة مستأجر جديد" else "تعديل بيانات المستأجر",
          style = MaterialTheme.typography.titleLarge,
        )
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
          modifier = Modifier.fillMaxWidth().testTag("tenant_name_input"),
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
          modifier = Modifier.fillMaxWidth().testTag("tenant_amount_input"),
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
          modifier = Modifier.fillMaxWidth().testTag("tenant_date_input"),
        )

        Text(
          text = "الحالة",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          FilterChip(
            selected = selectedState == TenantState.PAID,
            onClick = { selectedState = TenantState.PAID },
            label = { Text("مدفوع") },
            leadingIcon = {
              Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
            },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = SemanticSuccess.copy(alpha = 0.18f),
                selectedLabelColor = SemanticSuccess,
                selectedLeadingIconColor = SemanticSuccess,
              ),
            modifier = Modifier.weight(1f).testTag("tenant_state_paid_chip"),
          )

          FilterChip(
            selected = selectedState == TenantState.UNPAID,
            onClick = { selectedState = TenantState.UNPAID },
            label = { Text("غير مدفوع") },
            leadingIcon = {
              Icon(
                imageVector = Icons.Filled.MoneyOff,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
            },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = SemanticDanger.copy(alpha = 0.18f),
                selectedLabelColor = SemanticDanger,
                selectedLeadingIconColor = SemanticDanger,
              ),
            modifier = Modifier.weight(1f).testTag("tenant_state_unpaid_chip"),
          )
        }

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
            trimmedName.isEmpty() -> validationError = "يرجى إدخال اسم المستأجر"
            parsedPrice == null || parsedPrice <= 0.0 ->
              validationError = "يرجى إدخال مبلغ صحيح أكبر من صفر"
            !Formatters.isValidIsoDate(trimmedDate) ->
              validationError = "يرجى إدخال التاريخ بصيغة YYYY-MM-DD"
            else -> onSave(trimmedName, parsedPrice, selectedState, trimmedDate)
          }
        },
        enabled = !isSaving,
        colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary, contentColor = Color.White),
        modifier = Modifier.testTag("save_tenant_button"),
      ) {
        Text("حفظ")
      }
    },
    dismissButton = {
      OutlinedButton(onClick = onDismiss, enabled = !isSaving) { Text("إلغاء") }
    },
  )
}
