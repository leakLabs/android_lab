package edu.kotlin.lab

import edu.kotlin.lab.db.NoteDao
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class NoteRepository(
    private val noteDao: NoteDao,
    private val apiService: NoteApiService
) {

    fun getAllNotes(): Flow<List<Note>> = noteDao.getAllNotes()

    suspend fun getById(id: String): Note? = noteDao.getById(id)

    suspend fun insert(note: Note) = noteDao.insert(note)

    suspend fun update(note: Note) = noteDao.update(note)

    suspend fun delete(note: Note) = noteDao.delete(note)

    suspend fun fetchAndMerge(): Result<Unit> {
        return try {
            val response = apiService.getNotes()
            if (response.isSuccessful) {
                val serverNotes = response.body()?.notes ?: emptyList()
                for (dto in serverNotes) {
                    val existing = noteDao.getById(dto.id)
                    if (existing != null) {
                        noteDao.insert(
                            existing.copy(
                                title = dto.title,
                                text = dto.content,
                                lastModifiedDate = parseIso(dto.updatedAt)
                                    ?: existing.lastModifiedDate
                            )
                        )
                    } else {
                        noteDao.insert(
                            Note(
                                id = dto.id,
                                title = dto.title,
                                text = dto.content,
                                lastModifiedDate = parseIso(dto.updatedAt)
                                    ?: parseIso(dto.createdAt)
                                    ?: System.currentTimeMillis(),
                                reminderTime = parseIso(dto.reminderAt)
                            )
                        )
                    }
                }
                Result.success(Unit)
            } else {
                Result.failure(Exception("HTTP ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private val isoFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")

    private fun parseIso(value: String?): Long? {
        value ?: return null
        return try {
            LocalDateTime.parse(value, isoFormatter)
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        } catch (_: Exception) {
            null
        }
    }
}
