package app.console.shared.console.settings.properties

import android.content.Context

class ConsoleAppSharedProperties private constructor(context: Context) : ConsoleSharedProperties(
    context,
    app.console.shared.console.ConsoleConstants.CONSOLE_APP_NAME,
    app.console.shared.console.ConsoleConstants.CONSOLE_PROPERTIES_FILE_PATHS_LIST,
    ConsolePropertyConstants.CONSOLE_APP_PROPERTIES_LIST,
    SharedPropertiesParserClient()
) {
    companion object {
        private var properties: ConsoleAppSharedProperties? = null

        /**
         * Initialize the [properties] and load properties from disk.
         *
         * @param context The [Context] for operations.
         * @return Returns the [ConsoleAppSharedProperties].
         */
        @JvmStatic
        fun init(context: Context): ConsoleAppSharedProperties {
            if (properties == null) {
                properties = ConsoleAppSharedProperties(context)
            }
            return properties!!
        }

        /**
         * Get the [properties].
         *
         * @return Returns the [ConsoleAppSharedProperties].
         */
        @JvmStatic
        fun getProperties(): ConsoleAppSharedProperties? = properties
    }
}
