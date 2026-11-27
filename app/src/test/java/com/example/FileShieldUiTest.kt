package com.example

import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.crypto.Sha256Engine
import com.example.ui.ComparisonVerdict
import com.example.ui.FileShieldViewModel
import com.example.ui.FileSlotState
import com.example.ui.theme.FileShieldTheme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class FileShieldUiTest {

  @get:Rule val composeTestRule = createComposeRule()

  private fun waitForSlot(getter: () -> FileSlotState) {
    composeTestRule.waitUntil(timeoutMillis = 5000) {
      shadowOf(Looper.getMainLooper()).idle()
      val slot = getter()
      slot.result != null || slot.errorMessage != null
    }
    val finalSlot = getter()
    assertNull("Unexpected hashing error: ${finalSlot.errorMessage}", finalSlot.errorMessage)
    assertNotNull(finalSlot.result)
    composeTestRule.waitForIdle()
  }

  @Test
  fun `full CUJ - dashboard, hash generation, copy, comparison, verification, and clear all`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val tempDir = context.cacheDir

    val fileAlpha = File(tempDir, "alpha.txt").apply { writeText("FileShield-Payload-1") }
    val fileAlphaCopy =
      File(tempDir, "alpha_renamed.txt").apply { writeText("FileShield-Payload-1") }
    val fileBeta = File(tempDir, "beta.txt").apply { writeText("FileShield-Payload-2") }

    val viewModel = FileShieldViewModel(com.example.ui.AndroidFileHashingGateway(context))

    composeTestRule.setContent { FileShieldTheme { FileShieldApp(viewModel = viewModel) } }
    composeTestRule.waitForIdle()

    // 1. Dashboard renders tagline and 3 main actions
    composeTestRule.onNodeWithText("Verify. Compare. Protect.").assertIsDisplayed()
    composeTestRule.onNodeWithTag("action_generate_hash").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("action_compare_files").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("action_verify_hash").performScrollTo().assertIsDisplayed()

    // 2. Navigate to Generate Hash and hash a real file
    composeTestRule.onNodeWithTag("action_generate_hash").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    viewModel.processGeneratorFile(Uri.fromFile(fileAlpha))
    waitForSlot { viewModel.uiState.value.generatorSlot }

    val expectedHashAlpha = viewModel.uiState.value.generatorSlot.result!!.sha256Hex
    assertEquals(64, expectedHashAlpha.length)
    composeTestRule.onNodeWithTag("generated_sha256_text").performScrollTo().assertIsDisplayed()

    // Copy hash to ClipboardManager
    composeTestRule.onNodeWithTag("generator_copy_hash_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    assertEquals(expectedHashAlpha, clipboard.primaryClip?.getItemAt(0)?.text?.toString())

    // Preview report dialog opens and displays report content
    composeTestRule.onNodeWithTag("preview_report_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("dialog_save_report_button").assertIsDisplayed()
    composeTestRule.onNodeWithText("Close").performClick()
    composeTestRule.waitForIdle()

    // 3. Navigate to Compare Two Files: MATCH for identical contents with different filenames
    composeTestRule.onNodeWithTag("nav_compare").performClick()
    composeTestRule.waitForIdle()

    viewModel.processCompareFile(isFileA = true, uri = Uri.fromFile(fileAlpha))
    viewModel.processCompareFile(isFileA = false, uri = Uri.fromFile(fileAlphaCopy))
    waitForSlot { viewModel.uiState.value.compareSlotA }
    waitForSlot { viewModel.uiState.value.compareSlotB }
    assertEquals(ComparisonVerdict.MATCH, viewModel.uiState.value.comparisonOutcome?.verdict)
    composeTestRule
      .onNodeWithText("MATCH – Both files have identical contents.")
      .performScrollTo()
      .assertIsDisplayed()

    // Now replace File B with different content -> MISMATCH
    viewModel.processCompareFile(isFileA = false, uri = Uri.fromFile(fileBeta))
    waitForSlot { viewModel.uiState.value.compareSlotB }
    assertEquals(ComparisonVerdict.MISMATCH, viewModel.uiState.value.comparisonOutcome?.verdict)
    composeTestRule
      .onNodeWithText("MISMATCH – File contents are different.")
      .performScrollTo()
      .assertIsDisplayed()

    // 4. Navigate to Verify Hash: test invalid hex validation, VERIFIED, and HASH MISMATCH
    composeTestRule.onNodeWithTag("nav_verify").performClick()
    composeTestRule.waitForIdle()

    composeTestRule
      .onNodeWithTag("expected_hash_input")
      .performScrollTo()
      .performTextInput("not-a-valid-hash")
    composeTestRule.onNodeWithTag("verify_hash_submit_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("expected_hash_error").performScrollTo().assertIsDisplayed()

    // Load fileAlpha and enter matching hash
    viewModel.processVerifyFile(Uri.fromFile(fileAlpha))
    waitForSlot { viewModel.uiState.value.verifyFileSlot }
    viewModel.updateExpectedHashInput(expectedHashAlpha)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("VERIFIED").performScrollTo().assertIsDisplayed()

    // Enter non-matching valid 64-char hash -> HASH MISMATCH
    val wrongHash = "0".repeat(64)
    viewModel.updateExpectedHashInput(wrongHash)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("HASH MISMATCH").performScrollTo().assertIsDisplayed()

    // Report generation test
    viewModel.requestVerificationReport(saveImmediately = false)
    composeTestRule.waitForIdle()
    val pendingReport = viewModel.uiState.value.pendingReportPreview
    assertNotNull(pendingReport)
    assertTrue(pendingReport!!.content.contains("HASH MISMATCH"))
    composeTestRule.onNodeWithText("Close").performClick()
    composeTestRule.waitForIdle()

    // 5. Clear All resets workspace
    composeTestRule.onNodeWithTag("clear_all_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals(false, viewModel.uiState.value.hasAnyWorkspaceData)
    assertEquals(true, Sha256Engine.isSha256Supported())
  }
}
