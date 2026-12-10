package com.pass.hype.presentation.cards

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Launches the Google Play services Document Scanner to capture a cropped,
 * deskewed photo of a card (front + optional back) and saves it to private
 * storage. No text recognition is done; card details are entered manually.
 *
 * Results are returned via setResult(RESULT_OK) with the EXTRA_* constants below.
 */
class CardScanActivity : ComponentActivity() {

    private lateinit var scannerLauncher: androidx.activity.result.ActivityResultLauncher<IntentSenderRequest>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        scannerLauncher = registerForActivityResult(
            ActivityResultContracts.StartIntentSenderForResult()
        ) { result ->
            if (result.resultCode == RESULT_OK) {
                val pages = GmsDocumentScanningResult
                    .fromActivityResultIntent(result.data)
                    ?.pages
                if (pages.isNullOrEmpty()) {
                    cancelAndFinish()
                } else {
                    lifecycleScope.launch { savePages(pages) }
                }
            } else {
                cancelAndFinish()
            }
        }

        if (savedInstanceState == null) launchScanner()
    }

    // ── Scanner ──────────────────────────────────────────────────────────────

    private fun launchScanner() {
        val options = GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(true)
            .setPageLimit(2)                                          // front + back
            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)  // perspective + enhancement
            .build()

        GmsDocumentScanning.getClient(options)
            .getStartScanIntent(this)
            .addOnSuccessListener { intentSender ->
                scannerLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
            }
            .addOnFailureListener {
                Toast.makeText(this, "Scanner unavailable. Use the Camera button instead.", Toast.LENGTH_LONG).show()
                cancelAndFinish()
            }
    }

    // ── Saving ───────────────────────────────────────────────────────────────

    private suspend fun savePages(pages: List<GmsDocumentScanningResult.Page>) {
        val frontPath = withContext(Dispatchers.IO) { copyToStorage(pages[0].imageUri, "front") }
        val backPath = pages.getOrNull(1)?.let { page ->
            withContext(Dispatchers.IO) { copyToStorage(page.imageUri, "back") }
        }

        setResult(RESULT_OK, Intent().apply {
            frontPath?.let { putExtra(EXTRA_FRONT_IMAGE_PATH, it) }
            backPath?.let { putExtra(EXTRA_BACK_IMAGE_PATH, it) }
        })
        finish()
    }

    private fun copyToStorage(uri: Uri, side: String): String? = try {
        val dir  = File(filesDir, "card_photos").also { it.mkdirs() }
        val dest = File(dir, "${side}_${System.currentTimeMillis()}.jpg")
        contentResolver.openInputStream(uri)?.use { src ->
            dest.outputStream().use { dst -> src.copyTo(dst) }
        }
        dest.absolutePath
    } catch (_: Exception) { null }

    private fun cancelAndFinish() {
        setResult(RESULT_CANCELED)
        finish()
    }

    companion object {
        const val EXTRA_FRONT_IMAGE_PATH = "scanned_front_image_path"
        const val EXTRA_BACK_IMAGE_PATH  = "scanned_back_image_path"
    }
}
