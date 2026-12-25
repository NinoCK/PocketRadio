package io.github.ninock.pocketradio

import io.github.ninock.pocketradio.data.DefaultPins
import io.github.ninock.pocketradio.data.Stations
import io.github.ninock.pocketradio.data.nearestStation
import io.github.ninock.pocketradio.data.stationById
import io.github.ninock.pocketradio.data.stationOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StationsTest {
    @Test fun `ids and addresses are unique and every stream is encrypted`() {
        assertEquals(Stations.size, Stations.map { it.id }.toSet().size)
        assertEquals(Stations.size, Stations.map { it.url }.toSet().size)
        assertTrue(Stations.all { it.url.startsWith("https://") && it.mhz in 87.5f..108f })
    }

    @Test fun `Mousikos and Diesi are pinned first on a new install`() {
        assertEquals(listOf("Μουσικός", "Δίεση"), stationOrder(DefaultPins).take(2).map { it.name })
    }

    @Test fun `pins lead in pin order and no station is lost or repeated`() {
        val order = stationOrder(listOf("skai", "gone", "red", "skai"))
        assertEquals(listOf("skai", "red"), order.take(2).map { it.id })
        assertEquals(Stations.toSet(), order.toSet())
        assertEquals(Stations.size, order.size)
    }

    @Test fun `the dial finds every station at its own frequency`() {
        for (station in Stations) assertEquals(station, nearestStation(station.mhz))
        assertEquals(stationById("diesi"), nearestStation(101.2f))
    }
}
