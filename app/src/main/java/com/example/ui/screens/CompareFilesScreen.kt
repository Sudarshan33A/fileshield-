package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.crypto.Sha256Engine
import com.example.ui.ComparisonOutcome
import com.example.ui.ComparisonVerdict
import com.example.ui.FileSlotState
import com.example.ui.components.FileDropUploadCard
import com.example.ui.components.PrivacyBoundaryCard
import com.example.ui.components.VerdictBannerCard
import com.example.ui.theme.BorderActive
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.HashMonoTextStyle
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianInput
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompareFilesScreen(
  slotA: FileSlotState,
  slotB: FileSlotState,
  outcome: ComparisonOutcome?,
  onSelectFileA: () -> Unit,
  onSelectFileB: () -> Unit,
  onDropFileA: (Uri) -> Unit,
  onDropFileB: (Uri) -> Unit,
  onClearFileA: () -> Unit,
  onClearFileB: () -> Unit,
  onClearAllComparison: () -> Unit,
  onCopyHash: (String) -> Unit,
  onDownloadReport: () -> Unit,
  onPreviewReport: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BoxWithConstraints(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    val isWide = maxWidth >= 680.dp
    Column(
      modifier =
        Modifier.widthIn(max = 960.dp)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = "Compare Two Files",
          style = MaterialTheme.typography.headlineMedium,
          color = TextPrimary,
        )
        Text(
          text =
            "Upload two files to compare their byte-level SHA-256 digests. File names do not affect the comparison.",
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
      }

      if (isWide) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          FileDropUploadCard(
            title = "Select File A",
            subtitle = "Primary or original file",
            slotState = slotA,
            onSelectFileClick = onSelectFileA,
            onFileDropped = onDropFileA,
            onClearClick = onClearFileA,
            testTag = "compare_file_a_dropzone",
            modifier = Modifier.weight(1f),
          )
          FileDropUploadCard(
            title = "Select File B",
            subtitle = "Second file to compare against A",
            slotState = slotB,
            onSelectFileClick = onSelectFileB,
            onFileDropped = onDropFileB,
            onClearClick = onClearFileB,
            testTag = "compare_file_b_dropzone",
            modifier = Modifier.weight(1f),
          )
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          FileDropUploadCard(
            title = "Select File A",
            subtitle = "Primary or original file",
            slotState = slotA,
            onSelectFileClick = onSelectFileA,
            onFileDropped = onDropFileA,
            onClearClick = onClearFileA,
            testTag = "compare_file_a_dropzone",
          )
          FileDropUploadCard(
            title = "Select File B",
            subtitle = "Second file to compare against A",
            slotState = slotB,
            onSelectFileClick = onSelectFileB,
            onFileDropped = onDropFileB,
            onClearClick = onClearFileB,
            testTag = "compare_file_b_dropzone",
          )
        }
      }

      if (outcome != null) {
        val isMatch = outcome.verdict == ComparisonVerdict.MATCH
        val headline =
          if (isMatch) {
            stringResource(id = R.string.match_banner)
          } else {
            stringResource(id = R.string.mismatch_banner)
          }
        val explanation =
          if (isMatch) {
            val sameNameNote =
              if (outcome.fileA.metadata.name != outcome.fileB.metadata.name) {
                " Even though the file names differ, their underlying byte contents are 100% identical."
              } else {
                ""
              }
            "Both files produced the exact same 64-character SHA-256 digest.$sameNameNote Note: Identical contents do not guarantee that either file is safe or free of malware."
          } else {
            "File A and File B produced different SHA-256 digests, confirming their byte contents are not identical."
          }

        VerdictBannerCard(
          isSuccess = isMatch,
          badgeLabel = if (isMatch) "CRYPTOGRAPHIC EQUALITY" else "CONTENT DIFFERENCE DETECTED",
          headline = headline,
          explanation = explanation,
          testTag = "comparison_verdict_banner",
        )

        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = ObsidianCard),
          border = BorderStroke(1.dp, BorderSubtle),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Text(
              text = "COMPARED DIGESTS",
              style = MaterialTheme.typography.labelMedium,
              color = EmeraldBright,
            )

            ComparedFileDigestBlock(
              label = "FILE A",
              result = outcome.fileA,
              onCopy = { onCopyHash(outcome.fileA.sha256Hex) },
              copyTestTag = "compare_copy_a",
            )

            HorizontalDivider(color = BorderSubtle.copy(alpha = 0.6f))

            ComparedFileDigestBlock(
              label = "FILE B",
              result = outcome.fileB,
              onCopy = { onCopyHash(outcome.fileB.sha256Hex) },
              copyTestTag = "compare_copy_b",
            )

            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = onDownloadReport,
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = Color(0xFF021A10),
                  ),
                modifier =
                  Modifier.minimumInteractiveComponentSize().testTag("compare_download_report_btn"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Download,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Download Report")
              }

              OutlinedButton(
                onClick = onPreviewReport,
                border = BorderStroke(1.dp, BorderActive.copy(alpha = 0.5f)),
                modifier =
                  Modifier.minimumInteractiveComponentSize().testTag("compare_preview_report_btn"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Visibility,
                  contentDescription = null,
                  tint = TextPrimary,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Preview", color = TextPrimary)
              }

              OutlinedButton(
                onClick = onClearAllComparison,
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.minimumInteractiveComponentSize().testTag("compare_clear_btn"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Clear,
                  contentDescription = null,
                  tint = TextSecondary,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Clear", color = TextSecondary)
              }
            }
          }
        }
      }

      PrivacyBoundaryCard()
      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}

@Composable
private fun ComparedFileDigestBlock(
  label: String,
  result: Sha256Engine.HashResult,
  onCopy: () -> Unit,
  copyTestTag: String,
) {
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "$label • ${result.metadata.name}",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
          color = TextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = Sha256Engine.formatBytes(result.metadata.sizeBytes),
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
        )
      }
      IconButton(
        onClick = onCopy,
        modifier = Modifier.minimumInteractiveComponentSize().testTag(copyTestTag),
      ) {
        Icon(
          imageVector = Icons.Filled.ContentCopy,
          contentDescription = "Copy $label hash",
          tint = EmeraldBright,
        )
      }
    }
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(10.dp),
      color = ObsidianInput,
      border = BorderStroke(1.dp, BorderSubtle),
    ) {
      SelectionContainer {
        Text(
          text = result.sha256Hex,
          style = HashMonoTextStyle,
          color = TextPrimary,
          modifier = Modifier.padding(12.dp),
        )
      }
    }
  }
}
