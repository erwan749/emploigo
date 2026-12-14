package com.example.emploigo.data.filters

import android.content.Context
import androidx.core.content.edit
import com.example.emploigo.data.model.MapFilters
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Où les filtres de la carte sont gardés entre deux lancements : **sur l'appareil seulement**.
 * Ils ne servent qu'à demander les entreprises correspondantes ; l'API ne les enregistre pas (US #33).
 */
interface FiltersStore {
    /** Les filtres enregistrés ; aucun filtre s'il n'y en a pas ou s'ils sont illisibles. */
    fun read(): MapFilters
    fun save(filters: MapFilters)
}

class PrefsFiltersStore(context: Context) : FiltersStore {
    private val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    override fun read(): MapFilters = decodeFilters(prefs.getString(KEY, null))

    override fun save(filters: MapFilters) = prefs.edit {
        if (filters.isEmpty) remove(KEY) else putString(KEY, encodeFilters(filters))
    }

    companion object {
        const val FILE = "map_filters"
        private const val KEY = "filters"
    }
}

/** Pour les tests : rien n'est écrit sur le disque. */
class MemoryFiltersStore(private var filters: MapFilters = MapFilters()) : FiltersStore {
    override fun read() = filters
    override fun save(filters: MapFilters) { this.filters = filters }
}

@Serializable
private data class StoredFilters(val sectors: List<String> = emptyList(), val jobs: List<String> = emptyList())

private val json = Json { ignoreUnknownKeys = true }

internal fun encodeFilters(filters: MapFilters): String =
    json.encodeToString(StoredFilters.serializer(), StoredFilters(filters.sectors.sorted(), filters.jobs.sorted()))

/**
 * Relit les filtres enregistrés. Si le texte est absent ou abîmé, ou si un secteur n'existe plus,
 * on repart sans ce filtre : l'app continue de fonctionner et affiche toutes les entreprises.
 */
internal fun decodeFilters(text: String?): MapFilters {
    if (text.isNullOrBlank()) return MapFilters()
    val stored = runCatching { json.decodeFromString(StoredFilters.serializer(), text) }.getOrNull() ?: return MapFilters()
    return MapFilters(
        sectors = stored.sectors.filter { it in MapFilters.ALL_SECTORS }.toSet(),
        jobs = stored.jobs.map { it.trim() }.filter { it.isNotEmpty() }.take(MapFilters.MAX_JOBS).toSet(),
    )
}
