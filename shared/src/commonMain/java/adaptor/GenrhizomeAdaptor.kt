package com.nixinova.carstfm.shared.adaptor

class GenrhizomeAdaptor(private val fileReader: (path: String) -> String) {
    private val PATH = "lib/Genrhizome/genres.yml"

    private val data = read()

    private fun read(): Map<String, Array<String>> {
        val yamlText = fileReader(PATH)

        val map = mutableMapOf<String, Array<String>>()
        for (line in yamlText.split("\n")) {
            if (!line.startsWith("-")) continue
            val lineParts = line.replace("- ", "").split(":").map { it.trim() }
            val genre = lineParts[0]
            val parents = lineParts[1].replace("[", "").replace("]", "").split(",").map { it.trim() }
            map[genre] = parents.toTypedArray()
        }

        return map
    }

    // Gets all genres that have no subgenres
    fun getFullSubGenres(tags: Array<String>): Array<String> {
        val lcTags = tags.map { it.lowercase() }
        val genreEntries = data.entries.filter { lcTags.contains(it.key.lowercase()) }

        val genres = genreEntries.flatMap { it.value.toList() }.toMutableSet()
        for (parents in data.values) {
            genres.removeAll(parents.toSet())
        }
        return genres.toTypedArray()
    }

    // Gets all tags that are not genres
    fun getNonGenres(tags: Array<String>): Array<String> {
        val genres = data.entries.map { it.key }
        return tags.filter { !genres.contains(it) }.toTypedArray()
    }
}
