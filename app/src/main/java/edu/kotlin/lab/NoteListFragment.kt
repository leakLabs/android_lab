package edu.kotlin.lab

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.ui.setupWithNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class NoteListFragment : Fragment() {

    private lateinit var adapter: NoteAdapter
    private lateinit var swipeRefresh: SwipeRefreshLayout

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_note_list, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        view.findViewById<MaterialToolbar>(R.id.toolbar)
            .setupWithNavController(findNavController())

        swipeRefresh = view.findViewById(R.id.swipeRefresh)

        adapter = NoteAdapter(
            notes = NoteRepository.notes,
            onEdit = { note ->
                findNavController().navigate(
                    R.id.action_list_to_detail,
                    bundleOf("noteId" to note.id)
                )
            },
            onDelete = { position ->
                NoteRepository.notes.removeAt(position)
                adapter.notifyItemRemoved(position)
                adapter.notifyItemRangeChanged(position, NoteRepository.notes.size)
                NoteRepository.save(requireContext())
                Snackbar.make(view, R.string.snackbar_note_deleted, Snackbar.LENGTH_SHORT).show()
            }
        )

        view.findViewById<RecyclerView>(R.id.recyclerView).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@NoteListFragment.adapter
        }

        view.findViewById<FloatingActionButton>(R.id.fabAdd).setOnClickListener {
            findNavController().navigate(R.id.action_list_to_detail)
        }

        swipeRefresh.setOnRefreshListener { refreshFromServer() }

        parentFragmentManager.setFragmentResultListener("noteResult", viewLifecycleOwner) { _, result ->
            val noteId = result.getString("noteId") ?: return@setFragmentResultListener
            val title = result.getString("title") ?: return@setFragmentResultListener
            val text = result.getString("text") ?: ""
            val isImportant = result.getBoolean("isImportant", false)
            val isDone = result.getBoolean("isDone", false)
            val isNew = result.getBoolean("isNew", true)

            val existingIndex = NoteRepository.notes.indexOfFirst { it.id == noteId }
            if (existingIndex >= 0) {
                NoteRepository.notes[existingIndex] = NoteRepository.notes[existingIndex].copy(
                    title = title, text = text, isImportant = isImportant, isDone = isDone
                )
                adapter.notifyItemChanged(existingIndex)
            } else {
                NoteRepository.notes.add(
                    Note(id = noteId, title = title, text = text, isImportant = isImportant, isDone = isDone)
                )
                adapter.notifyItemInserted(NoteRepository.notes.size - 1)
            }

            NoteRepository.save(requireContext())
            val message = if (isNew) R.string.snackbar_note_added else R.string.snackbar_note_updated
            Snackbar.make(view, message, Snackbar.LENGTH_SHORT).show()
        }

//        refreshFromServer()
    }

    private fun refreshFromServer() {
        viewLifecycleOwner.lifecycleScope.launch {
            swipeRefresh.isRefreshing = true
            val result = NoteRepository.fetchAndMerge(requireContext())
            swipeRefresh.isRefreshing = false
            if (result.isSuccess) {
                adapter.notifyDataSetChanged()
            } else {
                val detail = result.exceptionOrNull()?.message ?: getString(R.string.snackbar_load_error)
                Snackbar.make(requireView(), "${getString(R.string.snackbar_load_error)}: $detail", Snackbar.LENGTH_LONG).show()
            }
        }
    }
}
