package app.console.app.terminal

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class SessionSnapshot(
    val cwd: String?,
    val name: String?
)

data class SessionRestoreState(
    val sessions: List<SessionSnapshot>,
    val activeIndex: Int
)

object SessionSnapshotStore {

    private const val PREFS_NAME = "shell_session_snapshot"
    private const val KEY_SESSIONS = "sessions"
    private const val KEY_ACTIVE_INDEX = "active_index"

    fun save(context: Context, sessions: List<SessionSnapshot>, activeIndex: Int) {
        val array = JSONArray()
        sessions.forEach { session ->
            array.put(
                JSONObject().apply {
                    put("cwd", session.cwd ?: JSONObject.NULL)
                    put("name", session.name ?: JSONObject.NULL)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SESSIONS, array.toString())
            .putInt(KEY_ACTIVE_INDEX, activeIndex.coerceAtLeast(0))
            .apply()
    }

    fun load(context: Context): SessionRestoreState? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_SESSIONS, null) ?: return null
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return null
        if (array.length() == 0) return null

        val sessions = buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                add(
                    SessionSnapshot(
                        cwd = if (item.isNull("cwd")) null else {
                            item.optString("cwd").takeIf { it.isNotBlank() }
                        },
                        name = if (item.isNull("name")) null else {
                            item.optString("name").takeIf { it.isNotBlank() }
                        }
                    )
                )
            }
        }
        if (sessions.isEmpty()) return null

        val activeIndex = prefs.getInt(KEY_ACTIVE_INDEX, 0)
            .coerceIn(0, sessions.lastIndex)
        return SessionRestoreState(sessions, activeIndex)
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_SESSIONS)
            .remove(KEY_ACTIVE_INDEX)
            .apply()
    }
}
