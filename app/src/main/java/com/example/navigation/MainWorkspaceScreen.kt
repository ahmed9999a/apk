package com.example.navigation

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Discount
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.models.ConnectionSyncState
import com.example.data.models.Discount
import com.example.data.models.ShareLink
import com.example.data.models.Tenant
import com.example.data.models.UserSession
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.MonthNavigationBar
import com.example.ui.components.SyncStatusBanner
import com.example.ui.dashboard.DashboardSection
import com.example.ui.dashboard.DashboardViewModel
import com.example.ui.dashboard.RevenueReportDialog
import com.example.ui.discounts.DiscountFormDialog
import com.example.ui.discounts.DiscountsSection
import com.example.ui.discounts.DiscountsViewModel
import com.example.ui.extras.ExtrasSection
import com.example.ui.extras.ExtrasViewModel
import com.example.ui.tenants.TenantFormDialog
import com.example.ui.tenants.TenantsSection
import com.example.ui.tenants.TenantsViewModel
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.BrandSecondary
import com.example.ui.theme.SemanticDanger
import com.example.utils.Formatters
import com.example.utils.ReportImageExporter
import com.example.utils.WordReportGenerator
import kotlinx.coroutines.launch

enum class WorkspaceSection(val title: String) {
  TENANTS("المستأجرين"),
  DISCOUNTS("الخصومات"),
  EXTRAS("إضافات"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainWorkspaceScreen(
  session: UserSession,
  isDarkTheme: Boolean,
  onToggleTheme: () -> Unit,
  onLogout: () -> Unit,
  dashboardViewModel: DashboardViewModel,
  tenantsViewModel: TenantsViewModel,
  discountsViewModel: DiscountsViewModel,
  extrasViewModel: ExtrasViewModel,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  val selectedMonth by dashboardViewModel.selectedMonth.collectAsStateWithLifecycle()
  val summary by dashboardViewModel.summaryFlow.collectAsStateWithLifecycle()
  val monthTenants by dashboardViewModel.tenantsFlow.collectAsStateWithLifecycle()
  val monthDiscounts by dashboardViewModel.discountsFlow.collectAsStateWithLifecycle()
  val syncStatus by dashboardViewModel.syncStatusFlow.collectAsStateWithLifecycle()

  val filteredTenants by tenantsViewModel.filteredTenantsFlow.collectAsStateWithLifecycle()
  val filterState by tenantsViewModel.filterState.collectAsStateWithLifecycle()
  val isSavingTenant by tenantsViewModel.isSaving.collectAsStateWithLifecycle()
  val isSavingDiscount by discountsViewModel.isSaving.collectAsStateWithLifecycle()
  val extrasUiState by extrasViewModel.uiState.collectAsStateWithLifecycle()

  var activeSection by rememberSaveable { mutableStateOf(WorkspaceSection.TENANTS) }
  var showReportDialog by remember { mutableStateOf(false) }
  var showWordOptionsDialog by remember { mutableStateOf(false) }
  var showLogoutDialog by remember { mutableStateOf(false) }

  var showTenantForm by remember { mutableStateOf(false) }
  var editingTenant by remember { mutableStateOf<Tenant?>(null) }
  var deletingTenant by remember { mutableStateOf<Tenant?>(null) }

  var showDiscountForm by remember { mutableStateOf(false) }
  var deletingDiscount by remember { mutableStateOf<Discount?>(null) }
  var revokingShareLink by remember { mutableStateOf<ShareLink?>(null) }

  val defaultMonthDate = remember(selectedMonth) { Formatters.defaultDateForMonth(selectedMonth) }
  val wordFileName = remember(selectedMonth) { WordReportGenerator.reportFileName(selectedMonth) }

  LaunchedEffect(selectedMonth) {
    tenantsViewModel.setSelectedMonth(selectedMonth)
    discountsViewModel.setSelectedMonth(selectedMonth)
  }

  LaunchedEffect(activeSection, session.hasServerToken, syncStatus.state) {
    if (
      activeSection == WorkspaceSection.EXTRAS &&
        session.hasServerToken &&
        syncStatus.state != ConnectionSyncState.OFFLINE &&
        !extrasUiState.hasLoadedOnce
    ) {
      extrasViewModel.loadShareLinks()
    }
  }

  fun copyShareUrl(url: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    if (clipboard != null) {
      clipboard.setPrimaryClip(ClipData.newPlainText("رابط المشاركة", url))
    }
  }

  // SAF launchers for older APIs or custom save location
  val createWordDocLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("application/msword")
    ) { uri ->
      if (uri != null) {
        val bytes =
          WordReportGenerator.buildWordDocumentBytes(
            summary = summary,
            tenants = monthTenants,
            discounts = monthDiscounts,
            userName = session.effectiveUserName,
            selectedMonth = selectedMonth,
          )
        val ok = WordReportGenerator.writeBytesToUri(context, uri, bytes)
        scope.launch {
          snackbarHostState.showSnackbar(
            if (ok) "تم حفظ ملف Word بنجاح" else "تعذر حفظ ملف Word"
          )
        }
      }
    }

  val createReportImageLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
      if (uri != null) {
        val bmp =
          ReportImageExporter.renderReportBitmap(
            context = context,
            summary = summary,
            userName = session.effectiveUserName,
            selectedMonth = selectedMonth,
          )
        val ok = ReportImageExporter.writeBitmapToUri(context, uri, bmp)
        scope.launch {
          snackbarHostState.showSnackbar(
            if (ok) "تم حفظ صورة التقرير بنجاح" else "تعذر حفظ صورة التقرير"
          )
        }
      }
    }

