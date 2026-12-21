package nz.speedalert

import kotlin.math.ceil
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AlertEngineTest {
    private val lat0 = -37.0
    private val lon0 = 175.0
    private fun north(m: Double, eastM: Double = 0.0) = Point(lat0 + m / 111_195.0, lon0 + eastM / 88_800.0)

    private fun drive(engine: AlertEngine, from: Double, to: Double, settings: Settings = Settings(),
                      speed: Double = 25.0, startMs: Long = 0): List<Alert> {
        val steps = ceil(kotlin.math.abs(to - from) / speed).toInt()
        val sign = if (to > from) 1 else -1
        return (0..steps).flatMap {
            engine.update(Fix(north(from + sign * it * speed), speed, if (sign > 0) 0.0 else 180.0,
                startMs + it * 1000L), settings)
        }
    }

    private val spot = Camera(CameraType.SPOT, "Test Road", "Test", north(1000.0))
    private val red = Camera(CameraType.RED_LIGHT, "Test Street", "Test", north(3000.0))
    private val zone = Zone("Test Highway", north(1000.0), north(5000.0), 4000, listOf(100))

    @Test fun warnsOnceWhenApproaching() {
        val alerts = drive(AlertEngine(listOf(spot), emptyList()), 0.0, 1500.0)
        val warning = alerts.single() as Alert.CameraAhead
        assertTrue(warning.distanceM in 400..500, "distance ${warning.distanceM}")
    }

    @Test fun silentForCameraBehindOrToTheSide() {
        val side = spot.copy(at = north(1000.0, eastM = 600.0))
        assertTrue(drive(AlertEngine(listOf(spot), emptyList()), 1100.0, 2000.0).isEmpty())
        assertTrue(drive(AlertEngine(listOf(side), emptyList()), 0.0, 1000.0).isEmpty())
    }

    @Test fun eachSwitchSilencesItsOwnType() {
        fun types(s: Settings) = drive(AlertEngine(listOf(spot, red), emptyList()), 0.0, 3500.0, s)
            .map { (it as Alert.CameraAhead).camera.type }
        assertEquals(listOf(CameraType.SPOT, CameraType.RED_LIGHT), types(Settings()))
        assertEquals(listOf(CameraType.RED_LIGHT), types(Settings(spot = false)))
        assertEquals(listOf(CameraType.SPOT), types(Settings(redLight = false)))
        assertTrue(drive(AlertEngine(emptyList(), listOf(zone)), 0.0, 6000.0, Settings(average = false)).isEmpty())
    }

    @Test fun oneWarningForCamerasAtTheSameSite() {
        val twin = spot.copy(name = "Twin", at = north(1005.0))
        assertEquals(1, drive(AlertEngine(listOf(spot, twin), emptyList()), 0.0, 1500.0).size)
    }

    @Test fun zoneIsAnnouncedStartedAndEndedInEitherDirection() {
        for ((from, to) in listOf(0.0 to 6000.0, 6000.0 to 0.0)) {
            val engine = AlertEngine(emptyList(), listOf(zone))
            val alerts = drive(engine, from, to)
            assertEquals(listOf("ZoneAhead", "ZoneStarted", "ZoneEnded"), alerts.map { it::class.simpleName })
            assertEquals(90, (alerts.last() as Alert.ZoneEnded).averageKmh, "from $from")
            assertNull(engine.currentZone)
        }
    }

    @Test fun leavingAnEndFromMidZoneIsNotAnEntry() {
        assertTrue(drive(AlertEngine(emptyList(), listOf(zone)), 3000.0, 6000.0).isEmpty())
    }
}
