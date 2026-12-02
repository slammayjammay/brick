package io.scottmckenzie.brick.userfiles

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import io.scottmckenzie.brick.localization.DisplayText
import io.scottmckenzie.brick.localization.Strings
import java.io.ByteArrayOutputStream
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object UserFilesAndroid : UserFiles {
    @Composable
    override fun rememberOpenPicker(onPick: (PickedFile) -> Unit): () -> Unit {
        val context = LocalContext.current
        val launcher = rememberLauncherForActivityResult(
            ActivityResultContracts.GetContent(),
        ) { uri: Uri? ->
            if (uri != null) onPick(PickedFileAndroid(context, uri))
        }
        return { launcher.launch("*/*") }
    }

    @Composable
    override fun rememberSavePicker(onPick: (PickedSaveLocation) -> Unit): (String) -> Unit {
        val context = LocalContext.current
        val launcher = rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/octet-stream"),
        ) { uri: Uri? ->
            if (uri != null) onPick(PickedSaveLocationAndroid(context, uri))
        }
        return { name -> launcher.launch(name) }
    }
}

private class PickedFileAndroid(private val context: Context, private val uri: Uri) : PickedFile {
    override suspend fun read(maxBytes: Int): FileReadResultType = withContext(Dispatchers.IO) {
        try {
            val displayName = context.contentResolver.query(
                uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
            )?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                cursor.getString(cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME))
            }
            val input = context.contentResolver.openInputStream(uri)
                ?: return@withContext FileReadResultType.Failed(DisplayText.Resource(Strings.user_files_read_failed))
            // read in bounded chunks rather than trusting the
            // content provider's reported size (some providers omit
            // it, which would otherwise let an oversized file
            // through uncapped).
            input.use {
                val buffer = ByteArray(8192)
                val out = ByteArrayOutputStream()
                var total = 0
                while (true) {
                    val read = it.read(buffer)
                    if (read == -1) break
                    total += read
                    if (total > maxBytes) return@withContext FileReadResultType.TooLarge(maxBytes)
                    out.write(buffer, 0, read)
                }
                FileReadResultType.Read(PickedText(displayName, out.toString(Charsets.UTF_8.name())))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FileReadResultType.Failed(
                DisplayText.Resource(Strings.user_files_read_error, listOf(DisplayText.Plain(e.message ?: e.toString()))),
            )
        }
    }
}

private class PickedSaveLocationAndroid(private val context: Context, private val uri: Uri) : PickedSaveLocation {
    override suspend fun write(text: String): FileWriteResultType = withContext(Dispatchers.IO) {
        try {
            val output = context.contentResolver.openOutputStream(uri)
                ?: return@withContext FileWriteResultType.Failed(DisplayText.Resource(Strings.user_files_open_destination_failed))
            output.use { it.write(text.toByteArray()) }
            FileWriteResultType.Written
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FileWriteResultType.Failed(
                DisplayText.Resource(Strings.user_files_write_error, listOf(DisplayText.Plain(e.message ?: e.toString()))),
            )
        }
    }
}
