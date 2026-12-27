package com.example.billiardoverlay

import org.json.JSONArray
import org.json.JSONObject

data class Pt(val x: Float, val y: Float)

data class BallPoint(val id: String, val x: Float, val y: Float, val isCue: Boolean = false)

data class ShotLine(
    val cueStart: Pt,
    val ghostEnd: Pt,
    val ballStart: Pt,
    val pocketEnd: Pt
)

object OverlayStore {
    var screenW: Int = 0
    var screenH: Int = 0
    var tableCorners: MutableList<Pt> = mutableListOf()
    var balls: MutableList<BallPoint> = mutableListOf()
    var shotLine: ShotLine? = null
    var mode: Mode = Mode.TABLE_CORNERS
    var onUpdate: (() -> Unit)? = null

    enum class Mode { TABLE_CORNERS, CUE_BALL, TARGET_BALLS, VIEW_ONLY }

    fun exportPayloadJson(): String {
        val root = JSONObject()
        root.put("screen", JSONObject().put("width", screenW).put("height", screenH))

        val cornersArr = JSONArray()
        tableCorners.forEach { cornersArr.put(JSONArray().put(it.x).put(it.y)) }
        root.put("table_corners", cornersArr)

        val ballsArr = JSONArray()
        balls.forEach {
            ballsArr.put(
                JSONObject()
                    .put("id", it.id)
                    .put("x", it.x)
                    .put("y", it.y)
                    .put("is_cue", it.isCue)
            )
        }
        root.put("balls", ballsArr)
        return root.toString(2)
    }

    fun importSolutionJson(raw: String): Boolean {
        return try {
            val obj = JSONObject(raw)
            val line = obj.getJSONObject("shot_line")
            val c = line.getJSONArray("cue_start")
            val g = line.getJSONArray("ghost_end")
            val b = line.getJSONArray("ball_start")
            val p = line.getJSONArray("pocket_end")
            shotLine = ShotLine(
                cueStart = Pt(c.getDouble(0).toFloat(), c.getDouble(1).toFloat()),
                ghostEnd = Pt(g.getDouble(0).toFloat(), g.getDouble(1).toFloat()),
                ballStart = Pt(b.getDouble(0).toFloat(), b.getDouble(1).toFloat()),
                pocketEnd = Pt(p.getDouble(0).toFloat(), p.getDouble(1).toFloat())
            )
            mode = Mode.VIEW_ONLY
            onUpdate?.invoke()
            true
        } catch (_: Exception) {
            false
        }
    }
}
