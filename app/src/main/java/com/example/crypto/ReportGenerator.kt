package com.example.crypto

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Formats downloadable plain-text (.txt) integrity reports for hash generation,
 * two-file comparison, and expected hash verification.
 */
object ReportGenerator {

  fun buildSingleHashReport(
    result: Sha256Engine.HashResult,
    generatedAtMillis: Long = System.currentTimeMillis(),
  ): String {
    val timestamp = formatReportTimestamp(generatedAtMillis)
    return buildString {
      appendLine("============================================================")
      appendLine("FileShield – File Integrity Report")
      appendLine("============================================================")
      appendLine("Generated On   : $timestamp")
      appendLine("Operation      : SHA-256 Hash Generation")
      appendLine("Environment    : On-Device Local Processing (Zero Uploads)")
      appendLine()
      appendLine("--- File Details -------------------------------------------")
      appendLine("File Name      : ${result.metadata.name}")
      appendLine("File Size      : ${Sha256Engine.formatBytes(result.metadata.sizeBytes)}")
      appendLine("File Type      : ${result.metadata.mimeType}")
      appendLine("Last Modified  : ${Sha256Engine.formatTimestamp(result.metadata.lastModifiedMillis)}")
      appendLine()
      appendLine("--- Cryptographic Digest -----------------------------------")
      appendLine("Algorithm      : SHA-256 (256-bit / 64 hex characters)")
      appendLine("SHA-256 Hash   : ${result.sha256Hex}")
      appendLine("Compute Time   : ${result.elapsedMillis} ms")
      appendLine()
      appendLine("--- Security & Privacy Notice ------------------------------")
      appendLine("1. All hashing ran locally on-device using raw file bytes.")
      appendLine("2. No file contents or hashes were sent to any external server.")
      appendLine("3. A SHA-256 fingerprint identifies byte-for-byte contents;")
      appendLine("   it does not evaluate or guarantee that a file is safe.")
      appendLine("============================================================")
    }
  }

  fun buildComparisonReport(
    fileA: Sha256Engine.HashResult,
    fileB: Sha256Engine.HashResult,
    isMatch: Boolean,
    generatedAtMillis: Long = System.currentTimeMillis(),
  ): String {
    val timestamp = formatReportTimestamp(generatedAtMillis)
    val verdict =
      if (isMatch) {
        "MATCH – Both files have identical contents."
      } else {
        "MISMATCH – File contents are different."
      }
    val explanation =
      if (isMatch) {
        "Both files produced the exact same 64-character SHA-256 digest, confirming identical byte sequences."
      } else {
        "The two files produced different SHA-256 digests, confirming their byte contents differ."
      }

    return buildString {
      appendLine("============================================================")
      appendLine("FileShield – File Integrity Comparison Report")
      appendLine("============================================================")
      appendLine("Generated On   : $timestamp")
      appendLine("Operation      : Two-File SHA-256 Comparison")
      appendLine("Result         : $verdict")
      appendLine("Summary        : $explanation")
      appendLine()
      appendLine("--- File A -------------------------------------------------")
      appendLine("File Name      : ${fileA.metadata.name}")
      appendLine("File Size      : ${Sha256Engine.formatBytes(fileA.metadata.sizeBytes)}")
      appendLine("File Type      : ${fileA.metadata.mimeType}")
      appendLine("SHA-256 Hash   : ${fileA.sha256Hex}")
      appendLine()
      appendLine("--- File B -------------------------------------------------")
      appendLine("File Name      : ${fileB.metadata.name}")
      appendLine("File Size      : ${Sha256Engine.formatBytes(fileB.metadata.sizeBytes)}")
      appendLine("File Type      : ${fileB.metadata.mimeType}")
      appendLine("SHA-256 Hash   : ${fileB.sha256Hex}")
      appendLine()
      appendLine("--- Security & Privacy Notice ------------------------------")
      appendLine("1. Matching hashes prove identical file contents, NOT file safety")
      appendLine("   or absence of malware.")
      appendLine("2. All hashing was performed locally on-device with zero uploads.")
      appendLine("============================================================")
    }
  }

  fun buildVerificationReport(
    fileResult: Sha256Engine.HashResult,
    expectedHash: String,
    isVerified: Boolean,
    generatedAtMillis: Long = System.currentTimeMillis(),
  ): String {
    val timestamp = formatReportTimestamp(generatedAtMillis)
    val normalizedExpected = expectedHash.trim().lowercase(Locale.US)
    val verdict = if (isVerified) "VERIFIED" else "HASH MISMATCH"
    val explanation =
      if (isVerified) {
        "The calculated SHA-256 digest matches the expected SHA-256 hash exactly."
      } else {
        "The calculated SHA-256 digest does NOT match the expected SHA-256 hash. The file may be altered, corrupted, or different from the reference."
      }

    return buildString {
      appendLine("============================================================")
      appendLine("FileShield – Hash Verification Report")
      appendLine("============================================================")
      appendLine("Generated On   : $timestamp")
      appendLine("Operation      : Expected SHA-256 Verification")
      appendLine("Result         : $verdict")
      appendLine("Summary        : $explanation")
      appendLine()
      appendLine("--- File Details -------------------------------------------")
      appendLine("File Name      : ${fileResult.metadata.name}")
      appendLine("File Size      : ${Sha256Engine.formatBytes(fileResult.metadata.sizeBytes)}")
      appendLine("File Type      : ${fileResult.metadata.mimeType}")
      appendLine("Last Modified  : ${Sha256Engine.formatTimestamp(fileResult.metadata.lastModifiedMillis)}")
      appendLine()
      appendLine("--- Digest Comparison --------------------------------------")
      appendLine("Expected Hash  : $normalizedExpected")
      appendLine("Calculated Hash: ${fileResult.sha256Hex}")
      appendLine()
      appendLine("--- Security & Privacy Notice ------------------------------")
      appendLine("1. A VERIFIED result confirms byte-level equality with the reference")
      appendLine("   hash; it does not verify that the file is free of malware.")
      appendLine("2. All hashing was performed locally on-device with zero uploads.")
      appendLine("============================================================")
    }
  }

  fun suggestedFileName(prefix: String, nowMillis: Long = System.currentTimeMillis()): String {
    val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(nowMillis))
    return "fileshield-$prefix-$stamp.txt"
  }

  private fun formatReportTimestamp(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.getDefault()).format(Date(millis))
}
