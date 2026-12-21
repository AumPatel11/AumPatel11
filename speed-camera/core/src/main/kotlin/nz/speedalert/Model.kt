package nz.speedalert

enum class CameraType { SPOT, RED_LIGHT }

data class Point(val lat: Double, val lon: Double)

data class Camera(val type: CameraType, val name: String, val suburb: String, val at: Point)

/** An average speed area. It can be entered from either end. */
data class Zone(val name: String, val a: Point, val b: Point, val lengthM: Int, val limits: List<Int>)

data class Settings(val spot: Boolean = true, val redLight: Boolean = true, val average: Boolean = true)

/** One GPS reading. [bearing] is degrees clockwise from north, or null when unknown. */
data class Fix(val at: Point, val speedMps: Double, val bearing: Double?, val timeMs: Long)

sealed interface Alert {
    data class CameraAhead(val camera: Camera, val distanceM: Int) : Alert
    data class ZoneAhead(val zone: Zone, val distanceM: Int) : Alert
    data class ZoneStarted(val zone: Zone) : Alert
    data class ZoneEnded(val zone: Zone, val averageKmh: Int) : Alert
}
