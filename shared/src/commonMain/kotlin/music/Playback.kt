package music

data class SongRequest(val title: String, val artist: String = "") {
    val query get() = listOf(title.trim(), artist.trim()).filter { it.isNotEmpty() }.joinToString(" ")
}

data class Destination(val id: String, val label: String, val acceptsSearch: Boolean, val link: Link?)

fun Registry.destinations(links: List<Link>, preferred: String, supported: Set<String>): List<Destination> {
    val order = (listOf(preferred) + links.map { it.provider } + providers.map { it.id }).distinct()
    return order.filter { id -> providers.any { it.id == id } }.map { id ->
        Destination(id, name(id), id in supported, links.firstOrNull { it.provider == id })
    }
}
