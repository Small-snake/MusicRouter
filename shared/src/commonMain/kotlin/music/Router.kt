package music

data class Link(val provider: String, val url: String)
data class Provider(val id: String, val label: String, val pattern: Regex)

class Registry(val providers: List<Provider>) {
    init { require(providers.distinctBy { it.id }.size == providers.size) }
    fun parse(text: String): List<Link> = text.take(8192).split(Regex("\\s+"))
        .mapNotNull { raw ->
            val url = raw.trim('(', ')', '，', '。', '《', '》', ',', '【', '】')
            providers.firstNotNullOfOrNull { p ->
                p.pattern.matchEntire(url)?.let { Link(p.id, it.groupValues[1]) }
            }
        }.distinct()

    fun choose(links: List<Link>, preferred: String, available: (String) -> Boolean): Link? =
        links.firstOrNull { it.provider == preferred && available(it.provider) }
            ?: links.firstOrNull { available(it.provider) }

    fun name(id: String) = providers.firstOrNull { it.id == id }?.label ?: id
}

private fun provider(id: String, label: String, path: String) =
    Provider(id, label, Regex("(https://$path)(?:[?&][a-zA-Z0-9_.%=&+~-]*)?"))

val Router = Registry(listOf(
    provider("qq", "QQ 音乐", """(?:y\.qq\.com/n/ryqq/songDetail/|i2\.y\.qq\.com/a/song/)[A-Za-z0-9]+"""),
    provider("netease", "网易云音乐", """(?:y\.)?music\.163\.com/(?:#/|m/)?song\?id=[0-9]+"""),
    provider("spotify", "Spotify", """open\.spotify\.com/(?:intl-[a-z]+/)?track/[a-zA-Z0-9]{22}"""),
    provider("apple", "Apple Music", """music\.apple\.com/[a-z]{2}/(?:album/[^/?#]+/[0-9]+\?i=[0-9]+|song/[^/?#]+/[0-9]+)"""),
    provider("youtube", "YouTube Music", """music\.youtube\.com/watch\?v=[a-zA-Z0-9_-]{11}""")
))
