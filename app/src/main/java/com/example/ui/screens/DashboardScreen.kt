package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.PrivacyBoundaryCard
import com.example.ui.theme.BorderActive
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.CyanTint
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldTint
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun DashboardScreen(
  onNavigateToGenerate: () -> Unit,
  onNavigateToCompare: () -> Unit,
  onNavigateToVerify: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BoxWithConstraints(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    val isWide = maxWidth >= 680.dp
    Column(
      modifier =
        Modifier.widthIn(max = 920.dp)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Hero Banner
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianCard),
        border = BorderStroke(1.dp, BorderActive.copy(alpha = 0.35f)),
      ) {
        Box(modifier = Modifier.fillMaxWidth()) {
          Image(
            painter = painterResource(id = R.drawable.img_shield_hero_1795764947870),
            contentDescription = "FileShield cryptographic security emblem",
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
          )
          Box(
            modifier =
              Modifier.matchParentSize()
                .background(
                  Brush.horizontalGradient(
                    colors =
                      listOf(
                        NavyDeep.copy(alpha = 0.96f),
                        NavyDeep.copy(alpha = 0.88f),
                        NavyDeep.copy(alpha = 0.42f),
                      )
                  )
                )
          )
          Column(
            modifier = Modifier.fillMaxWidth().padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(50),
              color = EmeraldTint,
              border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.5f)),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Filled.Lock,
                  contentDescription = null,
                  tint = EmeraldBright,
                  modifier = Modifier.size(13.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "ON-DEVICE SHA-256 ENGINE",
                  style = MaterialTheme.typography.labelSmall,
                  color = EmeraldBright,
                )
              }
            }

            Text(
              text = stringResource(id = R.string.app_name),
              style = MaterialTheme.typography.displaySmall,
              color = TextPrimary,
            )
            Text(
              text = stringResource(id = R.string.tagline),
              style = MaterialTheme.typography.titleMedium,
              color = EmeraldBright,
            )
            Text(
              text =
                "Cryptographic file integrity verification powered by local SHA-256 hashing. Zero uploads, zero cloud storage.",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
              modifier = Modifier.widthIn(max = 480.dp),
            )
          }
        }
      }

      // What is File Integrity?
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianCard),
        border = BorderStroke(1.dp, BorderSubtle),
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Box(
            modifier =
              Modifier.size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(CyanTint),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.Shield,
              contentDescription = null,
              tint = CyanAccent,
              modifier = Modifier.size(22.dp),
            )
          }
          Spacer(modifier = Modifier.width(14.dp))
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = "What is File Integrity?",
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
            Text(
              text =
                "Every file has a unique 64-character SHA-256 digital fingerprint derived strictly from its raw bytes. If even a single character or bit changes during download, transfer, or storage, the SHA-256 hash changes completely—letting you confirm whether a file is exact and unaltered.",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
            )
          }
        }
      }

      Text(
        text = "SECURITY TOOLS",
        style = MaterialTheme.typography.labelMedium,
        color = EmeraldBright,
        modifier = Modifier.padding(top = 4.dp),
      )

      // Three Primary Actions
      if (isWide) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          DashboardActionCard(
            title = "Generate SHA-256 Hash",
            description = "Calculate the unique 64-char cryptographic fingerprint of any file.",
            icon = Icons.Filled.Fingerprint,
            accentColor = EmeraldBright,
            accentTint = EmeraldTint,
            onClick = onNavigateToGenerate,
            testTag = "action_generate_hash",
            modifier = Modifier.weight(1f),
          )
          DashboardActionCard(
            title = "Compare Two Files",
            description = "Check if two files contain identical bytes regardless of file name.",
            icon = Icons.Filled.CompareArrows,
            accentColor = CyanAccent,
            accentTint = CyanTint,
            onClick = onNavigateToCompare,
            testTag = "action_compare_files",
            modifier = Modifier.weight(1f),
          )
          DashboardActionCard(
            title = "Verify Existing Hash",
            description = "Validate a downloaded file against a published SHA-256 checksum.",
            icon = Icons.Filled.VerifiedUser,
            accentColor = EmeraldPrimary,
            accentTint = EmeraldTint,
            onClick = onNavigateToVerify,
            testTag = "action_verify_hash",
            modifier = Modifier.weight(1f),
          )
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          DashboardActionCard(
            title = "Generate SHA-256 Hash",
            description = "Calculate the unique 64-char cryptographic fingerprint of any file.",
            icon = Icons.Filled.Fingerprint,
            accentColor = EmeraldBright,
            accentTint = EmeraldTint,
            onClick = onNavigateToGenerate,
            testTag = "action_generate_hash",
          )
          DashboardActionCard(
            title = "Compare Two Files",
            description = "Check if two files contain identical bytes regardless of file name.",
            icon = Icons.Filled.CompareArrows,
            accentColor = CyanAccent,
            accentTint = CyanTint,
            onClick = onNavigateToCompare,
            testTag = "action_compare_files",
          )
          DashboardActionCard(
            title = "Verify Against Existing Hash",
            description = "Validate a file against a previously saved or published SHA-256 hash.",
            icon = Icons.Filled.VerifiedUser,
            accentColor = EmeraldPrimary,
            accentTint = EmeraldTint,
            onClick = onNavigateToVerify,
            testTag = "action_verify_hash",
          )
        }
      }

      PrivacyBoundaryCard()
      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}

@Composable
private fun DashboardActionCard(
  title: String,
  description: String,
  icon: ImageVector,
  accentColor: Color,
  accentTint: Color,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .clickable(onClick = onClick)
        .minimumInteractiveComponentSize()
        .testTag(testTag),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = ObsidianCard),
    border = BorderStroke(1.dp, BorderSubtle),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier.size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(accentTint),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = accentColor,
          modifier = Modifier.size(26.dp),
        )
      }
      Spacer(modifier = Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
          color = TextPrimary,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
          text = description,
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
        )
      }
      Spacer(modifier = Modifier.width(8.dp))
      Box(
        modifier =
          Modifier.size(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(ObsidianElevated),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}
