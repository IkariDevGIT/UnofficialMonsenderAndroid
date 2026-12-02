package io.github.ikaridevgit.unofficialmonsender.data.monloader

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Health(
    val app: String? = null,
    val status: String? = null,
    val version: String? = null,
    @SerialName("gallerydl_version") val galleryDlVersion: String? = null,
    val api: Int = 0,
)

@Serializable
data class ApiError(
    val error: String? = null,
    val code: String? = null,
)

@Serializable
data class Site(
    val category: String = "",
    val subcategory: String = "",
    val name: String? = null,
    val example: String = "",
    val hosts: List<String> = emptyList(),
)

@Serializable
data class SitesResponse(
    val total: Int = 0,
    val sites: List<Site> = emptyList(),
)

@Serializable
data class PairOffer(
    val app: String,
    @SerialName("requested_scopes") val requestedScopes: List<String>,
)

@Serializable
data class PairAccepted(
    @SerialName("request_id") val requestId: String = "",
    val status: String = "",
)

@Serializable
data class PairStatus(
    val status: String = "",
    val token: String? = null,
)

@Serializable
data class EnqueueRequest(val url: String, val options: EnqueueOptions? = null)

/** Only what was chosen is sent; anything left out is decided by MonLoader. */
@Serializable
data class EnqueueOptions(
    val gallery: String? = null,
    val folder: String? = null,
    @SerialName("max_items") val maxItems: Int? = null,
    val tags: List<String>? = null,
)

@Serializable
data class Gallery(
    val name: String = "",
    val images: Int = 0,
    val active: Boolean = false,
)

@Serializable
data class GalleriesResponse(val galleries: List<Gallery> = emptyList())

/** One folder of a listing; [images] includes its subfolders', and [folders] is 0 for a leaf. */
@Serializable
data class Folder(
    val path: String = "",
    val name: String = "",
    val images: Int = 0,
    val folders: Int = 0,
)

@Serializable
data class FolderPage(
    val page: Int = 1,
    val limit: Int = 0,
    val total: Int = 0,
    val results: List<Folder> = emptyList(),
)

@Serializable
data class FolderSearch(val results: List<Folder> = emptyList())

@Serializable
data class SiteDefault(val name: String = "", val gallery: String = "", val folder: String = "")

/** Where a send lands when it names no gallery or folder: the site's own, else these. */
@Serializable
data class Defaults(
    val gallery: String = "",
    val folder: String = "",
    val sites: List<SiteDefault> = emptyList(),
)

@Serializable
data class JobAccepted(@SerialName("job_id") val jobId: Long = 0)

@Serializable
data class JobRef(val id: Long = 0)

@Serializable
data class JobSummary(
    val created: Int = 0,
    val duplicate: Int = 0,
    val skipped: Int = 0,
    val failed: Int = 0,
)

@Serializable
data class Job(
    val id: Long = 0,
    val status: String = "",
    val summary: JobSummary? = null,
    val error: String? = null,
)
