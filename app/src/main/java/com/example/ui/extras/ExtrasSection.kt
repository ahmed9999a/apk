package com.example.ui.extras

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WifiOff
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.models.ShareLink
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.SemanticDanger
import com.example.ui.theme.SemanticSuccess
import com.example.utils.Formatters

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExtrasSection(
  uiState: ExtrasUiState,
  isOnline: Boolean,
  hasServerToken: Boolean,
  onCreateShareLink: () -> Unit,
  onRefreshShareLinks: () -> Unit,
  onCopyLink: (ShareLink) -> Unit,
  onPreviewLink: (ShareLink) -> Unit,
  onShareLink: (ShareLink) -> Unit,
  onRevokeLink: (ShareLink) -> Unit,
  modifier: Modifier = Modifier,
) {
  val canUseServer = isOnline && hasServerToken

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(15.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "مشاركة الحساب",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = BrandPrimary,
        )
        Text(
          text = "أنشئ رابطًا خاصًا يسمح لأي شخص بفتح نسخة للعرض فقط من بيانات الحساب، دون صلاحية الإضافة أو التعديل أو الحذف.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (!canUseServer) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFFD97706).copy(alpha = 0.14f),
            border = BorderStroke(1.dp, Color(0xFFD97706).copy(alpha = 0.35f)),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.WifiOff,
                contentDescription = null,
                tint = Color(0xFFB45309),
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = "يتطلب إنشاء أو إدارة روابط المشاركة اتصالاً بالإنترنت وجلسة نشطة على الخادم.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB45309),
              )
            }
          }
        }

        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = onCreateShareLink,
            enabled = canUseServer && !uiState.isCreating,
            shape = RoundedCornerShape(12.dp),
            colors =
              ButtonDefaults.buttonColors(containerColor = BrandPrimary, contentColor = Color.White),
            modifier = Modifier.heightIn(min = 48.dp).testTag("create_share_link_button"),
          ) {
            if (uiState.isCreating) {
              CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp),
              )
            } else {
              Icon(
                imageVector = Icons.Filled.AddLink,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text("إنشاء رابط مشاركة", style = MaterialTheme.typography.labelLarge)
          }

          OutlinedButton(
            onClick = onRefreshShareLinks,
            enabled = canUseServer && !uiState.isLoading,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.heightIn(min = 48.dp).testTag("refresh_share_links_button"),
          ) {
            if (uiState.isLoading) {
              CircularProgressIndicator(
                color = BrandPrimary,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp),
              )
            } else {
              Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text("تحديث الروابط", style = MaterialTheme.typography.labelLarge)
          }
        }

        if (!uiState.statusMessage.isNullOrBlank()) {
          val tint = if (uiState.isErrorStatus) SemanticDanger else SemanticSuccess
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = tint.copy(alpha = 0.12f),
          ) {
            Text(
              text = uiState.statusMessage,
              style = MaterialTheme.typography.bodyMedium,
              color = tint,
              modifier = Modifier.padding(12.dp).testTag("share_status_banner"),
            )
          }
        }

        if (uiState.links.isEmpty() && !uiState.isLoading) {
          EmptyStateCard(
            icon = Icons.Filled.Share,
            title = "لا توجد روابط مشاركة حتى الآن",
            subtitle = "اضغط على \"إنشاء رابط مشاركة\" للحصول على رابط دائم للعرض فقط.",
          )
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            uiState.links.forEach { link ->
              ShareLinkCard(
                link = link,
                isRevoking = uiState.revokingId == link.id.ifBlank { link.token },
                canRevoke = canUseServer,
                onCopyClick = { onCopyLink(link) },
                onPreviewClick = { onPreviewLink(link) },
                onShareClick = { onShareLink(link) },
                onRevokeClick = { onRevokeLink(link) },
              )
            }
          }
        }

        Text(
          text = "يمكن إلغاء أي رابط من قائمة الروابط. لا تشارك الرابط إلا مع الأشخاص المسموح لهم بمشاهدة بياناتك.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShareLinkCard(
  link: ShareLink,
  isRevoking: Boolean,
  canRevoke: Boolean,
  onCopyClick: () -> Unit,
  onPreviewClick: () -> Unit,
  onShareClick: () -> Unit,
  onRevokeClick: () -> Unit,
) {
  val typeLabel = if (link.isPermanent) "رابط دائم" else "رابط مؤقت"
  val statusText = if (!link.isActive) "ملغي" else "$typeLabel (نشط)"
  val timestampText = Formatters.formatShareTimestamp(link.createdAt)
  val headerText = if (timestampText.isNotEmpty()) "$timestampText — $statusText" else statusText

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = headerText,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color = if (link.isActive) MaterialTheme.colorScheme.onSurface else SemanticDanger,
          modifier = Modifier.weight(1f),
        )
      }

      if (link.isActive && link.url.isNotBlank()) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
          Text(
            text = link.url,
            style = MaterialTheme.typography.bodySmall,
            color = BrandPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }

        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          OutlinedButton(
            onClick = onCopyClick,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.heightIn(min = 48.dp).testTag("copy_share_${link.id}"),
          ) {
            Icon(
              imageVector = Icons.Filled.ContentCopy,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("نسخ الرابط")
          }

          OutlinedButton(
            onClick = onPreviewClick,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.heightIn(min = 48.dp).testTag("preview_share_${link.id}"),
          ) {
            Icon(
              imageVector = Icons.Filled.OpenInBrowser,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("معاينة")
          }

          OutlinedButton(
            onClick = onShareClick,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.heightIn(min = 48.dp).testTag("send_share_${link.id}"),
          ) {
            Icon(
              imageVector = Icons.Filled.Share,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("مشاركة")
          }

          Button(
            onClick = onRevokeClick,
            enabled = canRevoke && !isRevoking,
            shape = RoundedCornerShape(10.dp),
            colors =
              ButtonDefaults.buttonColors(containerColor = SemanticDanger, contentColor = Color.White),
            modifier = Modifier.heightIn(min = 48.dp).testTag("revoke_share_${link.id}"),
          ) {
            Icon(
              imageVector = Icons.Filled.LinkOff,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("إلغاء الرابط")
          }
        }
      } else if (link.isActive) {
        Text(
          text = "رابط قديم (أنشئ رابطًا جديدًا للنسخ)",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
          onClick = onRevokeClick,
          enabled = canRevoke && !isRevoking,
          shape = RoundedCornerShape(10.dp),
          colors =
            ButtonDefaults.buttonColors(containerColor = SemanticDanger, contentColor = Color.White),
          modifier = Modifier.heightIn(min = 48.dp).testTag("revoke_share_${link.id}"),
        ) {
          Icon(
            imageVector = Icons.Filled.LinkOff,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text("إلغاء الرابط")
        }
      }
    }
  }
}
