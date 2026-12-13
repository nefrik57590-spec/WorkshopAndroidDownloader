package top.apricityx.workshop

import android.app.Application
import java.io.File
import top.apricityx.workshop.workshop.DownloadedFileInfo

class DownloadCenterTaskFinalizer(
    application: Application,
    private val publicExportManager: WorkshopPublicExportManager = WorkshopPublicExportManager(application),
    private val modLibraryRepository: ModLibraryRepository = ModLibraryRepository(application),
    private val previewImageCache: WorkshopPreviewImageCache = WorkshopPreviewImageCache(application),
) {
    suspend fun finalizeSuccessfulDownload(
        task: DownloadCenterTaskUiState,
        stagingDir: File,
        downloadedFiles: List<DownloadedFileInfo>,
        log: suspend (String) -> Unit,
    ): FinalizedDownloadArtifacts {
        log("Подготовка загруженных файлов. stagingDir=${stagingDir.absolutePath} files=${downloadedFiles.size}")
        val metadata = readWorkshopDownloadMetadata(stagingDir)
        val resolvedItemTitle = metadata?.title?.takeIf(String::isNotBlank) ?: task.itemTitle
        val version = resolveWorkshopModVersion(metadata)
        log("Метаданные обработаны. resolvedItemTitle=$resolvedItemTitle")
        val exportedFiles = publicExportManager.exportDownloadedFiles(
            gameTitle = task.gameTitle,
            itemTitle = resolvedItemTitle,
            versionId = version.versionId,
            stagingDir = stagingDir,
            files = downloadedFiles,
            log = log,
        )
        log("Экспорт завершён. exportedFiles=${exportedFiles.size}")
        val previewImagePath = cachePreviewImage(
            task = task,
            previewImageUrl = metadata?.previewImageUrl,
            log = log,
        )
        log("Кэширование обложки завершено. previewImagePath=${previewImagePath ?: "<none>"}")
        syncModLibrary(
            task = task,
            itemTitle = resolvedItemTitle,
            description = metadata?.description.orEmpty(),
            version = version,
            previewImagePath = previewImagePath,
            previewImageUrl = metadata?.previewImageUrl.orEmpty(),
            exportedFiles = exportedFiles,
            log = log,
        )
        log("Синхронизация библиотеки модов завершена.")
        return FinalizedDownloadArtifacts(
            itemTitle = resolvedItemTitle,
            exportedFiles = exportedFiles,
        )
    }

    private suspend fun cachePreviewImage(
        task: DownloadCenterTaskUiState,
        previewImageUrl: String?,
        log: suspend (String) -> Unit,
    ): String? {
        log("Кэширование обложки мода. previewImageUrl=${previewImageUrl ?: "<none>"}")
        return runCatching {
            previewImageCache.cachePreviewImage(
                appId = task.appId,
                publishedFileId = task.publishedFileId,
                imageUrl = previewImageUrl,
            )
        }.fold(
            onSuccess = { path ->
                log("Обложка мода кэширована. path=${path ?: "<none>"}")
                path
            },
            onFailure = { error ->
            log("Не удалось кэшировать обложку мода: ${error.summary()}")
            null
            },
        )
    }

    private suspend fun syncModLibrary(
        task: DownloadCenterTaskUiState,
        itemTitle: String,
        description: String,
        version: WorkshopModVersion,
        previewImagePath: String?,
        previewImageUrl: String,
        exportedFiles: List<ExportedDownloadFile>,
        log: suspend (String) -> Unit,
    ) {
        log("Синхронизация индекса библиотеки модов. exportedFiles=${exportedFiles.size}")
        val result = runCatching {
            modLibraryRepository.upsertDownloadedMod(
                appId = task.appId,
                publishedFileId = task.publishedFileId,
                gameTitle = task.gameTitle,
                itemTitle = itemTitle,
                description = description,
                previewImagePath = previewImagePath,
                previewImageUrl = previewImageUrl,
                versionId = version.versionId,
                versionUpdatedAtMillis = version.updatedAtMillis,
                files = exportedFiles,
            )
        }
        if (result.isSuccess) {
            log("Индекс библиотеки модов обновлён.")
        } else {
            log("Не удалось обновить индекс библиотеки модов: ${result.exceptionOrNull()?.summary() ?: "Неизвестная ошибка"}")
        }
    }
}

data class FinalizedDownloadArtifacts(
    val itemTitle: String,
    val exportedFiles: List<ExportedDownloadFile>,
)

private fun Throwable.summary(): String =
    message ?: this::class.simpleName ?: "Неизвестная ошибка"
