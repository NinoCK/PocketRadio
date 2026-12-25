package io.github.ninock.pocketradio.data

/** What a station mostly plays. The station list is split into these, in this order. */
enum class Genre { GREEK, INTERNATIONAL, TALK }

/**
 * A radio station. [fm] is its Athens frequency as the station itself writes it ("98.6"), which is how most listeners
 * know it, so the app shows it everywhere. [url] is the station's own public live stream (MP3 or AAC over HTTPS).
 */
data class Station(val id: String, val name: String, val fm: String, val genre: Genre, val url: String) {
    val mhz: Float = fm.toFloat()
    val fmLabel: String = "$fm FM"
}

/** Every station of the app. Each stream was checked to send audio on 2026-12-25. Ids are saved on the phone: keep them. */
val Stations: List<Station> = listOf(
    Station("mousikos", "Μουσικός", "98.6", Genre.GREEK, "https://netradio.live24.gr/mousikos986"),
    Station("diesi", "Δίεση", "101.3", Genre.GREEK, "https://stream.rcs.revma.com/gkfwrhqxbfhvv"),
    Station("dromos", "Δρόμος", "89.8", Genre.GREEK, "https://stream.rcs.revma.com/10q3enqxbfhvv"),
    Station("melodia", "Μελωδία", "99.2", Genre.GREEK, "https://stream.rcs.revma.com/8tdwa6ez1duvv"),
    Station("rythmos", "Ρυθμός", "94.9", Genre.GREEK, "https://rythmos.live24.gr/rythmos"),
    Station("sfera", "Σφαίρα", "102.2", Genre.GREEK, "https://sfera.live24.gr/sfera4132"),
    Station("laikos", "Λαϊκός", "87.6", Genre.GREEK, "https://netradio.live24.gr/laikos876"),
    Station("menta", "Μέντα", "88", Genre.GREEK, "https://netradio.live24.gr/menta88ath"),
    Station("ellinikos", "Ελληνικός", "93.2", Genre.GREEK, "https://orange.live24.gr/orange9320"),
    Station("deftero", "Δεύτερο Πρόγραμμα", "103.7", Genre.GREEK, "https://radiostreaming.ert.gr/ert-deftero"),

    Station("red", "Red", "96.3", Genre.INTERNATIONAL, "https://netradio.live24.gr/red9630"),
    Station("pepper", "Pepper", "96.6", Genre.INTERNATIONAL, "https://netradio.live24.gr/pepper9660"),
    Station("enlefko", "Εν Λευκώ", "87.7", Genre.INTERNATIONAL, "https://stream.rcs.revma.com/trm75ret4c3vv"),
    Station("best", "Best", "92.6", Genre.INTERNATIONAL, "https://best.live24.gr/best1222"),
    Station("easy", "Easy", "97.2", Genre.INTERNATIONAL, "https://easy972.live24.gr/easy972"),
    Station("love", "Love Radio", "97.5", Genre.INTERNATIONAL, "https://loveradio.live24.gr/loveradio-1000"),
    Station("kiss", "Kiss", "92.9", Genre.INTERNATIONAL, "https://kissfm.live24.gr/kissfmathens"),
    Station("galaxy", "Galaxy", "92", Genre.INTERNATIONAL, "https://galaxy.live24.gr/galaxy9292"),
    Station("mad", "Mad Radio", "106.2", Genre.INTERNATIONAL, "https://mediaserver.mad.tv/stream"),
    Station("kosmos", "Kosmos", "93.6", Genre.INTERNATIONAL, "https://radiostreaming.ert.gr/ert-kosmos"),
    Station("zeppelin", "Ζέππελιν", "106.7", Genre.INTERNATIONAL, "https://radiostreaming.ert.gr/ert-zeppelin"),
    Station("trito", "Τρίτο Πρόγραμμα", "90.9", Genre.INTERNATIONAL, "https://radiostreaming.ert.gr/ert-trito"),

    Station("skai", "ΣΚΑΪ", "100.3", Genre.TALK, "https://skai.live24.gr/skai1003"),
    Station("real", "Real FM", "97.8", Genre.TALK, "https://realfm.live24.gr/realfm"),
    Station("proto", "Πρώτο Πρόγραμμα", "105.8", Genre.TALK, "https://radiostreaming.ert.gr/ert-proto"),
    Station("athina", "Αθήνα 9.84", "98.4", Genre.TALK, "https://athina984.live24.gr/athina984"),
    Station("parapolitika", "Παραπολιτικά", "90.1", Genre.TALK, "https://netradio.live24.gr/athinaradio"),
    Station("kokkino", "Στο Κόκκινο", "105.5", Genre.TALK, "https://stream.radiojar.com/kokkino-ath.mp3"),
    Station("sportfm", "ΣΠΟΡ FM", "94.6", Genre.TALK, "https://sportfm.live24.gr/sportfm7712"),
    Station("erasport", "ΕΡΑσπόρ", "101.8", Genre.TALK, "https://radiostreaming.ert.gr/ert-erasport"),
)

/** The stations pinned on a new install. */
val DefaultPins: List<String> = listOf("mousikos", "diesi")

private val byId = Stations.associateBy { it.id }

fun stationById(id: String?): Station? = byId[id]

/**
 * The order the stations are shown in, which is also the order the previous and next buttons follow: the pinned ones
 * first, as they were pinned, then the rest as listed in [Stations]. Unknown and repeated pins are skipped.
 */
fun stationOrder(pins: List<String>): List<Station> {
    val pinned = pins.mapNotNull(::stationById).distinct()
    return pinned + (Stations - pinned.toSet())
}

/** The station whose frequency is closest to [mhz]. */
fun nearestStation(mhz: Float): Station = Stations.minBy { kotlin.math.abs(it.mhz - mhz) }
