package com.example.ui.components

import android.app.Activity
import android.content.ClipData
import android.net.Uri
import android.view.DragEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.activity.compose.BackHandler
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.crypto.Sha256Engine
import com.example.ui.FileSlotState
import com.example.ui.PendingReport
import com.example.ui.theme.AmberTint
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BorderActive
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonTint
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldTint
import com.example.ui.theme.HashMonoTextStyle
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianInput
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Interactive file dropzone & document picker card supporting tap-to-browse
 * and Android Drag & Drop URI payloads with 100 MB limit communication.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FileDropUploadCard(
  title: String,
  subtitle: String,
  slotState: FileSlotState,
  onSelectFileClick: () -> Unit,
  onFileDropped: (Uri) -> Unit,
  onClearClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var isDragHovering by remember { mutableStateOf(false) }

  val dropCallback =
    remember(context, onFileDropped) {
      object : DragAndDropTarget {
        override fun onEntered(event: DragAndDropEvent) {
          isDragHovering = true
        }

        override fun onExited(event: DragAndDropEvent) {
          isDragHovering = false
        }

        override fun onEnded(event: DragAndDropEvent) {
          isDragHovering = false
        }

        override fun onDrop(event: DragAndDropEvent): Boolean {
          isDragHovering = false
          val androidEvent: DragEvent = event.toAndroidDragEvent()
          val clip: ClipData = androidEvent.clipData ?: return false
          if (clip.itemCount == 0) return false
          val droppedUri = clip.getItemAt(0)?.uri ?: return false
          try {
            (context as? Activity)?.requestDragAndDropPermissions(androidEvent)
          } catch (_: Exception) {
            // Best-effort permission request for cross-app drag URIs
          }
          onFileDropped(droppedUri)
          return true
        }
      }
    }

  val borderColor =
    when {
      isDragHovering -> EmeraldBright
      slotState.errorMessage != null -> CrimsonError
      slotState.result != null -> BorderActive.copy(alpha = 0.65f)
      else -> BorderSubtle
    }

  Card(
    modifier =
      modifier
        .fillMaxWidth()
        .dragAndDropTarget(
          shouldStartDragAndDrop = { startEvent ->
            startEvent.toAndroidDragEvent().clipDescription != null
          },
          target = dropCallback,
        ),
    shape = RoundedCornerShape(16.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = if (isDragHovering) ObsidianElevated else ObsidianCard
      ),
    border = BorderStroke(1.dp, borderColor),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianInput)
            .border(
              width = 1.dp,
              color = if (isDragHovering) EmeraldPrimary else BorderSubtle.copy(alpha = 0.7f),
              shape = RoundedCornerShape(12.dp),
            )
            .clickable(enabled = !slotState.isLoading, onClick = onSelectFileClick)
            .minimumInteractiveComponentSize()
            .padding(16.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.size(48.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(if (slotState.result != null) EmeraldTint else ObsidianElevated),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector =
              if (slotState.result != null) Icons.Filled.Description else Icons.Filled.UploadFile,
            contentDescription = title,
            tint = if (slotState.result != null) EmeraldBright else EmeraldPrimary,
            modifier = Modifier.size(26.dp),
          )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = slotState.result?.metadata?.name ?: title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(3.dp))
          Text(
            text =
              if (slotState.result != null) {
                "${Sha256Engine.formatBytes(slotState.result.metadata.sizeBytes)} • Tap to replace"
              } else {
                subtitle
              },
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
          )
        }

        if (slotState.hasContent && !slotState.isLoading) {
          IconButton(
            onClick = onClearClick,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("${testTag}_clear"),
          ) {
            Icon(
              imageVector = Icons.Filled.Clear,
              contentDescription = "Clear selected file",
              tint = TextSecondary,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = null,
            tint = EmeraldPrimary,
            modifier = Modifier.size(14.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Max 100 MB • 100% local hashing",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
          )
        }

        TextButton(
          onClick = onSelectFileClick,
          enabled = !slotState.isLoading,
          modifier = Modifier.testTag("${testTag}_browse_btn"),
        ) {
          Text(
            text = if (slotState.result != null) "Replace" else "Browse File",
            color = EmeraldBright,
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }

      AnimatedVisibility(
        visible = slotState.isLoading,
        enter = fadeIn(),
        exit = fadeOut(),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Computing SHA-256 digest locally...",
              style = MaterialTheme.typography.bodySmall,
              color = EmeraldBright,
            )
            Text(
              text = "${(slotState.progress * 100).toInt()}%",
              style = MaterialTheme.typography.labelMedium,
              color = EmeraldBright,
            )
          }
          Spacer(modifier = Modifier.height(6.dp))
          LinearProgressIndicator(
            progress = { slotState.progress.coerceIn(0.05f, 1f) },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
            color = EmeraldPrimary,
            trackColor = ObsidianInput,
            strokeCap = StrokeCap.Round,
          )
        }
      }

      AnimatedVisibility(
        visible = slotState.errorMessage != null,
        enter = fadeIn(),
        exit = fadeOut(),
      ) {
        slotState.errorMessage?.let { error ->
          Surface(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            shape = RoundedCornerShape(10.dp),
            color = CrimsonTint,
            border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.5f)),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = "File error",
                tint = CrimsonBright,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = CrimsonBright,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun FileMetadataCard(
  result: Sha256Engine.HashResult,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = ObsidianCard),
    border = BorderStroke(1.dp, BorderSubtle),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = "FILE METADATA",
        style = MaterialTheme.typography.labelMedium,
        color = EmeraldBright,
      )
      MetadataRow(label = "File Name", value = result.metadata.name)
      HorizontalDivider(color = BorderSubtle.copy(alpha = 0.5f))
      MetadataRow(
        label = "File Size",
        value = Sha256Engine.formatBytes(result.metadata.sizeBytes),
      )
      HorizontalDivider(color = BorderSubtle.copy(alpha = 0.5f))
      MetadataRow(label = "File Type", value = result.metadata.mimeType)
      HorizontalDivider(color = BorderSubtle.copy(alpha = 0.5f))
      MetadataRow(
        label = "Last Modified",
        value = Sha256Engine.formatTimestamp(result.metadata.lastModifiedMillis),
      )
      HorizontalDivider(color = BorderSubtle.copy(alpha = 0.5f))
      MetadataRow(label = "Hash Time", value = "${result.elapsedMillis} ms (on-device)")
    }
  }
}

