package com.ntmreader.international

import kotlinx.serialization.json.*

/**
 * OPDS 2.0 (JSON) feeds mapped onto the same [Opds.Feed] model as OPDS 1, so the catalog screen treats both alike.
 * Groups become navigation entries pointing at their "self" link; their own navigation items are listed directly.
 */
internal object Opds2 {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun parse(text: String, source: String): Opds.Feed {
        val root = runCatching { json.parseToJsonElement(text).jsonObject }.getOrElse { fail(R.string.not_opds) }
        ensure("metadata" in root || "publications" in root || "navigation" in root || "groups" in root, R.string.not_opds)
        val title = root.obj("metadata")?.string("title").orEmpty()
        val links = links(root.array("links"), source)
        val entries = mutableListOf<Opds.Entry>()
        root.array("navigation").forEach { navigation(it, source)?.let(entries::add) }
        root.array("publications").forEach { publication(it, source)?.let(entries::add) }
        for (group in root.array("groups")) {
            val node = group as? JsonObject ?: continue
            node.array("navigation").forEach { navigation(it, source)?.let(entries::add) }
            val self = links(node.array("links"), source).firstOrNull { it.rel == "self" } ?: continue
            val name = node.obj("metadata")?.string("title").orEmpty().ifBlank { self.url }
            entries += Opds.Entry(self.url, name, emptyList(), "", "", listOf(Opds.Link(self.url, "subsection", "application/opds+json")))
        }
        return Opds.Feed(title, entries.distinctBy { it.id }, links)
    }

    private fun navigation(element: JsonElement, source: String): Opds.Entry? {
        val node = element as? JsonObject ?: return null
        val url = Opds.resolve(source, node.string("href").orEmpty()) ?: return null
        val type = node.string("type") ?: "application/opds+json"
        return Opds.Entry(url, node.string("title").orEmpty().ifBlank { url }, emptyList(), "", "", listOf(Opds.Link(url, "subsection", type)))
    }

    private fun publication(element: JsonElement, source: String): Opds.Entry? {
        val node = element as? JsonObject ?: return null
        val metadata = node.obj("metadata") ?: return null
        val links = links(node.array("links"), source) + links(node.array("images"), source).map {
            if (it.rel.isBlank()) it.copy(rel = "http://opds-spec.org/image") else it
        }
        val authors = when (val author = metadata["author"]) {
            is JsonArray -> author.mapNotNull(::person)
            null -> emptyList()
            else -> listOfNotNull(person(author))
        }
        val language = when (val value = metadata["language"]) {
            is JsonArray -> value.firstOrNull()?.jsonPrimitive?.contentOrNull.orEmpty()
            is JsonPrimitive -> value.contentOrNull.orEmpty()
            else -> ""
        }
        val id = metadata.string("identifier") ?: links.firstOrNull { it.rel == "self" }?.url ?: return null
        return Opds.Entry(id, metadata.string("title").orEmpty(), authors, metadata.string("published")?.take(4).orEmpty(), language, links)
    }

    private fun person(element: JsonElement): Opds.Author? = when (element) {
        is JsonPrimitive -> element.contentOrNull?.let { Opds.Author(it, null) }
        is JsonObject -> element.string("name")?.let { Opds.Author(it, null) }
        else -> null
    }

    /** Links; a templated search link like "search{?query,title}" becomes "search?query={searchTerms}". */
    private fun links(array: List<JsonElement>, source: String) = array.mapNotNull { element ->
        val node = element as? JsonObject ?: return@mapNotNull null
        var href = node.string("href") ?: return@mapNotNull null
        val rel = when (val value = node["rel"]) {
            is JsonArray -> value.firstOrNull()?.jsonPrimitive?.contentOrNull.orEmpty()
            is JsonPrimitive -> value.contentOrNull.orEmpty()
            else -> ""
        }
        if (node["templated"]?.jsonPrimitive?.booleanOrNull == true) {
            val variables = Regex("""\{\?([^}]*)}""").find(href)
            val first = variables?.groupValues?.get(1)?.split(',')?.firstOrNull()?.trim()
            href = if (variables != null && first != null) href.replace(variables.value, "?$first=%7BsearchTerms%7D") else href
        }
        val url = Opds.resolve(source, href)?.replace("%7BsearchTerms%7D", "{searchTerms}") ?: return@mapNotNull null
        Opds.Link(url, rel, node.string("type").orEmpty())
    }

    private fun JsonObject.obj(key: String) = this[key] as? JsonObject
    private fun JsonObject.array(key: String): List<JsonElement> = (this[key] as? JsonArray).orEmpty()
    private fun JsonObject.string(key: String) = (this[key] as? JsonPrimitive)?.contentOrNull
}
