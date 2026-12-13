package top.apricityx.workshop

enum class WorkshopBrowseSortOption(
    val browseSortValue: String,
    val actualSortValue: String,
    val supportsTimeWindow: Boolean,
) {
    MostPopular(
        browseSortValue = "trend",
        actualSortValue = "trend",
        supportsTimeWindow = true,
    ),
    MostRecent(
        browseSortValue = "mostrecent",
        actualSortValue = "mostrecent",
        supportsTimeWindow = false,
    ),
    LastUpdated(
        browseSortValue = "lastupdated",
        actualSortValue = "lastupdated",
        supportsTimeWindow = false,
    ),
    MostSubscribed(
        browseSortValue = "totaluniquesubscribers",
        actualSortValue = "totaluniquesubscribers",
        supportsTimeWindow = false,
    ),
}

enum class WorkshopBrowseTimeWindow(
    val daysValue: Int,
) {
    Today(1),
    OneWeek(7),
    ThirtyDays(30),
    ThreeMonths(90),
    SixMonths(180),
    OneYear(365),
    AllTime(-1),
}

fun WorkshopBrowseSortOption.displayName(): String =
    when (this) {
        WorkshopBrowseSortOption.MostPopular -> "Популярные"
        WorkshopBrowseSortOption.MostRecent -> "Недавно опубликованные"
        WorkshopBrowseSortOption.LastUpdated -> "Недавно обновлённые"
        WorkshopBrowseSortOption.MostSubscribed -> "Больше всего подписок"
    }

fun WorkshopBrowseTimeWindow.displayName(): String =
    when (this) {
        WorkshopBrowseTimeWindow.Today -> "Сегодня"
        WorkshopBrowseTimeWindow.OneWeek -> "За неделю"
        WorkshopBrowseTimeWindow.ThirtyDays -> "За 30 дней"
        WorkshopBrowseTimeWindow.ThreeMonths -> "За 3 месяца"
        WorkshopBrowseTimeWindow.SixMonths -> "За 6 месяцев"
        WorkshopBrowseTimeWindow.OneYear -> "За год"
        WorkshopBrowseTimeWindow.AllTime -> "За всё время"
    }
