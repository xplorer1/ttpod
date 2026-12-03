package org.ttpod.recreation.domain

/** A conservative fallback for files whose embedded tags were never set. */
object TrackNames {
    data class Name(val title: String, val artist: String)

    fun resolve(tagTitle: String?, tagArtist: String?, filename: String): Name {
        val stem = filename.substringBeforeLast('.', filename).replace('_', ' ').trim()
            .replace(Regex("^\\d{1,3}\\s*[-.]\\s*"), "")
        val artist = tagArtist?.trim().orEmpty()
        val title = tagTitle?.trim().orEmpty()
        val missingArtist = artist.isBlank() || artist.equals("<unknown>", true) || artist.equals("Unknown artist", true)
        if (missingArtist) for (candidate in listOf(stem, title.replace('_', ' ')).distinct()) {
            val parts = Regex("^(.{2,80}?)\\s+(?:-|\\u2013|\\u2014)\\s+(.{2,160})$").matchEntire(candidate)
            if (parts != null) {
                val inferredArtist = clean(parts.groupValues[1])
                val inferredTitle = clean(parts.groupValues[2].replace(Regex("^\\d{1,3}\\s*[-.]\\s*"), ""))
                if (inferredArtist.isNotBlank() && inferredTitle.isNotBlank() && !inferredArtist.startsWith("AUD-", true))
                    return Name(inferredTitle, inferredArtist)
            }
        }
        return Name(clean(title.ifBlank { stem }).ifBlank { "Untitled" }, if (missingArtist) "Unknown artist" else artist)
    }

    private fun clean(value: String): String = value
        .replace(Regex("(?i)\\s*[\\[(](?:official\\s+(?:music\\s+)?video|official\\s+audio|audio|lyric\\s+video|lyrics|256k|320k|hd)[^\\])]*[\\])]"), "")
        .replace(Regex("\\s+"), " ").trim(' ', '-', '\u2013', '\u2014')
}
