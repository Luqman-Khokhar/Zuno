package dev.zuno.overlay

import android.content.Context
import dev.zuno.brain.ReligiousApps
import org.json.JSONObject

/** Reads the word lists from assets/religious_apps.json. */
object ReligiousFilter {
    fun load(ctx: Context): ReligiousApps {
        val json = JSONObject(ctx.assets.open("religious_apps.json").bufferedReader().use { it.readText() })
        fun list(key: String) = json.getJSONArray(key).let { a -> List(a.length()) { a.getString(it) } }
        return ReligiousApps(list("contains"), list("words"), list("packages"))
    }
}