  LaunchedEffect(session.hasServerToken) {
    if (session.hasServerToken) {
      dashboardViewModel.triggerSync()
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 840.dp

    Scaffold(
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      topBar = {
        TopAppBar(
          title = {
            Column {
              Text(
                text = "إدارة الإيجارات",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "مرحباً، ${session.effectiveUserName}",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.9f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          },
          actions = {
            IconButton(
              onClick = onToggleTheme,
              modifier = Modifier.testTag("theme_toggle_button"),
            ) {
              Icon(
                imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                contentDescription = if (isDarkTheme) "الوضع الفاتح" else "الوضع الداكن",
                tint = Color.White,
              )
            }
            IconButton(
              onClick = { showLogoutDialog = true },
              modifier = Modifier.testTag("logout_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.Logout,
                contentDescription = "تسجيل الخروج",
                tint = Color.White,
              )
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
          modifier =
            Modifier.background(Brush.horizontalGradient(listOf(BrandPrimary, BrandSecondary))),
        )
      },
      bottomBar = {
        if (!useNavigationRail) {
          NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
            WorkspaceSection.entries.forEach { section ->
              val selected = activeSection == section
              NavigationBarItem(
                selected = selected,
                onClick = { activeSection = section },
                icon = {
                  Icon(
                    imageVector =
                      when (section) {
                        WorkspaceSection.TENANTS -> Icons.Filled.People
                        WorkspaceSection.DISCOUNTS -> Icons.Filled.Discount
                        WorkspaceSection.EXTRAS -> Icons.Filled.Extension
                      },
                    contentDescription = section.title,
                  )
                },
                label = {
                  Text(
                    text = section.title,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                  )
                },
                colors =
                  NavigationBarItemDefaults.colors(
                    selectedIconColor = BrandPrimary,
                    selectedTextColor = BrandPrimary,
                    indicatorColor = BrandPrimary.copy(alpha = 0.14f),
                  ),
                modifier = Modifier.testTag("nav_tab_${section.name.lowercase()}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useNavigationRail) {
          NavigationRail(
            modifier = Modifier.fillMaxHeight(),
            containerColor = MaterialTheme.colorScheme.surface,
          ) {
            Spacer(modifier = Modifier.size(16.dp))
            WorkspaceSection.entries.forEach { section ->
              val selected = activeSection == section
              NavigationRailItem(
                selected = selected,
                onClick = { activeSection = section },
                icon = {
                  Icon(
                    imageVector =
                      when (section) {
                        WorkspaceSection.TENANTS -> Icons.Filled.People
                        WorkspaceSection.DISCOUNTS -> Icons.Filled.Discount
                        WorkspaceSection.EXTRAS -> Icons.Filled.Extension
                      },
                    contentDescription = section.title,
                  )
                },
                label = { Text(section.title) },
                modifier = Modifier.testTag("nav_rail_${section.name.lowercase()}"),
              )
            }
          }
        }

        Box(
          modifier = Modifier.weight(1f).fillMaxHeight(),
          contentAlignment = Alignment.TopCenter,
        ) {
          Column(
            modifier =
              Modifier.fillMaxWidth()
                .widthIn(max = 1040.dp)
                .verticalScroll(rememberScrollState())
                .padding(PaddingValues(horizontal = 16.dp, vertical = 14.dp)),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            SyncStatusBanner(
              syncStatus = syncStatus,
              onSyncNow = {
                if (session.hasServerToken) {
                  dashboardViewModel.triggerSync()
                } else {
                  scope.launch {
                    snackbarHostState.showSnackbar("سجل الدخول للمزامنة مع الخادم")
                  }
                }
              },
            )

            DashboardSection(
              summary = summary,
              onOpenReportDialog = { showReportDialog = true },
              onDownloadWord = { showWordOptionsDialog = true },
            )

            MonthNavigationBar(
              selectedMonth = selectedMonth,
              onPreviousMonth = dashboardViewModel::previousMonth,
              onNextMonth = dashboardViewModel::nextMonth,
              onGoCurrentMonth = dashboardViewModel::goToCurrentMonth,
            )

            when (activeSection) {
              WorkspaceSection.TENANTS -> {
                TenantsSection(
                  tenants = filteredTenants,
                  filterState = filterState,
                  onSearchTypeChange = tenantsViewModel::setSearchType,
                  onQueryChange = tenantsViewModel::setQuery,
                  onStateFilterChange = tenantsViewModel::setStateFilter,
                  onClearFilters = tenantsViewModel::clearFilters,
                  onAddClick = {
                    editingTenant = null
                    showTenantForm = true
                  },
                  onEditClick = { tenant ->
                    editingTenant = tenant
                    showTenantForm = true
                  },
                  onDeleteClick = { tenant -> deletingTenant = tenant },
                )
              }

              WorkspaceSection.DISCOUNTS -> {
                DiscountsSection(
                  discounts = monthDiscounts,
                  onAddClick = { showDiscountForm = true },
                  onDeleteClick = { discount -> deletingDiscount = discount },
                )
              }

              WorkspaceSection.EXTRAS -> {
                ExtrasSection(
                  uiState = extrasUiState,
                  isOnline = syncStatus.state != ConnectionSyncState.OFFLINE,
                  hasServerToken = session.hasServerToken,
                  onCreateShareLink = {
                    extrasViewModel.createShareLink { url ->
                      copyShareUrl(url)
                      extrasViewModel.showStatus(
                        "تم إنشاء الرابط الدائم ونسخه. يمكنك فتحه من أي جهاز للعرض فقط."
                      )
                    }
                  },
                  onRefreshShareLinks = { extrasViewModel.loadShareLinks(clearStatusFirst = true) },
                  onCopyLink = { link ->
                    copyShareUrl(link.url)
                    extrasViewModel.showStatus("تم نسخ الرابط الدائم للعرض فقط.")
                  },
                  onPreviewLink = { link ->
                    runCatching {
                      context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link.url)))
                    }.onFailure {
                      scope.launch {
                        snackbarHostState.showSnackbar("تعذر فتح المتصفح لمعاينة الرابط")
                      }
                    }
                  },
                  onShareLink = { link ->
                    val intent =
                      Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, link.url)
                      }
                    context.startActivity(Intent.createChooser(intent, "مشاركة رابط العرض فقط"))
                  },
                  onRevokeLink = { link -> revokingShareLink = link },
                )
              }
            }
          }
        }
      }
    }
  }

  // Tenant Add / Edit Dialog
  if (showTenantForm) {
    TenantFormDialog(
      initialTenant = editingTenant,
      defaultDate = defaultMonthDate,
      isSaving = isSavingTenant,
      onSave = { name, price, state, createdAt ->
        val wasEdit = editingTenant != null
        tenantsViewModel.saveTenant(
          editingLocalId = editingTenant?.localId,
          name = name,
          price = price,
          state = state,
          createdAt = createdAt,
          onDone = {
            showTenantForm = false
            editingTenant = null
            scope.launch {
              val offlineMsg =
                when {
                  syncStatus.state == ConnectionSyncState.OFFLINE && wasEdit ->
                    "تم حفظ التعديل محليًا، وسيتم تطبيقه على الخادم عند عودة الاتصال."
                  syncStatus.state == ConnectionSyncState.OFFLINE ->
                    "تم حفظ المستأجر محليًا، وسيتم إرساله إلى الخادم عند عودة الاتصال."
                  wasEdit -> "تم تحديث بيانات المستأجر وجاري المزامنة."
                  else -> "تمت إضافة المستأجر وجاري المزامنة."
                }
              snackbarHostState.showSnackbar(offlineMsg)
            }
          },
        )
      },
      onDismiss = {
        showTenantForm = false
        editingTenant = null
      },
    )
  }

  // Tenant Delete Confirmation
  deletingTenant?.let { target ->
    ConfirmDeleteDialog(
      title = "تأكيد الحذف",
      message = "هل أنت متأكد من حذف المستأجر \"${target.name}\"؟",
      onConfirm = {
        tenantsViewModel.deleteTenant(target.localId)
        deletingTenant = null
        scope.launch {
          val msg =
            if (syncStatus.state == ConnectionSyncState.OFFLINE) {
              "تم حذف المستأجر محليًا، وسيتم تطبيقه على الخادم عند عودة الاتصال."
            } else {
              "تم حذف المستأجر وجاري المزامنة."
            }
          snackbarHostState.showSnackbar(msg)
        }
      },
      onDismiss = { deletingTenant = null },
    )
  }

  // Discount Add Dialog
  if (showDiscountForm) {
    DiscountFormDialog(
      defaultDate = defaultMonthDate,
      isSaving = isSavingDiscount,
      onSave = { name, price, createdAt ->
        discountsViewModel.createDiscount(
          name = name,
          price = price,
          createdAt = createdAt,
          onDone = {
            showDiscountForm = false
            scope.launch {
              val msg =
                if (syncStatus.state == ConnectionSyncState.OFFLINE) {
                  "تم حفظ الخصم محليًا، وسيتم إرساله إلى الخادم عند عودة الاتصال."
                } else {
                  "تمت إضافة الخصم وجاري المزامنة."
                }
              snackbarHostState.showSnackbar(msg)
            }
          },
        )
      },
      onDismiss = { showDiscountForm = false },
    )
  }

  // Discount Delete Confirmation
  deletingDiscount?.let { target ->
    ConfirmDeleteDialog(
      title = "تأكيد الحذف",
      message = "هل أنت متأكد من حذف الخصم \"${target.name}\"؟",
      onConfirm = {
        discountsViewModel.deleteDiscount(target.localId)
        deletingDiscount = null
        scope.launch {
          val msg =
            if (syncStatus.state == ConnectionSyncState.OFFLINE) {
              "تم حذف الخصم محليًا، وسيتم تطبيقه على الخادم عند عودة الاتصال."
            } else {
              "تم حذف الخصم وجاري المزامنة."
            }
          snackbarHostState.showSnackbar(msg)
        }
      },
      onDismiss = { deletingDiscount = null },
    )
  }

  // Share Link Revoke Confirmation
  revokingShareLink?.let { target ->
    ConfirmDeleteDialog(
      title = "إلغاء رابط المشاركة",
      message = "هل تريد إلغاء رابط المشاركة؟ لن يتمكن أي شخص من فتحه بعد الإلغاء.",
      onConfirm = {
        extrasViewModel.revokeShareLink(target)
        revokingShareLink = null
      },
      onDismiss = { revokingShareLink = null },
    )
  }

  // Revenue Report Image Dialog
  if (showReportDialog) {
    RevenueReportDialog(
      summary = summary,
      selectedMonth = selectedMonth,
      onSaveImage = {
        val bitmap =
          ReportImageExporter.renderReportBitmap(
            context = context,
            summary = summary,
            userName = session.effectiveUserName,
            selectedMonth = selectedMonth,
          )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          val savedUri = ReportImageExporter.saveToMediaStoreOrNull(context, bitmap, selectedMonth)
          showReportDialog = false
          scope.launch {
            snackbarHostState.showSnackbar(
              if (savedUri != null) "تم حفظ صورة التقرير في معرض الصور"
              else "تعذر حفظ صورة التقرير"
            )
          }
        } else {
          showReportDialog = false
          createReportImageLauncher.launch("تقرير_الإيرادات_${selectedMonth}.png")
        }
      },
      onShareImage = {
        val bitmap =
          ReportImageExporter.renderReportBitmap(
            context = context,
            summary = summary,
            userName = session.effectiveUserName,
            selectedMonth = selectedMonth,
          )
        val uri = ReportImageExporter.createShareUri(context, bitmap)
        showReportDialog = false
        if (uri != null) {
          val intent =
            Intent(Intent.ACTION_SEND).apply {
              type = "image/png"
              putExtra(Intent.EXTRA_STREAM, uri)
              addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
          context.startActivity(Intent.createChooser(intent, "مشاركة تقرير الإيرادات"))
        } else {
          scope.launch { snackbarHostState.showSnackbar("تعذر تجهيز الصورة للمشاركة") }
        }
      },
      onDismiss = { showReportDialog = false },
    )
  }

  // Word Report Save / Share Dialog
  if (showWordOptionsDialog) {
    AlertDialog(
      onDismissRequest = { showWordOptionsDialog = false },
      shape = RoundedCornerShape(15.dp),
      title = { Text("تصدير تقرير Word", style = MaterialTheme.typography.titleLarge) },
      text = {
        Text(
          text = "سيتم إنشاء ملف $wordFileName متضمناً الإجماليات المالية وجدولي المستأجرين والخصومات لشهر ${Formatters.formatMonthArabic(selectedMonth)}.",
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            val bytes =
              WordReportGenerator.buildWordDocumentBytes(
                summary = summary,
                tenants = monthTenants,
                discounts = monthDiscounts,
                userName = session.effectiveUserName,
                selectedMonth = selectedMonth,
              )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
              val uri = WordReportGenerator.saveToDownloadsOrNull(context, bytes, wordFileName)
              showWordOptionsDialog = false
              scope.launch {
                snackbarHostState.showSnackbar(
                  if (uri != null) "تم حفظ $wordFileName في التنزيلات"
                  else "تعذر حفظ الملف"
                )
              }
            } else {
              showWordOptionsDialog = false
              createWordDocLauncher.launch(wordFileName)
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary, contentColor = Color.White),
          modifier = Modifier.testTag("save_word_file_button"),
        ) {
          Text("حفظ في التنزيلات")
        }
      },
      dismissButton = {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = {
              val bytes =
                WordReportGenerator.buildWordDocumentBytes(
                  summary = summary,
                  tenants = monthTenants,
                  discounts = monthDiscounts,
                  userName = session.effectiveUserName,
                  selectedMonth = selectedMonth,
                )
              val uri = WordReportGenerator.createShareUri(context, bytes, wordFileName)
              showWordOptionsDialog = false
              if (uri != null) {
                val intent =
                  Intent(Intent.ACTION_SEND).apply {
                    type = "application/msword"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                  }
                context.startActivity(Intent.createChooser(intent, "مشاركة ملف Word"))
              } else {
                scope.launch { snackbarHostState.showSnackbar("تعذر تجهيز ملف Word للمشاركة") }
              }
            },
            modifier = Modifier.testTag("share_word_file_button"),
          ) {
            Text("مشاركة")
          }
          OutlinedButton(onClick = { showWordOptionsDialog = false }) { Text("إلغاء") }
        }
      },
    )
  }

  // Logout Confirmation Dialog
  if (showLogoutDialog) {
    AlertDialog(
      onDismissRequest = { showLogoutDialog = false },
      shape = RoundedCornerShape(15.dp),
      title = { Text("تأكيد تسجيل الخروج", style = MaterialTheme.typography.titleLarge) },
      text = {
        Text(
          text = "سيتم تسجيل الخروج والعودة إلى شاشة الدخول مع الاحتفاظ بالبيانات المحلية والعمليات المعلقة بأمان.",
          style = MaterialTheme.typography.bodyLarge,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showLogoutDialog = false
            onLogout()
          },
          colors = ButtonDefaults.buttonColors(containerColor = SemanticDanger, contentColor = Color.White),
          modifier = Modifier.testTag("confirm_logout_button"),
        ) {
          Text("تسجيل الخروج")
        }
      },
      dismissButton = {
        OutlinedButton(onClick = { showLogoutDialog = false }) { Text("إلغاء") }
      },
    )
  }
}
