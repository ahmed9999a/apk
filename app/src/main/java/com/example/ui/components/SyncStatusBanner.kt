package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.models.ConnectionSyncState
import com.example.data.models.RecordSyncState
import com.example.data.models.SyncStatusInfo
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.SemanticDanger
import com.example.ui.theme.SemanticSuccess
import com.example.ui.theme.SemanticWarning
import com.example.utils.Formatters

@Composable
fun SyncStatusBanner(
  syncStatus: SyncStatusInfo,
  onSyncNow: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val (statusText, accentColor, statusIcon) =
    when (syncStatus.state) {
      ConnectionSyncState.CONNECTED ->
        Triple("🟢 متصل بالخادم — البيانات متزامنة", SemanticSuccess, Icons.Filled.CloudDone)
      ConnectionSyncState.OFFLINE ->
        Triple("🟠 وضع عدم الاتصال — تعمل بالبيانات المحلية", SemanticWarning, Icons.Filled.CloudOff)
      ConnectionSyncState.PENDING_SYNC ->
        Triple("🔵 توجد تعديلات تنتظر المزامنة", BrandPrimary, Icons.Filled.CloudQueue)
      ConnectionSyncState.SYNCING ->
        Triple("🔄 جاري مزامنة التعديلات", BrandPrimary, Icons.Filled.Sync)
      ConnectionSyncState.FAILED ->
        Triple("🔴 فشلت المزامنة — ستتم إعادة المحاولة", SemanticDanger, Icons.Filled.ErrorOutline)
    }

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    if (syncStatus.state == ConnectionSyncState.OFFLINE) {
      Surface(
        modifier = Modifier.fillMaxWidth().testTag("offline_mode_alert"),
        shape = RoundedCornerShape(12.dp),
        color = SemanticWarning.copy(alpha = 0.14f),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.WifiOff,
            contentDescription = "وضع عدم الاتصال",
            tint = SemanticWarning,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = "لا يوجد اتصال بالخادم، أنت تعمل الآن في وضع عدم الاتصال.",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }

    Card(
      modifier = Modifier.fillMaxWidth().testTag("sync_status_banner"),
      shape = RoundedCornerShape(15.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = statusText,
              style = MaterialTheme.typography.titleSmall,
              color = accentColor,
              fontWeight = FontWeight.Bold,
            )
          }

          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color =
                if (syncStatus.pendingCount > 0) BrandPrimary.copy(alpha = 0.14f)
                else MaterialTheme.colorScheme.surfaceVariant,
            ) {
              Text(
                text = "بانتظار المزامنة: ${syncStatus.pendingCount}",
                style = MaterialTheme.typography.labelSmall,
                color =
                  if (syncStatus.pendingCount > 0) BrandPrimary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }

          Text(
            text = "آخر اتصال ناجح: ${Formatters.formatSyncTimestamp(syncStatus.lastServerContactMillis)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "آخر مزامنة ناجحة: ${Formatters.formatSyncTimestamp(syncStatus.lastSyncTimeMillis)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          if (!syncStatus.lastErrorMessage.isNullOrBlank() && syncStatus.state == ConnectionSyncState.FAILED) {
            Text(
              text = syncStatus.lastErrorMessage,
              style = MaterialTheme.typography.bodySmall,
              color = SemanticDanger,
            )
          }
        }

        Spacer(modifier = Modifier.width(8.dp))

        IconButton(
          onClick = onSyncNow,
          enabled = syncStatus.state != ConnectionSyncState.SYNCING,
          modifier = Modifier.testTag("sync_now_button"),
        ) {
          Icon(
            imageVector = statusIcon,
            contentDescription = "مزامنة الآن",
            tint = accentColor,
            modifier = Modifier.size(24.dp),
          )
        }
      }
    }
  }
}

@Composable
fun RecordSyncBadge(syncState: RecordSyncState, modifier: Modifier = Modifier) {
  val (label, color, icon) =
    when (syncState) {
      RecordSyncState.SYNCED -> Triple("متزامن", SemanticSuccess, Icons.Filled.CloudDone)
      RecordSyncState.PENDING_CREATE,
      RecordSyncState.PENDING_UPDATE -> Triple("محلي (بانتظار المزامنة)", SemanticWarning, Icons.Filled.Sync)
      RecordSyncState.PENDING_DELETE -> Triple("قيد الحذف", SemanticDanger, Icons.Filled.CloudOff)
    }

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(8.dp),
    color = color.copy(alpha = 0.12f),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = color,
        modifier = Modifier.size(13.dp),
      )
      Text(text = label, style = MaterialTheme.typography.labelSmall, color = color)
    }
  }
}
