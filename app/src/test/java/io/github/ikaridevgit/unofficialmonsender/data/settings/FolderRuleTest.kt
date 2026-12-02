package io.github.ikaridevgit.unofficialmonsender.data.settings

import io.github.ikaridevgit.unofficialmonsender.data.monloader.EnqueueOptions
import io.github.ikaridevgit.unofficialmonsender.data.monloader.SendOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FolderRuleTest {
    private val settings = AppSettings(
        appFolders = mapOf("com.discord" to Destination(folder = "discord")),
        siteFolders = mapOf(
            "pixiv.net" to Destination(folder = "pixiv"),
            "i.pximg.pixiv.net" to Destination(gallery = "art", folder = "pixiv/raw"),
        ),
    )

    @Test
    fun siteRuleWinsOverAppRule() {
        val rule = settings.folderRule("pixiv.net", "com.discord")
        assertEquals(DestinationRule.Kind.SITE, rule?.kind)
        assertEquals("pixiv", rule?.destination?.folder)
    }

    @Test
    fun mostSpecificSiteRuleWins() {
        assertEquals("pixiv/raw", settings.folderRule("i.pximg.pixiv.net", null)?.destination?.folder)
        assertEquals("pixiv", settings.folderRule("www2.pixiv.net", null)?.destination?.folder)
    }

    @Test
    fun appRuleAppliesWithoutSiteRule() {
        assertEquals("discord", settings.folderRule("x.com", "com.discord")?.destination?.folder)
        assertNull(settings.folderRule("x.com", "org.other"))
        assertNull(settings.folderRule("notpixiv.net", null))
    }

    @Test
    fun defaultsSendNoOptions() {
        assertNull(SendOptions().toEnqueue())
        assertEquals(
            EnqueueOptions(folder = "a/b", maxItems = 5, tags = listOf("cat")),
            SendOptions(Destination(folder = " /a//b/ "), listOf("cat"), 5).toEnqueue(),
        )
    }
}