@Composable
private fun MetadataRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.Top,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = TextSecondary,
      modifier = Modifier.width(108.dp),
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
      color = TextPrimary,
      modifier = Modifier.weight(1f),
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Sha256OutputCard(
  sha256Hex: String,
  onCopyClick: () -> Unit,
  onDownloadReportClick: (() -> Unit)? = null,
  onPreviewReportClick: (() -> Unit)? = null,
  copyTestTag: String = "copy_hash_button",
  downloadTestTag: String = "download_report_button",
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = ObsidianCard),
    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.5f)),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "SHA-256 CRYPTOGRAPHIC DIGEST",
          style = MaterialTheme.typography.labelMedium,
          color = EmeraldBright,
        )
        Surface(
          shape = RoundedCornerShape(6.dp),
          color = EmeraldTint,
        ) {
          Text(
            text = "64 HEX",
            style = MaterialTheme.typography.labelSmall,
            color = EmeraldBright,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = ObsidianInput,
        border = BorderStroke(1.dp, BorderSubtle),
      ) {
        SelectionContainer {
          Text(
            text = sha256Hex,
            style = HashMonoTextStyle,
            color = EmeraldBright,
            modifier = Modifier.padding(14.dp).testTag("generated_sha256_text"),
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Button(
          onClick = onCopyClick,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = EmeraldPrimary,
              contentColor = Color(0xFF021A10),
            ),
          modifier = Modifier.minimumInteractiveComponentSize().testTag(copyTestTag),
        ) {
          Icon(
            imageVector = Icons.Filled.ContentCopy,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Copy Hash")
        }

        if (onDownloadReportClick != null) {
          OutlinedButton(
            onClick = onDownloadReportClick,
            border = BorderStroke(1.dp, BorderActive.copy(alpha = 0.6f)),
            modifier = Modifier.minimumInteractiveComponentSize().testTag(downloadTestTag),
          ) {
            Icon(
              imageVector = Icons.Filled.Download,
              contentDescription = null,
              tint = EmeraldBright,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Download Report", color = TextPrimary)
          }
        }

        if (onPreviewReportClick != null) {
          OutlinedButton(
            onClick = onPreviewReportClick,
            border = BorderStroke(1.dp, BorderSubtle),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("preview_report_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Visibility,
              contentDescription = null,
              tint = TextSecondary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Preview", color = TextSecondary)
          }
        }
      }
    }
  }
}

@Composable
fun VerdictBannerCard(
  isSuccess: Boolean,
  headline: String,
  explanation: String,
  badgeLabel: String,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  val accentColor = if (isSuccess) EmeraldBright else CrimsonBright
  val containerColor = if (isSuccess) EmeraldTint else CrimsonTint
  val borderColor = if (isSuccess) EmeraldPrimary else CrimsonError
  val icon: ImageVector =
    if (isSuccess) Icons.Filled.VerifiedUser else Icons.Filled.GppBad

  Card(
    modifier = modifier.fillMaxWidth().testTag(testTag),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = containerColor),
    border = BorderStroke(1.5.dp, borderColor),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier =
            Modifier.size(40.dp)
              .clip(CircleShape)
              .background(borderColor.copy(alpha = 0.2f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = headline,
            tint = accentColor,
            modifier = Modifier.size(24.dp),
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = badgeLabel,
            style = MaterialTheme.typography.labelSmall,
            color = accentColor,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = headline,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary,
          )
        }
      }
      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = explanation,
        style = MaterialTheme.typography.bodyMedium,
        color = TextPrimary.copy(alpha = 0.9f),
      )
    }
  }
}

