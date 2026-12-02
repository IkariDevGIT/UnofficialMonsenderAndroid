package io.github.ikaridevgit.unofficialmonsender.data.monloader

import io.github.ikaridevgit.unofficialmonsender.data.settings.Destination

/** What a send asks of MonLoader beyond the link. The defaults leave every choice to MonLoader. */
data class SendOptions(
    val destination: Destination = Destination(),
    val tags: List<String> = emptyList(),
    /** Most posts a search fetches; 0 keeps MonLoader's limit. */
    val maxItems: Int = 0,
) {
    fun toEnqueue(): EnqueueOptions? {
        val d = destination.cleaned()
        val options = EnqueueOptions(
            gallery = d.gallery.ifEmpty { null },
            folder = d.folder.ifEmpty { null },
            maxItems = maxItems.takeIf { it > 0 },
            tags = tags.takeIf { it.isNotEmpty() },
        )
        return options.takeIf { it != EnqueueOptions() }
    }

    companion object {
        /** MonLoader takes at most this many extra tags. */
        const val MAX_TAGS = 64
    }
}
