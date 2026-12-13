package top.apricityx.workshop

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DownloadFailureMessageFormatterTest {
    @Test
    fun steamCdn401_withoutBoundAccount_usesGenericLoginHint() {
        val message = formatDownloadFailureMessage(
            rawMessage = "Steam CDN request failed: 401",
            gameTitle = "Slay the Spire",
            hasBoundAccount = false,
            ownershipStatus = SteamAppOwnershipStatus.Unknown,
        )

        assertThat(message).isEqualTo("Steam CDN вернул ошибку 401. Возможно, для загрузки необходимо войти в Steam-аккаунт, купивший эту игру.")
    }

    @Test
    fun steamCdn401_forNotOwnedGame_mentionsMissingOwnership() {
        val message = formatDownloadFailureMessage(
            rawMessage = "Steam CDN request exhausted retries: Steam CDN request failed: 401",
            gameTitle = "Wallpaper Engine",
            hasBoundAccount = true,
            ownershipStatus = SteamAppOwnershipStatus.NotOwned,
        )

        assertThat(message).isEqualTo(
            "Steam CDN вернул ошибку 401. Не удалось подтвердить, что привязанный аккаунт владеет игрой «Wallpaper Engine». Возможно, для загрузки нужен аккаунт, купивший игру.",
        )
    }

    @Test
    fun non401Failure_keepsOriginalMessage() {
        val message = formatDownloadFailureMessage(
            rawMessage = "Failed to download chunk deadbeef",
            gameTitle = "Wallpaper Engine",
            hasBoundAccount = true,
            ownershipStatus = SteamAppOwnershipStatus.NotOwned,
        )

        assertThat(message).isEqualTo("Failed to download chunk deadbeef")
    }
}
