package nz.speedalert

import android.content.Context
import org.json.JSONObject

/** Saved choices. */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var settings: Settings
        get() = Settings(prefs.getBoolean("spot", true), prefs.getBoolean("redLight", true),
            prefs.getBoolean("average", true))
        set(v) = prefs.edit().putBoolean("spot", v.spot).putBoolean("redLight", v.redLight)
            .putBoolean("average", v.average).apply()

    var carAddress: String?
        get() = prefs.getString("carAddress", null)
        set(v) = prefs.edit().putString("carAddress", v).apply()

    var carName: String?
        get() = prefs.getString("carName", null)
        set(v) = prefs.edit().putString("carName", v).apply()

    var autoStart: Boolean
        get() = prefs.getBoolean("autoStart", true)
        set(v) = prefs.edit().putBoolean("autoStart", v).apply()
}

class CameraData(val updated: String, val cameras: List<Camera>, val zones: List<Zone>)

fun loadCameraData(context: Context): CameraData {
    val root = JSONObject(context.assets.open("cameras.json").bufferedReader().use { it.readText() })
    fun point(o: JSONObject) = Point(o.getDouble("lat"), o.getDouble("lon"))
    val cameras = root.getJSONArray("cameras").let { list ->
        (0 until list.length()).map { i ->
            val o = list.getJSONObject(i)
            Camera(CameraType.valueOf(o.getString("type")), o.getString("name"), o.getString("suburb"), point(o))
        }
    }
    val zones = root.getJSONArray("zones").let { list ->
        (0 until list.length()).map { i ->
            val o = list.getJSONObject(i)
            val limits = o.getJSONArray("limits")
            Zone(o.getString("name"), point(o.getJSONObject("a")), point(o.getJSONObject("b")),
                o.getInt("lengthM"), (0 until limits.length()).map(limits::getInt))
        }
    }
    return CameraData(root.getString("updated"), cameras, zones)
}
