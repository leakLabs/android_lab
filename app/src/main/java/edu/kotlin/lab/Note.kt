package edu.kotlin.lab

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notes")
data class Note(
    @PrimaryKey val id: String,
    val title: String,
    val text: String,
    val isImportant: Boolean = false,
    val isDone: Boolean = false,
    val lastModifiedDate: Long = System.currentTimeMillis(),
    val reminderTime: Long? = null
)
