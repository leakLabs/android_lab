package edu.kotlin.lab

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject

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
                put("isDone", note.isDone)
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
                    isImportant = obj.optBoolean("isImportant", false),
                    isDone = obj.optBoolean("isDone", false)
                )
            )
        }
    }

    suspend fun fetchAndMerge(context: Context): Result<Unit> {
        return try {
            val response = RetrofitClient.noteApiService.getNotes()
            if (response.isSuccessful) {
                val serverNotes = response.body()?.notes ?: emptyList()
                for (dto in serverNotes) {
                    val idx = notes.indexOfFirst { it.id == dto.id }
                    if (idx >= 0) {
                        notes[idx] = notes[idx].copy(title = dto.title, text = dto.content)
                    } else {
                        notes.add(Note(id = dto.id, title = dto.title, text = dto.content))
                    }
                }
                save(context)
                Result.success(Unit)
            } else {
                Result.failure(Exception("HTTP ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
