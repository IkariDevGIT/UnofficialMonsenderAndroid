package io.github.ikaridevgit.unofficialmonsender.data.settings

import kotlinx.serialization.Serializable

/** A monbooru gallery and a folder in it. Either may be empty, leaving that choice to MonLoader. */
@Serializable
data class Destination(val gallery: String = "", val folder: String = "") {
    val isDefault: Boolean get() = gallery.isEmpty() && folder.isEmpty()

    /** As MonLoader's folder fields write it: no leading or trailing slashes. */
    fun cleaned() = Destination(gallery.trim(), cleanFolder(folder))

    companion object {
        fun cleanFolder(folder: String) = folder.trim().trim('/').replace(Regex("/{2,}"), "/")
    }
}

/** Where a link's destination came from when one of the user's folder rules chose it. */
data class DestinationRule(val destination: Destination, val kind: Kind, val key: String) {
    enum class Kind { SITE, APP }
}
