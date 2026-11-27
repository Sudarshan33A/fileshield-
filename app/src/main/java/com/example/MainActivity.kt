package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.FileShieldViewModel
import com.example.ui.components.ReportPreviewDialog
import com.example.ui.screens.CompareFilesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GenerateHashScreen
import com.example.ui.screens.VerifyHashScreen
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonTint
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldTint
import com.example.ui.theme.FileShieldTheme
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavySurface
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_GENERATE = "generate"
const val ROUTE_COMPARE = "compare"
const val ROUTE_VERIFY = "verify"

private enum class FileShieldNavItem(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
) {
  DASHBOARD(
    route = ROUTE_DASHBOARD,
    label = "Dashboard",
    selectedIcon = Icons.Filled.Dashboard,
    unselectedIcon = Icons.Outlined.Dashboard,
    testTag = "nav_dashboard",
  ),
  GENERATE(
    route = ROUTE_GENERATE,
    label = "Generate",
    selectedIcon = Icons.Filled.Fingerprint,
    unselectedIcon = Icons.Outlined.Fingerprint,
    testTag = "nav_generate",
  ),
  COMPARE(
    route = ROUTE_COMPARE,
    label = "Compare",
    selectedIcon = Icons.Filled.CompareArrows,
    unselectedIcon = Icons.Outlined.CompareArrows,
    testTag = "nav_compare",
  ),
  VERIFY(
    route = ROUTE_VERIFY,
    label = "Verify",
    selectedIcon = Icons.Filled.VerifiedUser,
    unselectedIcon = Icons.Outlined.VerifiedUser,
    testTag = "nav_verify",
  ),
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      FileShieldTheme {
        val context = LocalContext.current
        val viewModel: FileShieldViewModel =
          viewModel(factory = remember(context) { FileShieldViewModel.Factory(context) })
        FileShieldApp(viewModel = viewModel)
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileShieldApp(
  viewModel: FileShieldViewModel,
  navController: NavHostController = rememberNavController(),
) {
  val context = LocalContext.current
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_DASHBOARD

  // Document pickers (Zero-permission Storage Access Framework)
  val generatorFilePicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
      uri?.let { viewModel.processGeneratorFile(it) }
    }
  val compareFileAPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
      uri?.let { viewModel.processCompareFile(isFileA = true, uri = it) }
    }
  val compareFileBPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
      uri?.let { viewModel.processCompareFile(isFileA = false, uri = it) }
    }
  val verifyFilePicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
      uri?.let { viewModel.processVerifyFile(it) }
    }

  // Report .txt saver
  var reportTextToSave by remember { mutableStateOf<String?>(null) }
  val createReportLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) {
      uri: Uri? ->
      val content = reportTextToSave
      reportTextToSave = null
      if (uri != null && content != null) {
        try {
          context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(content.toByteArray(Charsets.UTF_8))
          }
            ?: error("Unable to open output destination.")
          scope.launch { snackbarHostState.showSnackbar("Integrity report saved successfully.") }
        } catch (e: Exception) {
          scope.launch {
            snackbarHostState.showSnackbar(
              "Could not save report: ${e.message ?: "unknown error"}"
            )
          }
        }
      }
    }

  LaunchedEffect(uiState.pendingReportSave) {
    val pending = uiState.pendingReportSave ?: return@LaunchedEffect
    reportTextToSave = pending.content
    viewModel.consumePendingReportSave()
    createReportLauncher.launch(pending.suggestedFileName)
  }

  val copyToClipboard: (String, String) -> Unit = { text, message ->
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    if (clipboard != null) {
      clipboard.setPrimaryClip(ClipData.newPlainText("FileShield SHA-256", text))
      scope.launch { snackbarHostState.showSnackbar(message) }
    } else {
      scope.launch { snackbarHostState.showSnackbar("Clipboard unavailable on this device.") }
    }
  }

  val pasteFromClipboard: () -> Unit = {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    val clipText = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
    if (!clipText.isNullOrBlank()) {
      viewModel.updateExpectedHashInput(clipText.trim())
    } else {
      scope.launch { snackbarHostState.showSnackbar("Clipboard is empty.") }
    }
  }

  val navigateToRoute: (String) -> Unit = { targetRoute ->
    navController.navigate(targetRoute) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(
    modifier = Modifier.fillMaxSize().background(NavyDeep),
  ) {
    val useNavRail = maxWidth >= 600.dp

    Row(modifier = Modifier.fillMaxSize()) {
      if (useNavRail) {
        NavigationRail(
          containerColor = NavySurface,
          contentColor = TextPrimary,
          modifier =
            Modifier.fillMaxHeight()
              .windowInsetsPadding(WindowInsets.safeDrawing),
          header = {
            Box(
              modifier =
                Modifier.padding(top = 8.dp, bottom = 12.dp)
                  .size(44.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(EmeraldTint),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = "FileShield",
                tint = EmeraldBright,
                modifier = Modifier.size(24.dp),
              )
            }
          },
        ) {
          FileShieldNavItem.entries.forEach { item ->
            val selected = currentRoute == item.route
            NavigationRailItem(
              selected = selected,
              onClick = { navigateToRoute(item.route) },
              icon = {
                Icon(
                  imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                  contentDescription = item.label,
                )
              },
              label = { Text(item.label) },
              colors =
                NavigationRailItemDefaults.colors(
                  selectedIconColor = EmeraldBright,
                  selectedTextColor = EmeraldBright,
                  indicatorColor = EmeraldTint,
                  unselectedIconColor = TextSecondary,
                  unselectedTextColor = TextSecondary,
                ),
              modifier = Modifier.testTag(item.testTag),
            )
          }
        }
        VerticalDivider(color = BorderSubtle)
      }

      Scaffold(
        modifier = Modifier.weight(1f).fillMaxSize(),
        containerColor = NavyDeep,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
          Column {
            CenterAlignedTopAppBar(
              colors =
                TopAppBarDefaults.centerAlignedTopAppBarColors(
                  containerColor = NavySurface,
                  titleContentColor = TextPrimary,
                ),
              navigationIcon = {
                Row(
                  modifier = Modifier.padding(start = 12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box(
                    modifier =
                      Modifier.size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(EmeraldTint),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Shield,
                      contentDescription = "FileShield logo",
                      tint = EmeraldBright,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
              },
              title = {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = "FileShield",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                  )
                  Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = ObsidianCard,
                    border = BorderStroke(1.dp, BorderSubtle),
                  ) {
                    Text(
                      text = "SHA-256",
                      style = MaterialTheme.typography.labelSmall,
                      color = EmeraldBright,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                  }
                }
              },
              actions = {
                TextButton(
                  onClick = {
                    viewModel.clearAll()
                    scope.launch { snackbarHostState.showSnackbar("All workspaces cleared.") }
                  },
                  enabled = uiState.hasAnyWorkspaceData,
                  modifier =
                    Modifier.minimumInteractiveComponentSize().testTag("clear_all_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.DeleteSweep,
                    contentDescription = "Clear all workspaces",
                    tint = if (uiState.hasAnyWorkspaceData) EmeraldBright else TextMuted,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = "Clear All",
                    color = if (uiState.hasAnyWorkspaceData) EmeraldBright else TextMuted,
                    style = MaterialTheme.typography.labelLarge,
                  )
                }
              },
            )
            HorizontalDivider(color = BorderSubtle)
          }
        },
        bottomBar = {
          if (!useNavRail) {
            Column {
              HorizontalDivider(color = BorderSubtle)
              NavigationBar(
                containerColor = NavySurface,
                windowInsets = WindowInsets.navigationBars,
              ) {
                FileShieldNavItem.entries.forEach { item ->
                  val selected = currentRoute == item.route
                  NavigationBarItem(
                    selected = selected,
                    onClick = { navigateToRoute(item.route) },
                    icon = {
                      Icon(
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label,
                      )
                    },
                    label = { Text(item.label) },
                    colors =
                      NavigationBarItemDefaults.colors(
                        selectedIconColor = EmeraldBright,
                        selectedTextColor = EmeraldBright,
                        indicatorColor = EmeraldTint,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary,
                      ),
                    modifier = Modifier.testTag(item.testTag),
                  )
                }
              }
            }
          }
        },
      ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          if (!uiState.isCryptoSupported) {
            Surface(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              shape = RoundedCornerShape(12.dp),
              color = CrimsonTint,
              border = BorderStroke(1.dp, CrimsonError),
            ) {
              Text(
                text =
                  "SHA-256 cryptographic hashing is unavailable in this device's security provider.",
                style = MaterialTheme.typography.bodyMedium,
                color = CrimsonBright,
                modifier = Modifier.padding(14.dp),
              )
            }
          }

          NavHost(
            navController = navController,
            startDestination = ROUTE_DASHBOARD,
            modifier = Modifier.fillMaxSize(),
          ) {
            composable(ROUTE_DASHBOARD) {
              DashboardScreen(
                onNavigateToGenerate = { navigateToRoute(ROUTE_GENERATE) },
                onNavigateToCompare = { navigateToRoute(ROUTE_COMPARE) },
                onNavigateToVerify = { navigateToRoute(ROUTE_VERIFY) },
              )
            }

            composable(ROUTE_GENERATE) {
              GenerateHashScreen(
                slotState = uiState.generatorSlot,
                onSelectFileClick = { generatorFilePicker.launch(arrayOf("*/*")) },
                onFileDropped = { uri -> viewModel.processGeneratorFile(uri) },
                onCopyHash = { hash ->
                  copyToClipboard(hash, "SHA-256 hash copied to clipboard.")
                },
                onDownloadReport = { viewModel.requestGeneratorReport(saveImmediately = true) },
                onPreviewReport = { viewModel.requestGeneratorReport(saveImmediately = false) },
                onClear = { viewModel.clearGenerator() },
              )
            }

            composable(ROUTE_COMPARE) {
              CompareFilesScreen(
                slotA = uiState.compareSlotA,
                slotB = uiState.compareSlotB,
                outcome = uiState.comparisonOutcome,
                onSelectFileA = { compareFileAPicker.launch(arrayOf("*/*")) },
                onSelectFileB = { compareFileBPicker.launch(arrayOf("*/*")) },
                onDropFileA = { uri -> viewModel.processCompareFile(isFileA = true, uri = uri) },
                onDropFileB = { uri -> viewModel.processCompareFile(isFileA = false, uri = uri) },
                onClearFileA = { viewModel.clearCompareSlot(isFileA = true) },
                onClearFileB = { viewModel.clearCompareSlot(isFileA = false) },
                onClearAllComparison = { viewModel.clearComparison() },
                onCopyHash = { hash ->
                  copyToClipboard(hash, "SHA-256 hash copied to clipboard.")
                },
                onDownloadReport = { viewModel.requestComparisonReport(saveImmediately = true) },
                onPreviewReport = { viewModel.requestComparisonReport(saveImmediately = false) },
              )
            }

            composable(ROUTE_VERIFY) {
              VerifyHashScreen(
                fileSlot = uiState.verifyFileSlot,
                expectedHashInput = uiState.expectedHashInput,
                validationError = uiState.expectedHashValidationError,
                outcome = uiState.verificationOutcome,
                onSelectFileClick = { verifyFilePicker.launch(arrayOf("*/*")) },
                onFileDropped = { uri -> viewModel.processVerifyFile(uri) },
                onExpectedHashChange = { viewModel.updateExpectedHashInput(it) },
                onPasteHashClick = pasteFromClipboard,
                onVerifyClick = { viewModel.verifyNow() },
                onClear = { viewModel.clearVerify() },
                onCopyHash = { hash ->
                  copyToClipboard(hash, "SHA-256 hash copied to clipboard.")
                },
                onDownloadReport = {
                  viewModel.requestVerificationReport(saveImmediately = true)
                },
                onPreviewReport = {
                  viewModel.requestVerificationReport(saveImmediately = false)
                },
              )
            }
          }
        }
      }
    }

    uiState.pendingReportPreview?.let { previewReport ->
      ReportPreviewDialog(
        report = previewReport,
        onDismiss = { viewModel.dismissReportPreview() },
        onCopyReport = { reportText ->
          copyToClipboard(reportText, "Full integrity report copied to clipboard.")
        },
        onSaveReport = { viewModel.triggerSaveFromPreview() },
      )
    }
  }
}