@Composable
fun PrivacyBoundaryCard(modifier: Modifier = Modifier) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = ObsidianCard),
    border = BorderStroke(1.dp, BorderSubtle),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(verticalAlignment = Alignment.Top) {
        Icon(
          imageVector = Icons.Filled.Shield,
          contentDescription = null,
          tint = EmeraldPrimary,
          modifier = Modifier.size(18.dp).padding(top = 2.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column {
          Text(
            text = "On-Device Privacy Guarantee",
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text =
              "All hashing happens locally on your device. FileShield never uploads files, stores contents, or transmits data to external servers or AI services.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
          )
        }
      }

      HorizontalDivider(color = BorderSubtle.copy(alpha = 0.6f))

      Row(verticalAlignment = Alignment.Top) {
        Icon(
          imageVector = Icons.Filled.Info,
          contentDescription = null,
          tint = AmberWarning,
          modifier = Modifier.size(18.dp).padding(top = 2.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column {
          Text(
            text = "Content Integrity vs. Malware Safety",
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text =
              "Matching SHA-256 hashes prove identical file contents, not that a file is safe or free of malware. Always verify the trustworthiness of the source.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportPreviewDialog(
  report: PendingReport,
  onDismiss: () -> Unit,
  onCopyReport: (String) -> Unit,
  onSaveReport: () -> Unit,
) {
  BackHandler(onBack = onDismiss)

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(Color.Black.copy(alpha = 0.74f))
        .clickable(onClick = onDismiss)
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = 20.dp, vertical = 24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      modifier =
        Modifier.fillMaxWidth()
          .heightIn(max = 460.dp)
          .pointerInput(Unit) {},
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = ObsidianCard),
      border = BorderStroke(1.dp, BorderSubtle),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = EmeraldBright,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = report.title,
            style = MaterialTheme.typography.headlineSmall,
            color = TextPrimary,
          )
        }

        Surface(
          modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp),
          shape = RoundedCornerShape(10.dp),
          color = ObsidianInput,
          border = BorderStroke(1.dp, BorderSubtle),
        ) {
          Box(
            modifier =
              Modifier.verticalScroll(rememberScrollState())
                .horizontalScroll(rememberScrollState())
                .padding(12.dp)
          ) {
            SelectionContainer {
              Text(
                text = report.content,
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldBright.copy(alpha = 0.95f),
              )
            }
          }
        }

        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          TextButton(onClick = onDismiss) {
            Text("Close", color = TextSecondary)
          }
          TextButton(
            onClick = { onCopyReport(report.content) },
            modifier = Modifier.testTag("dialog_copy_report_button"),
          ) {
            Text("Copy", color = TextPrimary)
          }
          Button(
            onClick = onSaveReport,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = EmeraldPrimary,
                contentColor = Color(0xFF021A10),
              ),
            modifier = Modifier.testTag("dialog_save_report_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Download,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Save .txt")
          }
        }
      }
    }
  }
}
