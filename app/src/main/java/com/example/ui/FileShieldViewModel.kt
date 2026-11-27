package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.crypto.ReportGenerator
import com.example.crypto.Sha256Engine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

interface FileHashingGateway {
  fun isSha256Supported(): Boolean

  suspend fun hashUri(uri: Uri, onProgress: (Float) -> Unit): Sha256Engine.HashResult
}

class AndroidFileHashingGateway(private val appContext: Context) : FileHashingGateway {
  override fun isSha256Supported(): Boolean = Sha256Engine.isSha256Supported()

  override suspend fun hashUri(uri: Uri, onProgress: (Float) -> Unit): Sha256Engine.HashResult =
    Sha256Engine.hashUri(appContext, uri, onProgress)
}

data class FileSlotState(
  val isLoading: Boolean = false,
  val progress: Float = 0f,
  val result: Sha256Engine.HashResult? = null,
  val errorMessage: String? = null,
) {
  val hasContent: Boolean
    get() = isLoading || result != null || errorMessage != null
}

enum class ComparisonVerdict {
  MATCH,
  MISMATCH,
}

data class ComparisonOutcome(
  val verdict: ComparisonVerdict,
  val fileA: Sha256Engine.HashResult,
  val fileB: Sha256Engine.HashResult,
)

enum class VerificationVerdict {
  VERIFIED,
  HASH_MISMATCH,
}

data class VerificationOutcome(
  val verdict: VerificationVerdict,
  val fileResult: Sha256Engine.HashResult,
  val expectedHashNormalized: String,
)

data class PendingReport(
  val title: String,
  val suggestedFileName: String,
  val content: String,
)

data class FileShieldUiState(
  val isCryptoSupported: Boolean = true,
  val generatorSlot: FileSlotState = FileSlotState(),
  val compareSlotA: FileSlotState = FileSlotState(),
  val compareSlotB: FileSlotState = FileSlotState(),
  val comparisonOutcome: ComparisonOutcome? = null,
  val verifyFileSlot: FileSlotState = FileSlotState(),
  val expectedHashInput: String = "",
  val expectedHashValidationError: String? = null,
  val verificationOutcome: VerificationOutcome? = null,
  val pendingReportPreview: PendingReport? = null,
  val pendingReportSave: PendingReport? = null,
) {
  val hasAnyWorkspaceData: Boolean
    get() =
      generatorSlot.hasContent ||
        compareSlotA.hasContent ||
        compareSlotB.hasContent ||
        verifyFileSlot.hasContent ||
        expectedHashInput.isNotBlank() ||
        expectedHashValidationError != null
}

