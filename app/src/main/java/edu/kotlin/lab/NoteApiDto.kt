package edu.kotlin.lab

data class NoteApiDto(
    val notes: List<NoteDto>
) {
    data class NoteDto(
        val id: String,
        val title: String,
        val content: String,
        val createdAt: String?,
        val updatedAt: String?,
        val reminderAt: String?
    )
}
