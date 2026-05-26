package edu.kotlin.lab

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.util.UUID

enum class FilterType { ALL, IMPORTANT, DONE }
enum class SortType { DATE, TITLE }

class NoteViewModel(private val repository: NoteRepository) : ViewModel() {

    private val _filterType = MutableStateFlow(FilterType.ALL)
    private val _sortType = MutableStateFlow(SortType.DATE)

    val notes: LiveData<List<Note>> = combine(
        repository.getAllNotes(),
        _filterType,
        _sortType
    ) { notesList, filter, sort ->
        val filtered = when (filter) {
            FilterType.ALL -> notesList
            FilterType.IMPORTANT -> notesList.filter { it.isImportant }
            FilterType.DONE -> notesList.filter { it.isDone }
        }
        when (sort) {
            SortType.DATE -> filtered.sortedByDescending { it.lastModifiedDate }
            SortType.TITLE -> filtered.sortedBy { it.title.lowercase() }
        }
    }.asLiveData()

    private val _isRefreshing = MutableLiveData(false)
    val isRefreshing: LiveData<Boolean> = _isRefreshing

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    fun addNote(title: String, text: String, isImportant: Boolean, isDone: Boolean) {
        viewModelScope.launch { addNoteInternal(title, text, isImportant, isDone, null) }
    }

    fun updateNote(id: String, title: String, text: String, isImportant: Boolean, isDone: Boolean) {
        viewModelScope.launch { updateNoteInternal(id, title, text, isImportant, isDone, null) }
    }

    suspend fun saveNote(
        id: String?, title: String, text: String,
        isImportant: Boolean, isDone: Boolean,
        reminderTime: Long?
    ): Note {
        return if (id != null) updateNoteInternal(id, title, text, isImportant, isDone, reminderTime)
        else addNoteInternal(title, text, isImportant, isDone, reminderTime)
    }

    private suspend fun addNoteInternal(
        title: String, text: String,
        isImportant: Boolean, isDone: Boolean,
        reminderTime: Long?
    ): Note {
        val note = Note(
            id = UUID.randomUUID().toString(),
            title = title,
            text = text,
            isImportant = isImportant,
            isDone = isDone,
            reminderTime = reminderTime
        )
        repository.insert(note)
        return note
    }

    private suspend fun updateNoteInternal(
        id: String, title: String, text: String,
        isImportant: Boolean, isDone: Boolean,
        reminderTime: Long?
    ): Note {
        val existing = repository.getById(id) ?: Note(id = id, title = title, text = text)
        val updated = existing.copy(
            title = title,
            text = text,
            isImportant = isImportant,
            isDone = isDone,
            lastModifiedDate = System.currentTimeMillis(),
            reminderTime = reminderTime
        )
        repository.update(updated)
        return updated
    }

    fun deleteNote(note: Note) {
        viewModelScope.launch {
            repository.delete(note)
        }
    }

    suspend fun getNoteById(id: String): Note? = repository.getById(id)

    fun refreshFromServer() {
        viewModelScope.launch {
            _isRefreshing.postValue(true)
            val result = repository.fetchAndMerge()
            _isRefreshing.postValue(false)
            if (result.isFailure) {
                _errorMessage.postValue(result.exceptionOrNull()?.message)
            }
        }
    }

    fun clearErrorMessage() {
        _errorMessage.value = null
    }

    fun setFilter(filter: FilterType) {
        _filterType.value = filter
    }

    fun setSort(sort: SortType) {
        _sortType.value = sort
    }
}