class FileShieldViewModel(
  private val hashingGateway: FileHashingGateway,
) : ViewModel() {

  private val _uiState =
    MutableStateFlow(FileShieldUiState(isCryptoSupported = hashingGateway.isSha256Supported()))
  val uiState: StateFlow<FileShieldUiState> = _uiState.asStateFlow()

  private var generatorJob: Job? = null
  private var compareAJob: Job? = null
  private var compareBJob: Job? = null
  private var verifyJob: Job? = null

  // --- Feature 2: Single File Hash Generator ---

  fun processGeneratorFile(uri: Uri) {
    if (!ensureCryptoSupportedForSlot { err ->
        _uiState.update { it.copy(generatorSlot = FileSlotState(errorMessage = err)) }
      }
    ) return

    generatorJob?.cancel()
    generatorJob =
      viewModelScope.launch {
        _uiState.update {
          it.copy(generatorSlot = FileSlotState(isLoading = true, progress = 0f))
        }
        try {
          val result =
            hashingGateway.hashUri(uri) { progress ->
              _uiState.update { state ->
                state.copy(generatorSlot = state.generatorSlot.copy(progress = progress))
              }
            }
          _uiState.update {
            it.copy(generatorSlot = FileSlotState(isLoading = false, progress = 1f, result = result))
          }
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          _uiState.update {
            it.copy(
              generatorSlot =
                FileSlotState(
                  isLoading = false,
                  errorMessage = e.message ?: "Failed to calculate SHA-256 hash.",
                )
            )
          }
        }
      }
  }

  fun clearGenerator() {
    generatorJob?.cancel()
    _uiState.update { it.copy(generatorSlot = FileSlotState()) }
  }

  // --- Feature 3: Two-File Comparison ---

  fun processCompareFile(isFileA: Boolean, uri: Uri) {
    if (!ensureCryptoSupportedForSlot { err ->
        _uiState.update { state ->
          if (isFileA) {
            state.copy(compareSlotA = FileSlotState(errorMessage = err), comparisonOutcome = null)
          } else {
            state.copy(compareSlotB = FileSlotState(errorMessage = err), comparisonOutcome = null)
          }
        }
      }
    ) return

    val activeJob = if (isFileA) compareAJob else compareBJob
    activeJob?.cancel()

    val newJob =
      viewModelScope.launch {
        _uiState.update { state ->
          if (isFileA) {
            state.copy(
              compareSlotA = FileSlotState(isLoading = true, progress = 0f),
              comparisonOutcome = null,
            )
          } else {
            state.copy(
              compareSlotB = FileSlotState(isLoading = true, progress = 0f),
              comparisonOutcome = null,
            )
          }
        }

        try {
          val result =
            hashingGateway.hashUri(uri) { progress ->
              _uiState.update { state ->
                if (isFileA) {
                  state.copy(compareSlotA = state.compareSlotA.copy(progress = progress))
                } else {
                  state.copy(compareSlotB = state.compareSlotB.copy(progress = progress))
                }
              }
            }
          _uiState.update { state ->
            val nextA =
              if (isFileA) FileSlotState(isLoading = false, progress = 1f, result = result)
              else state.compareSlotA
            val nextB =
              if (!isFileA) FileSlotState(isLoading = false, progress = 1f, result = result)
              else state.compareSlotB
            state.copy(
              compareSlotA = nextA,
              compareSlotB = nextB,
              comparisonOutcome = computeComparison(nextA.result, nextB.result),
            )
          }
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          val errSlot =
            FileSlotState(
              isLoading = false,
              errorMessage = e.message ?: "Failed to read file for comparison.",
            )
          _uiState.update { state ->
            if (isFileA) {
              state.copy(compareSlotA = errSlot, comparisonOutcome = null)
            } else {
              state.copy(compareSlotB = errSlot, comparisonOutcome = null)
            }
          }
        }
      }

    if (isFileA) compareAJob = newJob else compareBJob = newJob
  }

  fun clearCompareSlot(isFileA: Boolean) {
    if (isFileA) {
      compareAJob?.cancel()
      _uiState.update { it.copy(compareSlotA = FileSlotState(), comparisonOutcome = null) }
    } else {
      compareBJob?.cancel()
      _uiState.update { it.copy(compareSlotB = FileSlotState(), comparisonOutcome = null) }
    }
  }

  fun clearComparison() {
    compareAJob?.cancel()
    compareBJob?.cancel()
    _uiState.update {
      it.copy(
        compareSlotA = FileSlotState(),
        compareSlotB = FileSlotState(),
        comparisonOutcome = null,
      )
    }
  }

  private fun computeComparison(
    fileA: Sha256Engine.HashResult?,
    fileB: Sha256Engine.HashResult?,
  ): ComparisonOutcome? {
    if (fileA == null || fileB == null) return null
    val verdict =
      if (fileA.sha256Hex.equals(fileB.sha256Hex, ignoreCase = true)) {
        ComparisonVerdict.MATCH
      } else {
        ComparisonVerdict.MISMATCH
      }
    return ComparisonOutcome(verdict = verdict, fileA = fileA, fileB = fileB)
  }

  // --- Feature 4: Expected Hash Verification ---

  fun processVerifyFile(uri: Uri) {
    if (!ensureCryptoSupportedForSlot { err ->
        _uiState.update {
          it.copy(verifyFileSlot = FileSlotState(errorMessage = err), verificationOutcome = null)
        }
      }
    ) return

    verifyJob?.cancel()
    verifyJob =
      viewModelScope.launch {
        _uiState.update {
          it.copy(
            verifyFileSlot = FileSlotState(isLoading = true, progress = 0f),
            verificationOutcome = null,
          )
        }
        try {
          val result =
            hashingGateway.hashUri(uri) { progress ->
              _uiState.update { state ->
                state.copy(verifyFileSlot = state.verifyFileSlot.copy(progress = progress))
              }
            }
          _uiState.update { state ->
            val validation =
              if (state.expectedHashInput.isNotBlank()) {
                Sha256Engine.validateHexInput(state.expectedHashInput)
              } else {
                null
              }
            val outcome =
              if (validation is Sha256Engine.HexValidationResult.Valid) {
                computeVerification(result, validation.normalizedHex)
              } else {
                null
              }
            state.copy(
              verifyFileSlot = FileSlotState(isLoading = false, progress = 1f, result = result),
              verificationOutcome = outcome,
            )
          }
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          _uiState.update {
            it.copy(
              verifyFileSlot =
                FileSlotState(
                  isLoading = false,
                  errorMessage = e.message ?: "Failed to read file for verification.",
                ),
              verificationOutcome = null,
            )
          }
        }
      }
  }

  fun updateExpectedHashInput(newValue: String) {
    _uiState.update { state ->
      val trimmed = newValue.trim()
      val validationError =
        if (trimmed.isEmpty()) {
          null
        } else {
          when (val res = Sha256Engine.validateHexInput(trimmed)) {
            is Sha256Engine.HexValidationResult.Valid -> null
            is Sha256Engine.HexValidationResult.Invalid -> res.message
          }
        }

      val fileResult = state.verifyFileSlot.result
      val autoOutcome =
        if (fileResult != null && validationError == null && trimmed.isNotEmpty()) {
          val valid =
            (Sha256Engine.validateHexInput(trimmed) as? Sha256Engine.HexValidationResult.Valid)
          valid?.let { computeVerification(fileResult, it.normalizedHex) }
        } else {
          null
        }

      state.copy(
        expectedHashInput = newValue,
        expectedHashValidationError = validationError,
        verificationOutcome = autoOutcome,
      )
    }
  }

  fun verifyNow() {
    val state = _uiState.value
    val validation = Sha256Engine.validateHexInput(state.expectedHashInput)
    if (validation is Sha256Engine.HexValidationResult.Invalid) {
      _uiState.update {
        it.copy(
          expectedHashValidationError = validation.message,
          verificationOutcome = null,
        )
      }
      return
    }
    val normalizedHex = (validation as Sha256Engine.HexValidationResult.Valid).normalizedHex
    val fileResult = state.verifyFileSlot.result
    if (fileResult == null) {
      _uiState.update {
        it.copy(
          verifyFileSlot =
            state.verifyFileSlot.copy(
              errorMessage = "Please upload or select a file before verifying."
            ),
          expectedHashValidationError = null,
          verificationOutcome = null,
        )
      }
      return
    }

    _uiState.update {
      it.copy(
        expectedHashValidationError = null,
        verificationOutcome = computeVerification(fileResult, normalizedHex),
      )
    }
  }

  fun clearVerify() {
    verifyJob?.cancel()
    _uiState.update {
      it.copy(
        verifyFileSlot = FileSlotState(),
        expectedHashInput = "",
        expectedHashValidationError = null,
        verificationOutcome = null,
      )
    }
  }

  private fun computeVerification(
    fileResult: Sha256Engine.HashResult,
    normalizedExpectedHex: String,
  ): VerificationOutcome {
    val isMatch = fileResult.sha256Hex.equals(normalizedExpectedHex, ignoreCase = true)
    return VerificationOutcome(
      verdict = if (isMatch) VerificationVerdict.VERIFIED else VerificationVerdict.HASH_MISMATCH,
      fileResult = fileResult,
      expectedHashNormalized = normalizedExpectedHex,
    )
  }

  // --- Feature 5: Report Preview & Download ---

  fun requestGeneratorReport(saveImmediately: Boolean) {
    val result = _uiState.value.generatorSlot.result ?: return
    val report =
      PendingReport(
        title = "SHA-256 Hash Report",
        suggestedFileName = ReportGenerator.suggestedFileName("hash"),
        content = ReportGenerator.buildSingleHashReport(result),
      )
    dispatchReport(report, saveImmediately)
  }

  fun requestComparisonReport(saveImmediately: Boolean) {
    val outcome = _uiState.value.comparisonOutcome ?: return
    val report =
      PendingReport(
        title = "File Comparison Report",
        suggestedFileName = ReportGenerator.suggestedFileName("compare"),
        content =
          ReportGenerator.buildComparisonReport(
            fileA = outcome.fileA,
            fileB = outcome.fileB,
            isMatch = outcome.verdict == ComparisonVerdict.MATCH,
          ),
      )
    dispatchReport(report, saveImmediately)
  }

  fun requestVerificationReport(saveImmediately: Boolean) {
    val outcome = _uiState.value.verificationOutcome ?: return
    val report =
      PendingReport(
        title = "Hash Verification Report",
        suggestedFileName = ReportGenerator.suggestedFileName("verify"),
        content =
          ReportGenerator.buildVerificationReport(
            fileResult = outcome.fileResult,
            expectedHash = outcome.expectedHashNormalized,
            isVerified = outcome.verdict == VerificationVerdict.VERIFIED,
          ),
      )
    dispatchReport(report, saveImmediately)
  }

  private fun dispatchReport(report: PendingReport, saveImmediately: Boolean) {
    if (saveImmediately) {
      _uiState.update { it.copy(pendingReportSave = report) }
    } else {
      _uiState.update { it.copy(pendingReportPreview = report) }
    }
  }

  fun dismissReportPreview() {
    _uiState.update { it.copy(pendingReportPreview = null) }
  }

  fun triggerSaveFromPreview() {
    val preview = _uiState.value.pendingReportPreview ?: return
    _uiState.update { it.copy(pendingReportPreview = null, pendingReportSave = preview) }
  }

  fun consumePendingReportSave() {
    _uiState.update { it.copy(pendingReportSave = null) }
  }

  // --- Feature 6: Clear All ---

  fun clearAll() {
    generatorJob?.cancel()
    compareAJob?.cancel()
    compareBJob?.cancel()
    verifyJob?.cancel()
    _uiState.update {
      FileShieldUiState(isCryptoSupported = hashingGateway.isSha256Supported())
    }
  }

  private fun ensureCryptoSupportedForSlot(onUnsupported: (String) -> Unit): Boolean {
    if (!hashingGateway.isSha256Supported()) {
      onUnsupported(
        "SHA-256 cryptographic hashing is not supported in this runtime environment."
      )
      return false
    }
    return true
  }

  class Factory(private val appContext: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return FileShieldViewModel(AndroidFileHashingGateway(appContext.applicationContext)) as T
    }
  }
}
