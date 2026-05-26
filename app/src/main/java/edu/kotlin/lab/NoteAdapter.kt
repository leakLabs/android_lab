package edu.kotlin.lab

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NoteAdapter(
    private val onEdit: (Note) -> Unit,
    private val onDelete: (Note) -> Unit
) : ListAdapter<Note, NoteAdapter.NoteViewHolder>(NoteDiffCallback()) {

    class NoteViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        val tvText: TextView = itemView.findViewById(R.id.tvText)
        val tvImportant: TextView = itemView.findViewById(R.id.tvImportant)
        val tvDone: TextView = itemView.findViewById(R.id.tvDone)
        val tvDate: TextView = itemView.findViewById(R.id.tvDate)
        val layoutReminder: LinearLayout = itemView.findViewById(R.id.layoutReminder)
        val tvReminder: TextView = itemView.findViewById(R.id.tvReminder)
        val btnEdit: MaterialButton = itemView.findViewById(R.id.btnEdit)
        val btnDelete: MaterialButton = itemView.findViewById(R.id.btnDelete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NoteViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_note, parent, false)
        return NoteViewHolder(view)
    }

    override fun onBindViewHolder(holder: NoteViewHolder, position: Int) {
        val note = getItem(position)
        holder.tvTitle.text = note.title
        holder.tvText.text = note.text
        holder.tvImportant.visibility = if (note.isImportant) View.VISIBLE else View.GONE
        holder.tvDone.visibility = if (note.isDone) View.VISIBLE else View.GONE
        holder.tvDate.text = dateFormat.format(Date(note.lastModifiedDate))

        val reminder = note.reminderTime
        if (reminder != null) {
            holder.layoutReminder.visibility = View.VISIBLE
            holder.tvReminder.text = dateFormat.format(Date(reminder))
        } else {
            holder.layoutReminder.visibility = View.GONE
        }

        holder.btnEdit.setOnClickListener { onEdit(note) }
        holder.btnDelete.setOnClickListener { onDelete(note) }
    }

    companion object {
        private val dateFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
    }
}

private class NoteDiffCallback : DiffUtil.ItemCallback<Note>() {
    override fun areItemsTheSame(oldItem: Note, newItem: Note) = oldItem.id == newItem.id
    override fun areContentsTheSame(oldItem: Note, newItem: Note) = oldItem == newItem
}
