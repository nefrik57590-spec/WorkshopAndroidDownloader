package top.apricityx.workshop

import java.text.DecimalFormat
import kotlinx.serialization.Serializable
import top.apricityx.workshop.workshop.DownloadState

@Serializable
enum class DownloadCenterTaskStatus {
    Queued,
    Running,
    Paused,
    Success,
    Failed,
}

@Serializable
data class DownloadCenterProgressSnapshot(
    val writtenBytes: Long = 0L,
    val totalBytes: Long? = null,
    val completedChunks: Int = 0,
    val totalChunks: Int? = null,
    val completedFiles: Int = 0,
    val totalFiles: Int? = null,
    val speedBytesPerSecond: Long? = null,
)

@Serializable
data class DownloadCenterTaskUiState(
    val id: String,
    val appId: UInt,
    val publishedFileId: ULong,
    val gameTitle: String,
    val itemTitle: String,
    val boundAccountId: String? = null,
    val boundAccountName: String = "Без входа",
    val status: DownloadCenterTaskStatus = DownloadCenterTaskStatus.Queued,
    val phase: DownloadState = DownloadState.Idle,
    val logs: List<String> = emptyList(),
    val files: List<ExportedDownloadFile> = emptyList(),
    val progress: DownloadCenterProgressSnapshot = DownloadCenterProgressSnapshot(),
    val errorMessage: String? = null,
    val enqueuedAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = enqueuedAtMillis,
) {
    val title: String
        get() = "$gameTitle / $itemTitle"
}

data class DownloadCenterUiState(
    val tasks: List<DownloadCenterTaskUiState> = emptyList(),
) {
    val displayTasks: List<DownloadCenterTaskUiState>
        get() = tasks.sortedWith(
            compareBy<DownloadCenterTaskUiState> { it.status.sortOrder() }
                .thenByDescending(DownloadCenterTaskUiState::displayOrderTimestamp)
                .thenByDescending(DownloadCenterTaskUiState::enqueuedAtMillis)
                .thenByDescending(DownloadCenterTaskUiState::updatedAtMillis),
        )

    val queuedCount: Int
        get() = tasks.count { it.status == DownloadCenterTaskStatus.Queued }

    val runningCount: Int
        get() = tasks.count { it.status == DownloadCenterTaskStatus.Running }

    val pausedCount: Int
        get() = tasks.count { it.status == DownloadCenterTaskStatus.Paused }

    val finishedCount: Int
        get() = tasks.count { it.status == DownloadCenterTaskStatus.Success || it.status == DownloadCenterTaskStatus.Failed }

    val activeCount: Int
        get() = queuedCount + runningCount

    val activeTasks: List<DownloadCenterTaskUiState>
        get() = displayTasks.filter {
            it.status == DownloadCenterTaskStatus.Running ||
                it.status == DownloadCenterTaskStatus.Queued ||
                it.status == DownloadCenterTaskStatus.Paused
        }

    val historyTasks: List<DownloadCenterTaskUiState>
        get() = displayTasks.filter {
            it.status == DownloadCenterTaskStatus.Success ||
                it.status == DownloadCenterTaskStatus.Failed
        }
}

fun DownloadCenterTaskUiState.canPause(): Boolean =
    status == DownloadCenterTaskStatus.Queued || status == DownloadCenterTaskStatus.Running

fun DownloadCenterTaskUiState.canResume(): Boolean =
    status == DownloadCenterTaskStatus.Paused || status == DownloadCenterTaskStatus.Failed

fun DownloadCenterTaskUiState.resumeActionLabel(): String =
    when (status) {
        DownloadCenterTaskStatus.Failed -> "Повторить загрузку"
        DownloadCenterTaskStatus.Paused -> "Продолжить загрузку"
        else -> "Продолжить загрузку"
    }

fun DownloadCenterTaskUiState.removeActionLabel(): String =
    when (status) {
        DownloadCenterTaskStatus.Queued,
        DownloadCenterTaskStatus.Running,
        DownloadCenterTaskStatus.Paused,
        -> "Отменить задачу"

        DownloadCenterTaskStatus.Success,
        DownloadCenterTaskStatus.Failed,
        -> "Удалить задачу"
    }

fun DownloadCenterTaskUiState.hasDeterminateProgress(): Boolean =
    status == DownloadCenterTaskStatus.Success ||
        progress.totalBytes != null ||
        progress.totalChunks != null ||
        progress.totalFiles != null

fun DownloadCenterTaskUiState.shouldAnimateProgress(): Boolean =
    status == DownloadCenterTaskStatus.Running && !hasDeterminateProgress()

fun DownloadCenterTaskUiState.progressFraction(): Float =
    when (status) {
        DownloadCenterTaskStatus.Queued -> 0f
        DownloadCenterTaskStatus.Success -> 1f
        DownloadCenterTaskStatus.Running,
        DownloadCenterTaskStatus.Paused,
        DownloadCenterTaskStatus.Failed,
        -> progress.fraction ?: 0f
    }

