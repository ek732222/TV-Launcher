package com.tanix.tizenlauncher

import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import androidx.tvprovider.media.tv.PreviewProgram
import androidx.tvprovider.media.tv.TvContractCompat

data class PreviewItem(
    val title: String,
    val packageName: String
)

object TvChannelsRepository {

    fun getPreviewProgramsForPackage(context: Context, targetPackage: String): List<String> {
        val resolver: ContentResolver = context.contentResolver
        val result = mutableListOf<String>()

        val channelsUri = TvContractCompat.Channels.CONTENT_URI
        val channelProjection = arrayOf(
            TvContractCompat.Channels._ID,
            TvContractCompat.Channels.COLUMN_PACKAGE_NAME
        )

        var channelCursor: Cursor? = null
        try {
            val selection = "${TvContractCompat.Channels.COLUMN_PACKAGE_NAME} = ?"
            channelCursor = resolver.query(channelsUri, channelProjection, selection, arrayOf(targetPackage), null)
            channelCursor?.let { c ->
                val idIndex = c.getColumnIndex(TvContractCompat.Channels._ID)
                while (c.moveToNext() && result.size < 6) {
                    val channelId = c.getLong(idIndex)
                    result.addAll(getProgramsForChannel(resolver, channelId))
                }
            }
        } catch (e: Exception) {
            // Провайдер может быть не реализован на кастомной прошивке
        } finally {
            channelCursor?.close()
        }

        return result
    }

    private fun getProgramsForChannel(resolver: ContentResolver, channelId: Long): List<String> {
        val programsUri = TvContractCompat.PreviewPrograms.CONTENT_URI
        val list = mutableListOf<String>()
        var cursor: Cursor? = null
        try {
            cursor = resolver.query(programsUri, null, null, null, null)
            cursor?.let { c ->
                while (c.moveToNext() && list.size < 6) {
                    val program = PreviewProgram.fromCursor(c)
                    if (program.channelId == channelId && !program.title.isNullOrBlank()) {
                        list.add(program.title!!)
                    }
                }
            }
        } catch (e: Exception) {
        } finally {
            cursor?.close()
        }
        return list
    }
}
