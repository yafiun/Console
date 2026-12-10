package app.console.app.activities

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import app.console.app.ui.settings.ComposeSettingsActivity

/** Compatibility launcher that redirects all settings intents to the native Compose settings UI. */
class SettingsActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_LEGACY_SETTINGS = "app.console.extra.LEGACY_SETTINGS"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startActivity(Intent(this, ComposeSettingsActivity::class.java))
        finish()
    }
}
