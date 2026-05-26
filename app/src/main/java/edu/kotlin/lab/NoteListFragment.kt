package edu.kotlin.lab

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.navigation.fragment.findNavController
import androidx.navigation.ui.setupWithNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.chip.ChipGroup
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar
import org.koin.androidx.viewmodel.ext.android.viewModel

class NoteListFragment : Fragment() {

    private val viewModel: NoteViewModel by viewModel()
    private lateinit var adapter: NoteAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_note_list, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val toolbar = view.findViewById<MaterialToolbar>(R.id.toolbar)
        toolbar.setupWithNavController(findNavController())

        setupSortMenu(toolbar)
        setupAdapter(view)
        setupFilterChips(view)
        observeViewModel(view)
        setupSwipeRefresh(view)

        view.findViewById<FloatingActionButton>(R.id.fabAdd).setOnClickListener {
            findNavController().navigate(R.id.action_list_to_detail)
        }

        parentFragmentManager.setFragmentResultListener("noteResult", viewLifecycleOwner) { _, result ->
            val isNew = result.getBoolean("isNew", true)
            val msg = if (isNew) R.string.snackbar_note_added else R.string.snackbar_note_updated
            Snackbar.make(view, msg, Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun setupSortMenu(toolbar: MaterialToolbar) {
        toolbar.addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.menu_note_list, menu)
            }

            override fun onMenuItemSelected(item: MenuItem): Boolean {
                return when (item.itemId) {
                    R.id.sort_by_date -> { viewModel.setSort(SortType.DATE); true }
                    R.id.sort_by_title -> { viewModel.setSort(SortType.TITLE); true }
                    else -> false
                }
            }
        }, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }

    private fun setupAdapter(view: View) {
        adapter = NoteAdapter(
            onEdit = { note ->
                findNavController().navigate(
                    R.id.action_list_to_detail,
                    bundleOf("noteId" to note.id)
                )
            },
            onDelete = { note ->
                viewModel.deleteNote(note)
                Snackbar.make(view, R.string.snackbar_note_deleted, Snackbar.LENGTH_SHORT).show()
            }
        )
        view.findViewById<RecyclerView>(R.id.recyclerView).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@NoteListFragment.adapter
        }
    }

    private fun setupFilterChips(view: View) {
        view.findViewById<ChipGroup>(R.id.chipGroup).setOnCheckedStateChangeListener { _, checkedIds ->
            val filter = when (checkedIds.firstOrNull()) {
                R.id.chipImportant -> FilterType.IMPORTANT
                R.id.chipDone -> FilterType.DONE
                else -> FilterType.ALL
            }
            viewModel.setFilter(filter)
        }
    }

    private fun observeViewModel(view: View) {
        viewModel.notes.observe(viewLifecycleOwner) { notes ->
            adapter.submitList(notes)
        }
        viewModel.isRefreshing.observe(viewLifecycleOwner) { refreshing ->
            view.findViewById<SwipeRefreshLayout>(R.id.swipeRefresh).isRefreshing = refreshing
        }
        viewModel.errorMessage.observe(viewLifecycleOwner) { message ->
            if (message != null) {
                Snackbar.make(
                    view,
                    "${getString(R.string.snackbar_load_error)}: $message",
                    Snackbar.LENGTH_LONG
                ).show()
                viewModel.clearErrorMessage()
            }
        }
    }

    private fun setupSwipeRefresh(view: View) {
        view.findViewById<SwipeRefreshLayout>(R.id.swipeRefresh).setOnRefreshListener {
            viewModel.refreshFromServer()
        }
    }
}
