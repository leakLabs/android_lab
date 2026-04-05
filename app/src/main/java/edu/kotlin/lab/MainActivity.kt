package edu.kotlin.lab

import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText

class MainActivity : AppCompatActivity() {

    private val notes = mutableListOf<Note>()
    private lateinit var adapter: NoteAdapter
    private var nextId = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        adapter = NoteAdapter(notes, onEdit = { position ->
            showNoteDialog(position)
        }, onDelete = { position ->
            notes.removeAt(position)
            adapter.notifyItemRemoved(position)
            adapter.notifyItemRangeChanged(position, notes.size)
        })

        findViewById<RecyclerView>(R.id.recyclerView).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = this@MainActivity.adapter
        }

        findViewById<FloatingActionButton>(R.id.fabAdd).setOnClickListener {
            showNoteDialog(null)
        }
    }

    private fun showNoteDialog(editPosition: Int?) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_note, null)
        val etTitle = dialogView.findViewById<TextInputEditText>(R.id.etTitle)
        val etText = dialogView.findViewById<TextInputEditText>(R.id.etText)

        if (editPosition != null) {
            val note = notes[editPosition]
            etTitle.setText(note.title)
            etText.setText(note.text)
        }

        val title = if (editPosition == null) R.string.dialog_title_new else R.string.dialog_title_edit

        AlertDialog.Builder(this)
            .setTitle(title)
            .setView(dialogView)
            .setPositiveButton(R.string.btn_save) { _, _ ->
                val noteTitle = etTitle.text?.toString()?.trim().orEmpty()
                val noteText = etText.text?.toString()?.trim().orEmpty()

                if (noteTitle.isEmpty()) {
                    Toast.makeText(this, R.string.error_empty_title, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                if (editPosition == null) {
                    notes.add(Note(nextId++, noteTitle, noteText))
                    adapter.notifyItemInserted(notes.size - 1)
                } else {
                    notes[editPosition] = notes[editPosition].copy(
                        title = noteTitle,
                        text = noteText
                    )
                    adapter.notifyItemChanged(editPosition)
                }
            }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()
    }
}
