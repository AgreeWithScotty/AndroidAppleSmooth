package com.agreewithscotty.applesmooth.data

data class Artwork(
    val template: String,
    val width: Int,
    val height: Int,
)

data class TitleCard(
    val id: String,
    val title: String,
    val type: String,
    val poster: Artwork?,
    val keyArt: Artwork?,
    val logo: Artwork?,
    val year: String?,
    val rating: String?,
    val genres: String?,
    val seasonCount: Int? = null,
) {
    val metadataLine: String
        get() = listOfNotNull(
            type.ifBlank { null },
            year,
            seasonCount?.let { if (it == 1) "1 season" else "$it seasons" },
            rating,
            genres,
        ).joinToString("  ·  ")
}

data class Shelf(
    val id: String,
    val title: String,
    val items: List<TitleCard>,
    val nextToken: String?,
)

data class RoomRef(
    val id: String,
    val title: String,
    val art: Artwork?,
)

data class Season(
    val id: String,
    val title: String,
    val seasonNumber: Int,
)

data class Episode(
    val id: String,
    val title: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val durationLabel: String?,
    val still: Artwork?,
    val synopsis: String?,
)

data class ShowDetail(
    val card: TitleCard,
    val synopsis: String,
    val seasons: List<Season>,
    val trailerUrl: String?,
)

data class MovieDetail(
    val card: TitleCard,
    val synopsis: String,
    val trailerUrl: String?,
    val durationLabel: String?,
)

data class PlaybackRequest(
    val id: String,
    val title: String,
    val streamUrl: String?,
    val licenseUrl: String?,
    val resumeMs: Long = 0L,
    val entitlementNote: String?,
)

object SessionGate {
    fun startOnHome(hasSession: Boolean): Boolean = hasSession
}

object ArtworkUrl {
    fun resolve(template: String, width: Int, height: Int, format: String = "jpg"): String {
        return template
            .replace("{w}", width.toString())
            .replace("{h}", height.toString())
            .replace("{f}", format)
            .replace("{c}", "sr")
    }
}

object Paging {
    fun nearEnd(index: Int, size: Int, threshold: Int = 4): Boolean {
        if (size <= 0) return false
        return index >= (size - threshold).coerceAtLeast(0)
    }

    fun episodeToken(skip: Int, take: Int): String = "$skip:$take"
}
