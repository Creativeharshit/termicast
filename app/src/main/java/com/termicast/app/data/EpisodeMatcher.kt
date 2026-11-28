package com.termicast.app.data

import java.util.Locale

object EpisodeMatcher {
    data class Episode(val season: Int, val episode: Int)

    private val seasonEpisode = Regex("(?i)S(\\d{1,2})[ ._-]?E(\\d{1,3})")
    private val xEpisode = Regex("(?i)(\\d{1,2})x(\\d{1,3})")

    fun parse(title: String): Episode? {
        seasonEpisode.find(title)?.let { match ->
            val season = match.groupValues[1].toIntOrNull() ?: return@let
            val episode = match.groupValues[2].toIntOrNull() ?: return@let
            return Episode(season, episode)
        }
        xEpisode.find(title)?.let { match ->
            val season = match.groupValues[1].toIntOrNull() ?: return@let
            val episode = match.groupValues[2].toIntOrNull() ?: return@let
            return Episode(season, episode)
        }
        return null
    }

    fun seriesKey(title: String): String {
        var value = title.substringBeforeLast('.', title)
        value = seasonEpisode.replace(value, " ")
        value = xEpisode.replace(value, " ")
        value = value.replace(Regex("(?i)\\b(part|episode|ep)\\b"), " ")
        value = value.replace(Regex("[\\[\\](){}._-]+"), " ")
        return value.trim().lowercase(Locale.ROOT)
    }

    fun findNext(
        current: TermiMedia,
        all: List<TermiMedia>,
        includeLaterSeasons: Boolean = true
    ): TermiMedia? {
        val episode = parse(current.title) ?: return null
        val key = seriesKey(current.title)
        if (key.isBlank()) return null

        val candidates = all.filter { media ->
            media.isVideo && media.uri != current.uri && seriesKey(media.title) == key
        }

        candidates.firstOrNull { media ->
            val candidate = parse(media.title) ?: return@firstOrNull false
            candidate.season == episode.season && candidate.episode == episode.episode + 1
        }?.let { return it }

        if (!includeLaterSeasons) return null

        return candidates
            .mapNotNull { media -> parse(media.title)?.let { parsed -> parsed to media } }
            .filter { (parsed, _) -> parsed.season > episode.season }
            .minWithOrNull(compareBy({ it.first.season }, { it.first.episode }))
            ?.second
    }
}
