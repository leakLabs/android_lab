package edu.kotlin.lab

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.os.bundleOf
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation.fragment.NavHostFragment

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.navHostFragment)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        if (savedInstanceState == null) {
            openNoteFromIntent(intent)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openNoteFromIntent(intent)
    }

    private fun openNoteFromIntent(intent: Intent?) {
        val noteId = intent?.getStringExtra(ReminderReceiver.EXTRA_NOTE_ID) ?: return
        intent.removeExtra(ReminderReceiver.EXTRA_NOTE_ID)

        findViewById<androidx.fragment.app.FragmentContainerView>(R.id.navHostFragment)
            .post {
                val navHost = supportFragmentManager
                    .findFragmentById(R.id.navHostFragment) as? NavHostFragment
                navHost?.navController?.navigate(
                    R.id.action_list_to_detail,
                    bundleOf("noteId" to noteId)
                )
            }
    }
}
