package top.apricityx.workshop

private const val BAIDU_REFERENCE_LIMIT = 500
private const val BAIDU_REFERENCE_NAME_LIMIT = 80
private val BAIDU_REFERENCE_WHITESPACE = Regex("\\s+")

internal fun buildBaiduModDescriptionReference(
    modTitle: String,
    gameTitle: String,
): String =
    buildString {
        append("Переведите текст как описание мода из Steam Workshop.")

        normalizeBaiduReferenceValue(modTitle).takeIf(String::isNotEmpty)?.let { normalizedModTitle ->
            append("Название мода: ")
            append(normalizedModTitle)
            append('。')
        }

        normalizeBaiduReferenceValue(gameTitle).takeIf(String::isNotEmpty)?.let { normalizedGameTitle ->
            append("Игра: ")
            append(normalizedGameTitle)
            append('。')
        }

        append(
            "Учитывайте контекст игры и мода, переводите естественно и точно. Сохраняйте названия игр и модов, термины, имена персонажей, предметов и навыков, номера версий, пути к файлам, код, ссылки и исходное форматирование. Не добавляйте сведения, отсутствующие в оригинале.",
        )
    }.take(BAIDU_REFERENCE_LIMIT)

private fun normalizeBaiduReferenceValue(value: String): String =
    value.trim()
        .replace(BAIDU_REFERENCE_WHITESPACE, " ")
        .take(BAIDU_REFERENCE_NAME_LIMIT)
