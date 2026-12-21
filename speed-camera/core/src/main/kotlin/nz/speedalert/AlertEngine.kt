package nz.speedalert

import kotlin.math.roundToInt

/** Turns a stream of GPS readings into alerts. Not thread safe. */
class AlertEngine(private val cameras: List<Camera>, private val zones: List<Zone>) {

    private class Active(val zone: Zone, val exit: Point, val startMs: Long, var last: Point) {
        var travelledM = 0.0
        var closestM = Double.MAX_VALUE
    }

    private val warnedCameras = mutableSetOf<Camera>()
    private val warnedEnds = mutableSetOf<Point>()
    private val entryClosest = mutableMapOf<Point, Double>()
    private var active: Active? = null

    /** The zone being driven through, if any. */
    val currentZone: Zone? get() = active?.zone

    fun update(fix: Fix, settings: Settings): List<Alert> {
        val alerts = mutableListOf<Alert>()
        forgetFarAway(fix.at)
        if (!settings.average) {
            active = null
            entryClosest.clear()
        } else {
            followZone(fix, alerts)
            watchEntries(fix, alerts)
        }
        val heading = fix.bearing
        if (heading == null || fix.speedMps < MIN_SPEED) return alerts

        val range = warningDistance(fix.speedMps)
        cameras.asSequence()
            .filter { if (it.type == CameraType.SPOT) settings.spot else settings.redLight }
            .filter { it !in warnedCameras }
            .map { it to distanceM(fix.at, it.at) }
            .filter { (c, d) -> d <= range && angleBetween(heading, bearingDeg(fix.at, c.at)) <= CONE }
            .sortedBy { it.second }
            .forEach { (camera, d) ->
                // Several cameras at one site (tunnels, intersections) get a single warning.
                val repeat = warnedCameras.any { it.type == camera.type && distanceM(it.at, camera.at) < SAME_SITE }
                warnedCameras += camera
                if (!repeat) alerts += Alert.CameraAhead(camera, d.roundToInt())
            }
        return alerts
    }

    private fun followZone(fix: Fix, alerts: MutableList<Alert>) {
        val zone = active ?: return
        zone.travelledM += distanceM(zone.last, fix.at)
        zone.last = fix.at
        val toExit = distanceM(fix.at, zone.exit)
        if (toExit < zone.closestM) zone.closestM = toExit
        if (zone.closestM <= GATE && toExit > zone.closestM + PASSED) {
            val seconds = (fix.timeMs - zone.startMs) / 1000.0
            val kmh = if (seconds > 0) (zone.zone.lengthM / seconds * 3.6).roundToInt() else 0
            alerts += Alert.ZoneEnded(zone.zone, kmh)
            warnedEnds += zone.exit
            active = null
        } else if (zone.travelledM > zone.zone.lengthM * 1.25 + 500) {
            active = null // turned off the road: drop it quietly
        }
    }

    private fun watchEntries(fix: Fix, alerts: MutableList<Alert>) {
        for (zone in zones) {
            for ((entry, exit) in listOf(zone.a to zone.b, zone.b to zone.a)) {
                if (active?.zone == zone) continue
                val d = distanceM(fix.at, entry)
                val closest = entryClosest[entry]
                if (closest != null) {
                    if (d < closest) entryClosest[entry] = d
                    else if (closest <= GATE && d > closest + PASSED) {
                        entryClosest.remove(entry)
                        active = Active(zone, exit, fix.timeMs, fix.at)
                        alerts += Alert.ZoneStarted(zone)
                    } else if (d > closest + 600) entryClosest.remove(entry)
                    continue
                }
                val heading = fix.bearing ?: continue
                if (fix.speedMps < MIN_SPEED || d > warningDistance(fix.speedMps)) continue
                if (angleBetween(heading, bearingDeg(fix.at, entry)) > CONE) continue
                // Ignore an end that is being approached from inside the zone, on the way out.
                if (angleBetween(heading, bearingDeg(entry, exit)) > INTO_ZONE) continue
                entryClosest[entry] = d
                if (warnedEnds.add(entry)) alerts += Alert.ZoneAhead(zone, d.roundToInt())
            }
        }
    }

    /** Lets a camera warn again once it is well behind. */
    private fun forgetFarAway(at: Point) {
        warnedCameras.removeAll { distanceM(at, it.at) > REARM }
        warnedEnds.removeAll { distanceM(at, it) > REARM }
    }

    companion object {
        const val MIN_SPEED = 4.0       // m/s; below this GPS bearing is unreliable
        const val CONE = 40.0           // degrees either side of the heading
        const val INTO_ZONE = 110.0
        const val SAME_SITE = 300.0
        const val GATE = 60.0
        const val PASSED = 20.0
        const val REARM = 1500.0

        /** About 20 seconds of travel, kept between 250 m and 800 m. */
        fun warningDistance(speedMps: Double) = (speedMps * 20).coerceIn(250.0, 800.0)
    }
}
