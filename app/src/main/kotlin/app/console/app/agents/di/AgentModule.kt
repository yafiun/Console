package app.console.app.agents.di

import android.content.Context
import app.console.app.agents.cli.CliBridge
import app.console.app.agents.daemon.AgentDaemon
import app.console.app.agents.daemon.AgentRegistry
import app.console.app.agents.llm.LlmConfig
import app.console.app.agents.llm.LlmProvider
import app.console.app.agents.llm.LlmProviderFactory
import app.console.app.agents.mcp.McpServer
import app.console.app.agents.mcp.ToolRegistry
import app.console.app.agents.runtime.AgentMemoryFactory
import app.console.app.agents.runtime.AgentSandboxFactory
import app.console.app.agents.runtime.CommandRunner
import app.console.app.agents.runtime.SkillExecutor
import app.console.app.agents.swarm.SwarmCoordinator
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import org.yaml.snakeyaml.Yaml
import java.io.File
import javax.inject.Singleton

/**
 * Hilt dependency injection module for agent components.
 */
@Module
@InstallIn(SingletonComponent::class)
object AgentModule {
    
    private const val AGENTS_BASE_DIR = "/data/data/app.console/files/usr/share/agents"
    private const val CONSOLE_PREFIX = "/data/data/app.console/files/usr"
    private const val CONSOLE_HOME = "/data/data/app.console/files/home"
    
    @Provides
    @Singleton
    fun provideCommandRunner(): CommandRunner {
        return CommandRunner(
            prefix = CONSOLE_PREFIX,
            homeDir = CONSOLE_HOME
        )
    }
    
    @Provides
    @Singleton
    fun provideAgentMemoryFactory(): AgentMemoryFactory {
        return AgentMemoryFactory(
            memoryDir = File("$AGENTS_BASE_DIR/memory")
        )
    }
    
    @Provides
    @Singleton
    fun provideAgentSandboxFactory(): AgentSandboxFactory {
        return AgentSandboxFactory(
            sandboxesDir = File("$AGENTS_BASE_DIR/sandboxes")
        )
    }
    
    @Provides
    @Singleton
    fun provideSwarmCoordinator(): SwarmCoordinator {
        return SwarmCoordinator(
            swarmDir = File("$AGENTS_BASE_DIR/swarm")
        )
    }
    
    @Provides
    @Singleton
    fun provideAgentRegistry(
        @ApplicationContext context: Context
    ): AgentRegistry {
        return AgentRegistry(context)
    }
    
    @Provides
    @Singleton
    fun provideSkillExecutor(
        commandRunner: CommandRunner,
        swarmCoordinator: SwarmCoordinator,
        memoryFactory: AgentMemoryFactory,
        sandboxFactory: AgentSandboxFactory
    ): SkillExecutor {
        return SkillExecutor(
            commandRunner = commandRunner,
            swarmCoordinator = swarmCoordinator,
            memoryFactory = memoryFactory,
            sandboxFactory = sandboxFactory
        )
    }
    
    @Provides
    @Singleton
    fun provideAgentDaemon(
        @ApplicationContext context: Context,
        registry: AgentRegistry,
        skillExecutor: SkillExecutor,
        swarmCoordinator: SwarmCoordinator
    ): AgentDaemon {
        return AgentDaemon(
            context = context,
            registry = registry,
            skillExecutor = skillExecutor,
            swarmCoordinator = swarmCoordinator
        )
    }
    
    @Provides
    @Singleton
    fun provideCliBridge(
        @ApplicationContext context: Context,
        agentDaemon: AgentDaemon
    ): CliBridge {
        return CliBridge(
            context = context,
            agentDaemon = agentDaemon
        )
    }
    
    // ====================================================================
    // LLM Integration
    // ====================================================================
    
    @Provides
    @Singleton
    fun provideLlmConfig(): LlmConfig {
        return try {
            val configFile = File("$AGENTS_BASE_DIR/etc/config.yml")
            if (!configFile.exists()) {
                return LlmConfig.SKILL_ONLY
            }
            
            val yaml = Yaml()
            val configMap = configFile.inputStream().use { stream ->
                @Suppress("UNCHECKED_CAST")
                yaml.load<Map<String, Any?>>(stream) ?: emptyMap()
            }
            LlmConfig.fromMap(configMap)
        } catch (e: Exception) {
            LlmConfig.SKILL_ONLY
        }
    }
    
    @Provides
    @Singleton
    fun provideLlmProvider(config: LlmConfig): LlmProvider {
        return LlmProviderFactory.create(config)
    }
    
    // ====================================================================
    // MCP Server Integration
    // ====================================================================
    
    @Provides
    @Singleton
    fun provideToolRegistry(): ToolRegistry {
        return ToolRegistry()
    }
    
    @Provides
    @Singleton
    fun provideMcpServer(
        toolRegistry: ToolRegistry,
        agentDaemon: AgentDaemon
    ): McpServer {
        return McpServer(
            toolRegistry = toolRegistry,
            daemon = agentDaemon
        )
    }

}
