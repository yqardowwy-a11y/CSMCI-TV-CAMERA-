package com.csmci.tvcamera

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import java.io.File

object VideoConcatHelper {

    @OptIn(UnstableApi::class)
    fun mergeWithGenerics(
        context: Context,
        recordedFile: File,
        onComplete: (Boolean, String) -> Unit
    ) {
        val introUri = Uri.parse("android.resource://${context.packageName}/${R.raw.generique_debut}")
        val outroUri = Uri.parse("android.resource://${context.packageName}/${R.raw.generique_fin}")
        val mainUri = Uri.fromFile(recordedFile)

        val introItem = EditedMediaItem.Builder(MediaItem.fromUri(introUri)).build()
        val mainItem = EditedMediaItem.Builder(MediaItem.fromUri(mainUri)).build()
        val outroItem = EditedMediaItem.Builder(MediaItem.fromUri(outroUri)).build()

        val sequence = EditedMediaItemSequence.withAudioAndVideoFrom(
            listOf(introItem, mainItem, outroItem)
        )
        val composition = Composition.Builder(sequence).build()

        val outputFile = File(
            context.getExternalFilesDir(Environment.DIRECTORY_MOVIES),
            "CSMCI_FINAL_${System.currentTimeMillis()}.mp4"
        )

        val transformer = Transformer.Builder(context)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    saveToGallery(context, outputFile)
                    recordedFile.delete()
                    outputFile.delete()
                    onComplete(true, "Vidéo avec génériques sauvegardée dans la Galerie !")
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException
                ) {
                    saveToGallery(context, recordedFile)
                    recordedFile.delete()
                    onComplete(false, "Vidéo sauvegardée (sans génériques : ${exportException.message}).")
                }
            })
            .build()

        transformer.start(composition, outputFile.absolutePath)
    }

    private fun saveToGallery(context: Context, file: File) {
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, file.name)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/CSMCI_TV")
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
        uri?.let {
            context.contentResolver.openOutputStream(it)?.use { out ->
                file.inputStream().use { input -> input.copyTo(out) }
            }
        }
    }
}
