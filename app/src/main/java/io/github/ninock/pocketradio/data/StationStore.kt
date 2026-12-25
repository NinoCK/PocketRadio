package io.github.ninock.pocketradio.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What the app remembers: the pinned stations and the last one played. Shared by the screen and the player service. */
class StationStore private constructor(private val prefs: SharedPreferences) {

    private val _pins = MutableStateFlow(
        prefs.getString(PINS, null)?.split(',')?.filter { stationById(it) != null } ?: DefaultPins,
    )

    /** Ids of the pinned stations, in the order they were pinned. */
    val pins: StateFlow<List<String>> = _pins.asStateFlow()

    fun setPins(ids: List<String>) {
        _pins.value = ids
        prefs.edit { putString(PINS, ids.joinToString(",")) }
    }

    fun togglePin(id: String) = setPins(if (id in pins.value) pins.value - id else pins.value + id)

    /** The last station chosen, so the play button brings it back; the first station until one is. */
    var last: Station
        get() = stationById(prefs.getString(LAST, null)) ?: stationOrder(pins.value).first()
        set(value) = prefs.edit { putString(LAST, value.id) }

    companion object {
        private const val PINS = "pins"
        private const val LAST = "last"

        @Volatile private var instance: StationStore? = null

        fun get(context: Context): StationStore = instance ?: synchronized(this) {
            instance ?: StationStore(context.applicationContext.getSharedPreferences("stations", Context.MODE_PRIVATE))
                .also { instance = it }
        }
    }
}
