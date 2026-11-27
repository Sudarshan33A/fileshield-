package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.FileSlotState
import com.example.ui.VerificationOutcome
import com.example.ui.VerificationVerdict
import com.example.ui.components.FileDropUploadCard
import com.example.ui.components.FileMetadataCard
import com.example.ui.components.PrivacyBoundaryCard
import com.example.ui.components.VerdictBannerCard
import com.example.ui.theme.BorderActive
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.HashMonoTextStyle
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianInput
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VerifyHashScreen(
  fileSlot: FileSlotState,
  expectedHashInput: String,
  validationError: String?,
  outcome: VerificationOutcome?,
  onSelectFileClick: () -> Unit,
  onFileDropped: (Uri) -> Unit,
  onExpectedHashChange: (String) -> Unit,
  onPasteHashClick: () -> Unit,
  onVerifyClick: () -> Unit,
  onClear: () -> Unit,
  onCopyHash: (String) -> Unit,
  onDownloadReport: () -> Unit,
  onPreviewReport: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier =
        Modifier.widthIn(max = 780.dp)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = "Verify Against Expected Hash",
          style = MaterialTheme.typography.headlineMedium,
          color = TextPrimary,
        )
        Text(
          text =
            "Upload a file and paste an official 64-character SHA-256 checksum to verify byte-level integrity.",
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
      }

      FileDropUploadCard(
        title = "Select File to Verify",
        subtitle = "Tap to choose or drag & drop the file to inspect",
        slotState = fileSlot,
        onSelectFileClick = onSelectFileClick,
        onFileDropped = onFileDropped,
        onClearClick = onClear,
        testTag = "verify_file_dropzone",
      )

      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianCard),
        border =
          BorderStroke(
            1.dp,
            if (validationError != null) CrimsonError.copy(alpha = 0.7f) else BorderSubtle,
          ),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "EXPECTED SHA-256 HASH",
              style = MaterialTheme.typography.labelMedium,
              color = EmeraldBright,
            )
            val trimmedLen = expectedHashInput.trim().length
            Text(
              text = "$trimmedLen / 64 hex",
              style = MaterialTheme.typography.labelSmall,
              color =
                when {
                  trimmedLen == 64 && validationError == null -> EmeraldBright
                  validationError != null -> CrimsonBright
                  else -> TextMuted
                },
            )
          }

          OutlinedTextField(
            value = expectedHashInput,
            onValueChange = onExpectedHashChange,
            modifier = Modifier.fillMaxWidth().testTag("expected_hash_input"),
            textStyle = HashMonoTextStyle.copy(color = TextPrimary),
            placeholder = {
              Text(
                text = "Paste 64-character hex SHA-256 checksum...",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
              )
            },
            isError = validationError != null,
            trailingIcon = {
              Row {
                if (expectedHashInput.isNotEmpty()) {
                  IconButton(
                    onClick = { onExpectedHashChange("") },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Clear,
                      contentDescription = "Clear expected hash",
                      tint = TextSecondary,
                    )
                  }
                }
                IconButton(
                  onClick = onPasteHashClick,
                  modifier =
                    Modifier.minimumInteractiveComponentSize().testTag("paste_hash_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.ContentPaste,
                    contentDescription = "Paste hash from clipboard",
                    tint = EmeraldBright,
                  )
                }
              }
            },
            minLines = 2,
            maxLines = 3,
            shape = RoundedCornerShape(12.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedContainerColor = ObsidianInput,
                unfocusedContainerColor = ObsidianInput,
                errorContainerColor = ObsidianInput,
                focusedBorderColor = EmeraldPrimary,
                unfocusedBorderColor = BorderSubtle,
                errorBorderColor = CrimsonError,
                cursorColor = EmeraldBright,
              ),
          )

          validationError?.let { err ->
            Text(
              text = err,
              style = MaterialTheme.typography.bodySmall,
              color = CrimsonBright,
              modifier = Modifier.testTag("expected_hash_error"),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Button(
              onClick = onVerifyClick,
              enabled = !fileSlot.isLoading,
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = EmeraldPrimary,
                  contentColor = Color(0xFF021A10),
                ),
              modifier =
                Modifier.weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("verify_hash_submit_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.VerifiedUser,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("Verify Hash")
            }

            if (fileSlot.hasContent || expectedHashInput.isNotBlank()) {
              TextButton(
                onClick = onClear,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("verify_clear_btn"),
              ) {
                Text("Clear", color = TextSecondary)
              }
            }
          }
        }
      }

      if (outcome != null) {
        val isVerified = outcome.verdict == VerificationVerdict.VERIFIED
        val headline =
          if (isVerified) {
            stringResource(id = R.string.verified_banner)
          } else {
            stringResource(id = R.string.hash_mismatch_banner)
          }
        val explanation =
          if (isVerified) {
            "The uploaded file's SHA-256 digest matches your expected checksum byte-for-byte. Note: Matching hashes prove content equality, not that the file is safe or free of malware."
          } else {
            "The uploaded file's SHA-256 digest does NOT match your expected checksum. The file may be modified, corrupted, or different from the source."
          }

        VerdictBannerCard(
          isSuccess = isVerified,
          badgeLabel = if (isVerified) "INTEGRITY CONFIRMED" else "VERIFICATION FAILED",
          headline = headline,
          explanation = explanation,
          testTag = "verification_verdict_banner",
        )

        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = ObsidianCard),
          border = BorderStroke(1.dp, BorderSubtle),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "HASH COMPARISON DETAILS",
              style = MaterialTheme.typography.labelMedium,
              color = EmeraldBright,
            )

            HashComparisonRow(
              label = "Expected SHA-256",
              hash = outcome.expectedHashNormalized,
              onCopy = { onCopyHash(outcome.expectedHashNormalized) },
            )
            HashComparisonRow(
              label = "Calculated File SHA-256",
              hash = outcome.fileResult.sha256Hex,
              onCopy = { onCopyHash(outcome.fileResult.sha256Hex) },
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
                  Modifier.minimumInteractiveComponentSize().testTag("verify_download_report_btn"),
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
                  Modifier.minimumInteractiveComponentSize().testTag("verify_preview_report_btn"),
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
            }
          }
        }

        FileMetadataCard(result = outcome.fileResult)
      }

      PrivacyBoundaryCard()
      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}

@Composable
private fun HashComparisonRow(
  label: String,
  hash: String,
  onCopy: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary,
      )
      IconButton(
        onClick = onCopy,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Icon(
          imageVector = Icons.Filled.ContentCopy,
          contentDescription = "Copy $label",
          tint = EmeraldBright,
          modifier = Modifier.size(18.dp),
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
          text = hash,
          style = HashMonoTextStyle,
          color = TextPrimary,
          modifier = Modifier.padding(12.dp),
        )
      }
    }
  }
}
