package nz.speedalert

import kotlin.math.*

fun distanceM(a: Point, b: Point): Double {
    val p1 = Math.toRadians(a.lat)
    val p2 = Math.toRadians(b.lat)
    val h = sin((p2 - p1) / 2).pow(2) +
        cos(p1) * cos(p2) * sin(Math.toRadians(b.lon - a.lon) / 2).pow(2)
    return 12_742_000 * asin(sqrt(h))
}

fun bearingDeg(from: Point, to: Point): Double {
    val p1 = Math.toRadians(from.lat)
    val p2 = Math.toRadians(to.lat)
    val dl = Math.toRadians(to.lon - from.lon)
    val y = sin(dl) * cos(p2)
    val x = cos(p1) * sin(p2) - sin(p1) * cos(p2) * cos(dl)
    return (Math.toDegrees(atan2(y, x)) + 360) % 360
}

/** Smallest angle between two bearings, 0..180. */
fun angleBetween(a: Double, b: Double): Double = abs((a - b + 540) % 360 - 180)
