package app.console.app.terminal

import app.console.shared.console.ConsoleConstants
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class TerminalRepository(
    val uri: String,
    val suite: String,
    val components: String,
    val type: String,
    val sourceFile: String
)

data class InstalledTool(
    val name: String,
    val version: String
)

object TerminalEnvironmentRepository {

    suspend fun loadRepositories(): List<TerminalRepository> = withContext(Dispatchers.IO) {
        val aptDir = File(ConsoleConstants.CONSOLE_ETC_PREFIX_DIR_PATH, "apt")
        val repositories = mutableListOf<TerminalRepository>()

        val sourcesList = File(aptDir, "sources.list")
        if (sourcesList.isFile) {
            repositories += parseListFile(sourcesList)
        }

        val sourcesDir = File(aptDir, "sources.list.d")
        sourcesDir.listFiles()
            ?.filter { it.isFile && (it.name.endsWith(".list") || it.name.endsWith(".sources")) }
            ?.sortedBy { it.name }
            ?.forEach { file ->
                repositories += when {
                    file.name.endsWith(".sources") -> parseDeb822File(file)
                    else -> parseListFile(file)
                }
            }

        repositories
            .distinct()
            .sortedWith(compareBy({ it.uri }, { it.suite }, { it.components }))
    }

    suspend fun loadInstalledTools(): List<InstalledTool> = withContext(Dispatchers.IO) {
        val statusFile = File(ConsoleConstants.CONSOLE_PREFIX_DIR_PATH, "var/lib/dpkg/status")
        if (!statusFile.isFile) return@withContext emptyList()

        val tools = mutableListOf<InstalledTool>()
        var name: String? = null
        var version: String? = null
        var installed = false

        fun flush() {
            val packageName = name
            if (installed && !packageName.isNullOrBlank()) {
                tools += InstalledTool(packageName, version ?: "-")
            }
            name = null
            version = null
            installed = false
        }

        statusFile.bufferedReader().useLines { lines ->
            lines.forEach { line ->
                when {
                    line.isBlank() -> flush()
                    line.startsWith("Package: ") -> name = line.removePrefix("Package: ").trim()
                    line.startsWith("Version: ") -> version = line.removePrefix("Version: ").trim()
                    line.startsWith("Status: ") -> {
                        installed = line.substringAfter("Status: ").trim()
                            .contains("install ok installed")
                    }
                }
            }
        }
        flush()

        tools.sortedBy { it.name.lowercase() }
    }

    private fun parseListFile(file: File): List<TerminalRepository> {
        val repositories = mutableListOf<TerminalRepository>()
        file.forEachLine { rawLine ->
            val line = rawLine.substringBefore("#").trim()
            if (line.isEmpty()) return@forEachLine

            val tokens = line.split(Regex("\\s+"))
            val typeIndex = tokens.indexOfFirst { it == "deb" || it == "deb-src" }
            if (typeIndex < 0) return@forEachLine

            var index = typeIndex + 1
            while (index < tokens.size && tokens[index].startsWith("[")) {
                if (tokens[index].endsWith("]")) {
                    index++
                    break
                }
                index++
            }

            val uri = tokens.getOrNull(index++) ?: return@forEachLine
            val suite = tokens.getOrNull(index++) ?: ""
            val components = tokens.drop(index).joinToString(" ")
            repositories += TerminalRepository(
                uri = uri,
                suite = suite,
                components = components,
                type = tokens[typeIndex],
                sourceFile = file.name
            )
        }
        return repositories
    }

    private fun parseDeb822File(file: File): List<TerminalRepository> {
        val repositories = mutableListOf<TerminalRepository>()
        val stanzas = file.readText().split(Regex("\\n\\s*\\n"))
        for (stanza in stanzas) {
            if (stanza.isBlank()) continue
            val fields = mutableMapOf<String, String>()
            var lastKey: String? = null
            stanza.lineSequence().forEach { line ->
                when {
                    line.startsWith(" ") || line.startsWith("\t") -> {
                        val key = lastKey ?: return@forEach
                        fields[key] = (fields[key].orEmpty() + " " + line.trim()).trim()
                    }
                    line.contains(":") -> {
                        val key = line.substringBefore(":").trim()
                        val value = line.substringAfter(":").trim()
                        fields[key] = value
                        lastKey = key
                    }
                }
            }

            if (fields["Enabled"]?.equals("no", ignoreCase = true) == true) continue
            val uris = fields["URIs"] ?: continue
            val suites = fields["Suites"].orEmpty()
            val components = fields["Components"].orEmpty()
            val type = fields["Types"] ?: "deb"

            uris.split(Regex("\\s+")).filter { it.isNotBlank() }.forEach { uri ->
                repositories += TerminalRepository(
                    uri = uri,
                    suite = suites,
                    components = components,
                    type = type,
                    sourceFile = file.name
                )
            }
        }
        return repositories
    }
}