fun DownloadCenterTaskUiState.summaryText(): String =
    when (status) {
        DownloadCenterTaskStatus.Queued -> "В очереди, ожидание загрузки · аккаунт $boundAccountName"
        DownloadCenterTaskStatus.Running -> listOfNotNull(
            phase.displayName(),
            progress.percentText(),
            progress.bytesText(),
            "Аккаунт $boundAccountName",
        ).joinToString(" · ").ifBlank { "Загрузка…" }

        DownloadCenterTaskStatus.Paused -> listOfNotNull(
            "Приостановлено",
            progress.percentText(),
            progress.bytesText(),
            "Аккаунт $boundAccountName",
        ).joinToString(" · ").ifBlank { "Приостановлено, можно продолжить" }
        DownloadCenterTaskStatus.Success -> "Завершено. Файлы доступны в библиотеке модов · аккаунт $boundAccountName"
        DownloadCenterTaskStatus.Failed -> listOfNotNull(errorMessage ?: "Ошибка загрузки. Можно повторить попытку.", "Аккаунт $boundAccountName").joinToString(" · ")
    }

fun DownloadCenterTaskUiState.statusLabel(): String =
    status.displayName()

fun DownloadCenterTaskUiState.phaseLabel(): String =
    phase.displayName()

fun DownloadCenterTaskUiState.progressDetails(): List<String> =
    buildList {
        progress.percentText()?.let { add("Общий прогресс: $it") }
        progress.bytesText()?.let { add("Данные: $it") }
        progress.chunkText()?.let { add("Части: $it") }
        progress.fileText()?.let { add("Файл: $it") }
        progress.speedText()?.let { add("Скорость: $it") }
    }

private val DownloadCenterProgressSnapshot.fraction: Float?
    get() = when {
        totalBytes != null && totalBytes > 0L -> (writtenBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
        totalChunks != null && totalChunks > 0 -> (completedChunks.toFloat() / totalChunks.toFloat()).coerceIn(0f, 1f)
        totalFiles != null && totalFiles > 0 -> (completedFiles.toFloat() / totalFiles.toFloat()).coerceIn(0f, 1f)
        else -> null
    }

private fun DownloadCenterProgressSnapshot.percentText(): String? =
    fraction?.let { value ->
        "${DecimalFormat("0.0").format(value * 100f)}%"
    }

private fun DownloadCenterProgressSnapshot.bytesText(): String? =
    when {
        writtenBytes > 0L && totalBytes != null && totalBytes > 0L ->
            "${formatBinaryFileSize(writtenBytes)} / ${formatBinaryFileSize(totalBytes)}"

        writtenBytes > 0L -> formatBinaryFileSize(writtenBytes)
        totalBytes != null && totalBytes > 0L -> "0 B / ${formatBinaryFileSize(totalBytes)}"
        else -> null
    }

private fun DownloadCenterProgressSnapshot.chunkText(): String? =
    totalChunks?.let { total -> "${completedChunks.coerceAtMost(total)} / $total" }

private fun DownloadCenterProgressSnapshot.fileText(): String? =
    totalFiles?.let { total -> "${completedFiles.coerceAtMost(total)} / $total" }

private fun DownloadCenterProgressSnapshot.speedText(): String? =
    speedBytesPerSecond?.takeIf { it > 0L }?.let { speed ->
        "${formatBinaryFileSize(speed)}/s"
    }

private fun DownloadState.displayName(): String =
    when (this) {
        DownloadState.Idle -> "Ожидает"
        DownloadState.Resolving -> "Обработка метаданных"
        DownloadState.Connecting -> "Подключение к серверу контента"
        DownloadState.Downloading -> "Загрузка…"
        DownloadState.Paused -> "Приостановлено"
        DownloadState.Success -> "Завершено"
        DownloadState.Failed -> "Ошибка"
    }

fun DownloadCenterTaskStatus.displayName(): String =
    when (this) {
        DownloadCenterTaskStatus.Queued -> "В очереди"
        DownloadCenterTaskStatus.Running -> "Загрузка…"
        DownloadCenterTaskStatus.Paused -> "Приостановлено"
        DownloadCenterTaskStatus.Success -> "Завершено"
        DownloadCenterTaskStatus.Failed -> "Ошибка"
    }

private fun DownloadCenterTaskStatus.sortOrder(): Int =
    when (this) {
        DownloadCenterTaskStatus.Running -> 0
        DownloadCenterTaskStatus.Queued -> 1
        DownloadCenterTaskStatus.Paused -> 2
        DownloadCenterTaskStatus.Failed -> 3
        DownloadCenterTaskStatus.Success -> 4
    }

private fun DownloadCenterTaskUiState.displayOrderTimestamp(): Long =
    when (status) {
        DownloadCenterTaskStatus.Running,
        DownloadCenterTaskStatus.Queued,
        DownloadCenterTaskStatus.Paused,
        -> enqueuedAtMillis

        DownloadCenterTaskStatus.Success,
        DownloadCenterTaskStatus.Failed,
        -> updatedAtMillis
    }
