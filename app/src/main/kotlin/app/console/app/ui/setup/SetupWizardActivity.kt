package app.console.app.ui.setup

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.console.app.ConsoleActivity
import app.console.app.ConsoleInstaller
import app.console.app.ui.compose.theme.ConsoleTheme
import app.console.app.ui.settings.data.SettingsDataStore
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * First-run setup wizard, modelled after the Koda onboarding flow.
 *
 * Steps: Welcome → Appearance → Terminal → Storage → Install Ubuntu. The final step can
 * install the Ubuntu root filesystem (using the expressive bootstrap dialog) and then
 * launches the terminal.
 */
@AndroidEntryPoint
class SetupWizardActivity : ComponentActivity() {

    @Inject
    lateinit var settingsDataStore: SettingsDataStore
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (SetupWizardState.isCompleted(this)) {
            launchConsole()
            return
        }

        val installed = ConsoleInstaller.isBootstrapInstalled(this)
        enableEdgeToEdge()
        setContent {
            ConsoleTheme {
                SetupWizardScreen(
                    settingsDataStore = settingsDataStore,
                    initialInstalled = installed,
                    onFinish = { completeAndLaunch() }
                )
            }
        }
    }

    private fun completeAndLaunch() {
        SetupWizardState.setCompleted(this)
        launchConsole()
    }

    private fun launchConsole() {
        startActivity(
            Intent(this, ConsoleActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        )
        finish()
    }
}
