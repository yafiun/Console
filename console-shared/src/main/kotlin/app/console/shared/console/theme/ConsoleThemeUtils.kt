package app.console.shared.console.theme

import android.content.Context
import app.console.shared.console.settings.properties.ConsoleSharedProperties
import app.console.shared.theme.NightMode

object ConsoleThemeUtils {

    /**
     * Get the night mode value from the properties file on disk
     * and set it to app wide night mode value.
     */
    @JvmStatic
    fun setAppNightMode(context: Context) {
        NightMode.setAppNightMode(ConsoleSharedProperties.getNightMode(context))
    }

    /**
     * Set name as app wide night mode value.
     */
    @JvmStatic
    fun setAppNightMode(name: String?) {
        NightMode.setAppNightMode(name)
    }
}
