package com.example

import com.example.crypto.ReportGenerator
import com.example.crypto.Sha256Engine
import java.io.ByteArrayInputStream
import java.io.InputStream
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FileShieldCryptoTest {

  @Test
  fun `sha256 matches NIST empty input vector`() = runTest {
    val (hash, bytes) = Sha256Engine.hashStream(ByteArrayInputStream(ByteArray(0)), 0L)
    assertEquals(0L, bytes)
    assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", hash)
  }

  @Test
  fun `sha256 matches NIST abc vector in lowercase hex`() = runTest {
    val data = "abc".toByteArray(Charsets.UTF_8)
    val (hash, bytes) = Sha256Engine.hashStream(ByteArrayInputStream(data), data.size.toLong())
    assertEquals(3L, bytes)
    assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", hash)
    assertEquals(64, hash.length)
    assertTrue(hash.all { it in '0'..'9' || it in 'a'..'f' })
  }

  @Test
  fun `sha256 rejects files exceeding 100 MB limit`() = runTest {
    val oversizedStream =
      object : InputStream() {
        private var remaining = Sha256Engine.MAX_FILE_SIZE_BYTES + 1024L

        override fun read(): Int = if (remaining-- > 0) 0x41 else -1

        override fun read(b: ByteArray, off: Int, len: Int): Int {
          if (remaining <= 0) return -1
          val count = minOf(len.toLong(), remaining).toInt()
          b.fill(0x41, off, off + count)
          remaining -= count
          return count
        }
      }

    var caught = false
    try {
      Sha256Engine.hashStream(oversizedStream, expectedSizeBytes = null)
    } catch (_: Sha256Engine.FileTooLargeException) {
      caught = true
    }
    assertTrue("Expected FileTooLargeException for stream > 100 MB", caught)
  }

  @Test
  fun `hex validation checks empty, invalid chars, and 64-char length`() {
    assertTrue(
      Sha256Engine.validateHexInput("   ") is Sha256Engine.HexValidationResult.Invalid
    )
    assertTrue(
      Sha256Engine.validateHexInput("zzzz" + "0".repeat(60))
        is Sha256Engine.HexValidationResult.Invalid
    )
    assertTrue(
      Sha256Engine.validateHexInput("a".repeat(63)) is Sha256Engine.HexValidationResult.Invalid
    )
    val valid =
      Sha256Engine.validateHexInput(
        "  BA7816BF8F01CFEA414140DE5DAE2223B00361A396177A9CB410FF61F20015AD  "
      )
    assertTrue(valid is Sha256Engine.HexValidationResult.Valid)
    assertEquals(
      "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
      (valid as Sha256Engine.HexValidationResult.Valid).normalizedHex,
    )
    assertFalse(Sha256Engine.isValidSha256Hex("1234"))
  }

  @Test
  fun `report generator includes required fields and security notice`() {
    val fileA =
      Sha256Engine.HashResult(
        metadata = Sha256Engine.FileMetadata("release.apk", 2048L, "application/vnd.android", 1700000000000L),
        sha256Hex = "a".repeat(64),
        elapsedMillis = 5L,
      )
    val fileB =
      Sha256Engine.HashResult(
        metadata = Sha256Engine.FileMetadata("mirror.apk", 2048L, "application/vnd.android", 1700000000000L),
        sha256Hex = "a".repeat(64),
        elapsedMillis = 6L,
      )

    val singleReport = ReportGenerator.buildSingleHashReport(fileA)
    assertTrue(singleReport.contains("FileShield – File Integrity Report"))
    assertTrue(singleReport.contains("release.apk"))
    assertTrue(singleReport.contains("a".repeat(64)))
    assertTrue(singleReport.contains("does not evaluate or guarantee that a file is safe"))

    val compareReport = ReportGenerator.buildComparisonReport(fileA, fileB, isMatch = true)
    assertTrue(compareReport.contains("MATCH – Both files have identical contents."))
    assertTrue(compareReport.contains("release.apk"))
    assertTrue(compareReport.contains("mirror.apk"))

    val verifyReport =
      ReportGenerator.buildVerificationReport(fileA, "b".repeat(64), isVerified = false)
    assertTrue(verifyReport.contains("HASH MISMATCH"))
    assertTrue(verifyReport.contains("b".repeat(64)))
  }
}
