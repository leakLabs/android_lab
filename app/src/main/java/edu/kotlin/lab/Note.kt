package edu.kotlin.lab

data class Note(
    val id: String,
    val title: String,
    val text: String,
    val isImportant: Boolean = false,
    val isDone: Boolean = false
)
