package com.sahilstudio.player

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

object Backup {
    fun export(p: SharedPreferences): String {
        val o = JSONObject()
        for ((k, v) in p.all) {
            val a = JSONArray()
            when (v) {
                is Boolean -> { a.put("b"); a.put(v) }
                is Int -> { a.put("i"); a.put(v) }
                is Long -> { a.put("l"); a.put(v) }
                is Float -> { a.put("f"); a.put(v.toDouble()) }
                is String -> { a.put("s"); a.put(v) }
                is Set<*> -> { a.put("set"); a.put(JSONArray(v.map { x -> x.toString() })) }
                else -> continue
            }
            o.put(k, a)
        }
        return o.toString()
    }

    fun import(p: SharedPreferences, text: String): Boolean {
        return try {
            val o = JSONObject(text)
            val e = p.edit()
            val keys = o.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val a = o.getJSONArray(k)
                when (a.getString(0)) {
                    "b" -> e.putBoolean(k, a.getBoolean(1))
                    "i" -> e.putInt(k, a.getInt(1))
                    "l" -> e.putLong(k, a.getLong(1))
                    "f" -> e.putFloat(k, a.getDouble(1).toFloat())
                    "s" -> e.putString(k, a.getString(1))
                    "set" -> {
                        val arr = a.getJSONArray(1)
                        e.putStringSet(k, (0 until arr.length()).map { i -> arr.getString(i) }.toSet())
                    }
                }
            }
            e.apply()
            true
        } catch (_: Exception) { false }
    }
}
