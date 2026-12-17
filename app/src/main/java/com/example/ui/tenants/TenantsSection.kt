package com.example.ui.tenants

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.models.Tenant
import com.example.data.models.TenantState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RecordSyncBadge
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.SemanticDanger
import com.example.ui.theme.SemanticSuccess
import com.example.utils.Formatters

@Composable
fun TenantsSection(
  tenants: List<Tenant>,
  filterState: TenantsFilterState,
  onSearchTypeChange: (TenantSearchType) -> Unit,
  onQueryChange: (String) -> Unit,
  onStateFilterChange: (TenantState?) -> Unit,
  onClearFilters: () -> Unit,
  onAddClick: () -> Unit,
  onEditClick: (Tenant) -> Unit,
  onDeleteClick: (Tenant) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // Header + Add button
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "إدارة المستأجرين (${tenants.size})",
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Button(
        onClick = onAddClick,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary, contentColor = Color.White),
        modifier = Modifier.height(48.dp).testTag("add_tenant_button"),
      ) {
        Icon(imageVector = Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = "+ إضافة مستأجر", style = MaterialTheme.typography.labelLarge)
      }
    }

    // Search & Filtering Card
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(15.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "بحث حسب:",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          TenantSearchType.entries.forEach { type ->
            FilterChip(
              selected = filterState.searchType == type,
              onClick = { onSearchTypeChange(type) },
              label = { Text(type.label) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = BrandPrimary.copy(alpha = 0.16f),
                  selectedLabelColor = BrandPrimary,
                ),
              modifier = Modifier.testTag("search_type_${type.name.lowercase()}"),
            )
          }
        }

        if (filterState.searchType == TenantSearchType.STATE) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            FilterChip(
              selected = filterState.stateFilter == TenantState.PAID,
              onClick = { onStateFilterChange(TenantState.PAID) },
              label = { Text("مدفوع") },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = SemanticSuccess.copy(alpha = 0.18f),
                  selectedLabelColor = SemanticSuccess,
                ),
              modifier = Modifier.weight(1f).testTag("filter_paid_button"),
            )
            FilterChip(
              selected = filterState.stateFilter == TenantState.UNPAID,
              onClick = { onStateFilterChange(TenantState.UNPAID) },
              label = { Text("غير مدفوع") },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = SemanticDanger.copy(alpha = 0.18f),
                  selectedLabelColor = SemanticDanger,
                ),
              modifier = Modifier.weight(1f).testTag("filter_unpaid_button"),
            )
            OutlinedButton(
              onClick = onClearFilters,
              modifier = Modifier.height(48.dp).testTag("clear_filters_button"),
            ) {
              Icon(imageVector = Icons.Filled.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("مسح")
            }
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = filterState.query,
              onValueChange = onQueryChange,
              placeholder = { Text("ابحث بال${filterState.searchType.label}...") },
              leadingIcon = { Icon(imageVector = Icons.Filled.Search, contentDescription = null) },
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f).testTag("tenant_search_input"),
            )
            if (filterState.query.isNotEmpty() || filterState.searchType != TenantSearchType.NAME) {
              OutlinedButton(
                onClick = onClearFilters,
                modifier = Modifier.height(48.dp).testTag("clear_filters_button"),
              ) {
                Text("مسح")
              }
            }
          }
        }
      }
    }

    // Native Table-like List
    if (tenants.isEmpty()) {
      EmptyStateCard(
        icon = Icons.Filled.People,
        title = "لا يوجد مستأجرون",
        subtitle = "اضغط على \"+ إضافة مستأجر\" لإضافة أول مستأجر أو عدّل معايير البحث",
      )
    } else {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          // Table Header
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
              modifier = Modifier.weight(1.3f),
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
              modifier = Modifier.weight(0.95f),
            )
            Text(
              text = "الحالة",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.weight(0.85f),
            )
            Text(
              text = "الإجراءات",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.width(96.dp),
            )
          }

          tenants.forEachIndexed { index, tenant ->
            TenantTableRow(
              tenant = tenant,
              onEditClick = { onEditClick(tenant) },
              onDeleteClick = { onDeleteClick(tenant) },
            )
            if (index < tenants.lastIndex) {
              HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TenantTableRow(
  tenant: Tenant,
  onEditClick: () -> Unit,
  onDeleteClick: () -> Unit,
) {
  val isPaid = tenant.state == TenantState.PAID
  val statusColor = if (isPaid) SemanticSuccess else SemanticDanger

  Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1.3f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = tenant.name,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        RecordSyncBadge(syncState = tenant.syncState)
      }

      Text(
        text = Formatters.formatAmountNumber(tenant.price),
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.weight(1f),
      )

      Text(
        text = tenant.createdAt,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.weight(0.95f),
      )

      Surface(
        shape = RoundedCornerShape(8.dp),
        color = statusColor.copy(alpha = 0.14f),
        modifier = Modifier.weight(0.85f),
      ) {
        Text(
          text = tenant.state.arabicLabel,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = statusColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
        )
      }

      Row(
        modifier = Modifier.width(96.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onEditClick,
          modifier = Modifier.testTag("edit_tenant_${tenant.localId}"),
        ) {
          Icon(
            imageVector = Icons.Filled.Edit,
            contentDescription = "تعديل ${tenant.name}",
            tint = BrandPrimary,
            modifier = Modifier.size(20.dp),
          )
        }
        IconButton(
          onClick = onDeleteClick,
          modifier = Modifier.testTag("delete_tenant_${tenant.localId}"),
        ) {
          Icon(
            imageVector = Icons.Filled.Delete,
            contentDescription = "حذف ${tenant.name}",
            tint = SemanticDanger,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}
