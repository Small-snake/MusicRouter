package music

import kotlin.test.*

class RouterTest {
    private val qq = "https://y.qq.com/n/ryqq/songDetail/AB12"
    private val net = "https://music.163.com/#/song?id=123"

    @Test fun rejectLookalikes() {
        listOf("https://evil.y.qq.com/n/ryqq/songDetail/AB12", qq.replace(".com/", ".com@evil.org/"),
            "https://open.spotify.com/album/123", "https://music.youtube.com/watch?v=bad",
            "https://music.163.com/song?id=abc").forEach { assertTrue(Router.parse(it).isEmpty()) }
    }

    @Test fun chooseInstalledOrFallback() {
        val links = Router.parse("分享 $qq $net $qq")
        assertEquals(2, links.size)
        assertEquals("netease", Router.choose(links, "netease") { true }?.provider)
        assertEquals("qq", Router.choose(links, "netease") { it == "qq" }?.provider)
        assertNull(Router.choose(links, "qq") { false })
    }

    @Test fun otherProviders() {
        val links = Router.parse("https://open.spotify.com/track/4uLU6hMCjMI75M1A2tKUQC?si=a https://music.apple.com/us/album/song/123?i=456 https://music.youtube.com/watch?v=abcdefghijk")
        assertEquals(listOf("spotify","apple","youtube"), links.map { it.provider })
        assertFalse(links.first().url.contains("si="))
    }
}
