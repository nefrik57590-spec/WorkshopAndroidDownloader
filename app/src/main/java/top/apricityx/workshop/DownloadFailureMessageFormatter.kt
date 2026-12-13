package top.apricityx.workshop

private const val STEAM_CDN_UNAUTHORIZED_MESSAGE = "Steam CDN request failed: 401"

internal fun formatDownloadFailureMessage(
    rawMessage: String,
    gameTitle: String,
    hasBoundAccount: Boolean,
    ownershipStatus: SteamAppOwnershipStatus,
): String {
    val normalizedMessage = rawMessage.trim().ifBlank { "Ошибка загрузки." }
    if (!normalizedMessage.contains(STEAM_CDN_UNAUTHORIZED_MESSAGE)) {
        return normalizedMessage
    }

    if (!hasBoundAccount) {
        return "Steam CDN вернул ошибку 401. Возможно, для загрузки необходимо войти в Steam-аккаунт, купивший эту игру."
    }

    return when (ownershipStatus) {
        SteamAppOwnershipStatus.NotOwned -> {
            val resolvedGameTitle = gameTitle.ifBlank { "эта игра" }
            "Steam CDN вернул ошибку 401. Не удалось подтвердить, что привязанный аккаунт владеет игрой «$resolvedGameTitle». Возможно, для загрузки нужен аккаунт, купивший игру."
        }

        SteamAppOwnershipStatus.Owned -> normalizedMessage
        SteamAppOwnershipStatus.Unknown -> "Steam CDN вернул ошибку 401. Возможно, для загрузки необходимо войти в Steam-аккаунт, купивший эту игру."
    }
}
