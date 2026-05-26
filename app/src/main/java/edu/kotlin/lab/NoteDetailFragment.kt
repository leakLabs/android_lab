package edu.kotlin.lab

import android.Manifest
import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.ui.setupWithNavController
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class NoteDetailFragment : Fragment() {

    private val viewModel: NoteViewModel by viewModel()
    private var currentNoteId: String? = null
    private var isNewNote = true
    private var selectedReminderTime: Long? = null

    private val dateFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())

    private val speechLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val text = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull() ?: return@registerForActivityResult
            view?.findViewById<TextInputEditText>(R.id.etText)?.apply {
                val current = this.text?.toString() ?: ""
                val separator = if (current.isNotEmpty()) " " else ""
                setText("$current$separator$text")
                setSelection(length())
            }
        }
    }

    private val micPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchSpeechRecognizer()
        else Toast.makeText(requireContext(), R.string.permission_mic_denied, Toast.LENGTH_SHORT).show()
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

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
        val btnReminder = view.findViewById<MaterialButton>(R.id.btnReminder)
        val btnClearReminder = view.findViewById<MaterialButton>(R.id.btnClearReminder)
        val btnVoice = view.findViewById<MaterialButton>(R.id.btnVoice)
        val btnSave = view.findViewById<MaterialButton>(R.id.btnSave)

        val noteId = arguments?.getString("noteId")
        if (noteId != null) {
            currentNoteId = noteId
            isNewNote = false
            viewLifecycleOwner.lifecycleScope.launch {
                val note = viewModel.getNoteById(noteId)
                note?.let {
                    etTitle.setText(it.title)
                    etText.setText(it.text)
                    switchImportant.isChecked = it.isImportant
                    switchDone.isChecked = it.isDone
                    selectedReminderTime = it.reminderTime
                    updateReminderButton(btnReminder, btnClearReminder)
                }
            }
        }

        btnReminder.setOnClickListener { pickDateTime(btnReminder, btnClearReminder) }

        btnClearReminder.setOnClickListener {
            selectedReminderTime = null
            updateReminderButton(btnReminder, btnClearReminder)
        }

        btnVoice.setOnClickListener { requestMicAndSpeak() }

        btnSave.setOnClickListener {
            val title = etTitle.text?.toString()?.trim().orEmpty()
            val text = etText.text?.toString()?.trim().orEmpty()

            if (title.isEmpty()) {
                Toast.makeText(requireContext(), R.string.error_empty_title, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnSave.isEnabled = false
            viewLifecycleOwner.lifecycleScope.launch {
                val savedNote = viewModel.saveNote(
                    currentNoteId, title, text,
                    switchImportant.isChecked, switchDone.isChecked,
                    selectedReminderTime
                )
                scheduleOrCancelAlarm(savedNote)
                parentFragmentManager.setFragmentResult(
                    "noteResult",
                    bundleOf("isNew" to isNewNote)
                )
                findNavController().popBackStack()
            }
        }
    }

    private fun updateReminderButton(btnReminder: MaterialButton, btnClear: MaterialButton) {
        val time = selectedReminderTime
        if (time != null) {
            btnReminder.text = dateFormat.format(java.util.Date(time))
            btnClear.visibility = View.VISIBLE
        } else {
            btnReminder.setText(R.string.btn_set_reminder)
            btnClear.visibility = View.GONE
        }
    }

    private fun pickDateTime(btnReminder: MaterialButton, btnClear: MaterialButton) {
        requestNotificationPermissionIfNeeded()
        val cal = Calendar.getInstance().apply {
            selectedReminderTime?.let { timeInMillis = it }
        }
        DatePickerDialog(
            requireContext(),
            { _, year, month, day ->
                TimePickerDialog(
                    requireContext(),
                    { _, hour, minute ->
                        val picked = Calendar.getInstance().apply {
                            set(year, month, day, hour, minute, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        selectedReminderTime = picked.timeInMillis
                        updateReminderButton(btnReminder, btnClear)
                    },
                    cal.get(Calendar.HOUR_OF_DAY),
                    cal.get(Calendar.MINUTE),
                    true
                ).show()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun scheduleOrCancelAlarm(note: Note) {
        val ctx = requireContext().applicationContext
        if (note.reminderTime != null) {
            AlarmScheduler.schedule(ctx, note)
        } else {
            AlarmScheduler.cancel(ctx, note.id)
        }
    }

    private fun requestMicAndSpeak() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO)
            == PackageManager.PERMISSION_GRANTED
        ) {
            launchSpeechRecognizer()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun launchSpeechRecognizer() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.voice_prompt))
        }
        try {
            speechLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(requireContext(), R.string.voice_unavailable, Toast.LENGTH_SHORT).show()
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
