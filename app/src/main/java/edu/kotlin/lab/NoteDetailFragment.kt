package edu.kotlin.lab

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.navigation.ui.setupWithNavController
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.TextInputEditText
import java.util.UUID

class NoteDetailFragment : Fragment() {

    private var currentNote: Note? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_note_detail, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        view.findViewById<MaterialToolbar>(R.id.toolbar)
            .setupWithNavController(findNavController())

        val etTitle = view.findViewById<TextInputEditText>(R.id.etTitle)
        val etText = view.findViewById<TextInputEditText>(R.id.etText)
        val switchImportant = view.findViewById<MaterialSwitch>(R.id.switchImportant)
        val switchDone = view.findViewById<MaterialSwitch>(R.id.switchDone)

        val noteId = arguments?.getString("noteId")
        currentNote = NoteRepository.notes.find { it.id == noteId }

        currentNote?.let { note ->
            etTitle.setText(note.title)
            etText.setText(note.text)
            switchImportant.isChecked = note.isImportant
            switchDone.isChecked = note.isDone
        }

        view.findViewById<MaterialButton>(R.id.btnSave).setOnClickListener {
            val title = etTitle.text?.toString()?.trim().orEmpty()
            val text = etText.text?.toString()?.trim().orEmpty()

            if (title.isEmpty()) {
                Toast.makeText(requireContext(), R.string.error_empty_title, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val idToReturn = currentNote?.id ?: UUID.randomUUID().toString()
            parentFragmentManager.setFragmentResult(
                "noteResult",
                bundleOf(
                    "noteId" to idToReturn,
                    "title" to title,
                    "text" to text,
                    "isImportant" to switchImportant.isChecked,
                    "isDone" to switchDone.isChecked,
                    "isNew" to (currentNote == null)
                )
            )
            findNavController().popBackStack()
        }
    }
}
