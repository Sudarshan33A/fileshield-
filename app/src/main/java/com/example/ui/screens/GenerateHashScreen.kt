package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.FileSlotState
import com.example.ui.components.FileDropUploadCard
import com.example.ui.components.FileMetadataCard
import com.example.ui.components.PrivacyBoundaryCard
import com.example.ui.components.Sha256OutputCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun GenerateHashScreen(
  slotState: FileSlotState,
  onSelectFileClick: () -> Unit,
  onFileDropped: (Uri) -> Unit,
  onCopyHash: (String) -> Unit,
  onDownloadReport: () -> Unit,
  onPreviewReport: () -> Unit,
  onClear: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier =
        Modifier.widthIn(max = 760.dp)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = "SHA-256 Hash Generator",
          style = MaterialTheme.typography.headlineMedium,
          color = TextPrimary,
        )
        Text(
          text =
            "Select or drop a file to compute its deterministic 64-character SHA-256 fingerprint locally.",
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
      }

      FileDropUploadCard(
        title = "Upload a File to Hash",
        subtitle = "Tap to select or drag & drop a file (up to 100 MB)",
        slotState = slotState,
        onSelectFileClick = onSelectFileClick,
        onFileDropped = onFileDropped,
        onClearClick = onClear,
        testTag = "generator_dropzone",
      )

      slotState.result?.let { hashResult ->
        Sha256OutputCard(
          sha256Hex = hashResult.sha256Hex,
          onCopyClick = { onCopyHash(hashResult.sha256Hex) },
          onDownloadReportClick = onDownloadReport,
          onPreviewReportClick = onPreviewReport,
          copyTestTag = "generator_copy_hash_button",
          downloadTestTag = "generator_download_report_button",
        )

        FileMetadataCard(result = hashResult)
      }

      PrivacyBoundaryCard()
      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}
