package edu.kotlin.lab

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import androidx.core.content.edit

object NoteRepository {
    val notes = mutableListOf<Note>()
    private var initialized = false
    private const val PREFS_NAME = "notes_prefs"
    private const val KEY_NOTES = "notes"

    fun init(context: Context) {
        if (!initialized) {
            load(context)
            initialized = true
        }
    }

    fun save(context: Context) {
        val array = JSONArray()
        notes.forEach { note ->
            array.put(JSONObject().apply {
                put("id", note.id)
                put("title", note.title)
                put("text", note.text)
                put("isImportant", note.isImportant)
            })
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit {
                putString(KEY_NOTES, array.toString())
            }
    }

    private fun load(context: Context) {
        val json = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_NOTES, null) ?: return
        val array = JSONArray(json)
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            notes.add(
                Note(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    text = obj.getString("text"),
                    isImportant = obj.optBoolean("isImportant", false)
                )
            )
        }
    }
}
