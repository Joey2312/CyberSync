package com.maxrave.simpmusic.utils

import com.maxrave.common.DB_NAME
import com.maxrave.common.SETTINGS_FILENAME
import com.maxrave.data.io.getHomeFolderPath
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.domain.repository.CommonRepository
import com.maxrave.logger.Logger
import kotlinx.coroutines.flow.first
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * The backup written each time the desktop app quits: the same zip as Settings → Backup (settings +
 * library database), so Settings → Restore and the first-run "Restore my setup" button read it.
 * Kept in Documents, outside the app's own folder, so an uninstall or a wiped profile leaves it.
 */
object DesktopCloseBackup {
    private const val KEEP = 5

    val folder: File get() = File(System.getProperty("user.home"), "Documents/CyberSync Backups")

    suspend fun runIfEnabled(
        dataStoreManager: DataStoreManager,
        commonRepository: CommonRepository,
    ) {
        if (dataStoreManager.getString(IdleShutdown.BACKUP_ON_CLOSE_KEY).first() == DataStoreManager.FALSE) return
        runCatching {
            folder.mkdirs()
            val stamp = SimpleDateFormat("yyyyMMddHHmmss", Locale.US).format(Date())
            val target = File(folder, "CyberSync_$stamp.backup")
            val temp = File(folder, "${target.name}.part")
            commonRepository.databaseDaoCheckpoint()
            ZipOutputStream(temp.outputStream().buffered()).use { zip ->
                File(getHomeFolderPath(listOf(".simpmusic")), "$SETTINGS_FILENAME.preferences_pb")
                    .takeIf { it.exists() }
                    ?.let { settings ->
                        zip.putNextEntry(ZipEntry("$SETTINGS_FILENAME.preferences_pb"))
                        settings.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                zip.putNextEntry(ZipEntry(DB_NAME))
                File(checkNotNull(commonRepository.getDatabasePath()) { "no database path" }).inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
            // Renamed only once complete, so a quit cut short never leaves a half backup looking whole.
            check(temp.renameTo(target)) { "could not rename ${temp.name}" }
            folder
                .listFiles { f -> f.name.startsWith("CyberSync_") && f.name.endsWith(".backup") }
                ?.sortedByDescending { it.name }
                ?.drop(KEEP)
                ?.forEach { it.delete() }
            Logger.i("CloseBackup", "Backup written to ${target.path}")
        }.onFailure { Logger.e("CloseBackup", "Backup on close failed", it) }
    }
}
