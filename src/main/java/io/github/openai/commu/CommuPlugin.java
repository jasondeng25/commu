package io.github.openai.commu;

import io.github.openai.commu.command.CommuCommand;
import io.github.openai.commu.config.ActionPresetRegistry;
import io.github.openai.commu.config.AssignmentRegistry;
import io.github.openai.commu.config.CommuNpcRegistry;
import io.github.openai.commu.config.ConditionPresetRegistry;
import io.github.openai.commu.config.DialogueRegistry;
import io.github.openai.commu.config.QuestRegistry;
import io.github.openai.commu.config.StyleRegistry;
import io.github.openai.commu.config.VariableRegistry;
import io.github.openai.commu.conversation.ConversationService;
import io.github.openai.commu.display.PlayerNameplateService;
import io.github.openai.commu.debug.CitizensIdentityProbeService;
import io.github.openai.commu.gui.BlockBrowserGui;
import io.github.openai.commu.hook.DenizenBridge;
import io.github.openai.commu.hook.ProtocolLibHook;
import io.github.openai.commu.hook.SentinelHook;
import io.github.openai.commu.papi.CommuPlaceholderExpansion;
import io.github.openai.commu.quest.PlayerQuestStateService;
import io.github.openai.commu.resolver.CommuResolver;
import io.github.openai.commu.resolver.ConditionEvaluator;
import io.github.openai.commu.trait.CommuTrait;
import io.github.openai.commu.variable.VariableService;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.event.CitizensEnableEvent;
import net.citizensnpcs.api.trait.TraitInfo;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

public final class CommuPlugin extends JavaPlugin implements Listener {
    private CommuNpcRegistry npcRegistry;
    private DialogueRegistry dialogueRegistry;
    private AssignmentRegistry assignmentRegistry;
    private QuestRegistry questRegistry;
    private VariableRegistry variableRegistry;
    private StyleRegistry styleRegistry;
    private ConditionPresetRegistry conditionPresetRegistry;
    private ActionPresetRegistry actionPresetRegistry;
    private PlayerQuestStateService playerQuestStateService;
    private VariableService variableService;
    private ConditionEvaluator conditionEvaluator;
    private SentinelHook sentinelHook;
    private ProtocolLibHook protocolLibHook;
    private DenizenBridge denizenBridge;
    private CommuResolver resolver;
    private ConversationService conversationService;
    private BlockBrowserGui blockBrowserGui;
    private PlayerNameplateService playerNameplateService;
    private CitizensIdentityProbeService citizensIdentityProbeService;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.npcRegistry = new CommuNpcRegistry(this);
        this.dialogueRegistry = new DialogueRegistry(this);
        this.assignmentRegistry = new AssignmentRegistry(this);
        this.questRegistry = new QuestRegistry(this);
        this.variableRegistry = new VariableRegistry(this);
        this.styleRegistry = new StyleRegistry(this);
        this.conditionPresetRegistry = new ConditionPresetRegistry(this);
        this.actionPresetRegistry = new ActionPresetRegistry(this);
        this.playerQuestStateService = new PlayerQuestStateService(this);
        this.variableService = new VariableService(this);
        this.conditionEvaluator = new ConditionEvaluator(this);
        this.sentinelHook = new SentinelHook(this);
        this.protocolLibHook = new ProtocolLibHook(this);
        this.denizenBridge = new DenizenBridge(this);
        this.resolver = new CommuResolver(this);
        this.conversationService = new ConversationService(this);
        this.blockBrowserGui = new BlockBrowserGui(this);
        this.playerNameplateService = new PlayerNameplateService(this);
        this.citizensIdentityProbeService = new CitizensIdentityProbeService(this);
        reloadCommuData();
        PluginCommand command = getCommand("commu");
        if (command != null) {
            CommuCommand executor = new CommuCommand(this);
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        }
        Bukkit.getPluginManager().registerEvents(this, this);
        Bukkit.getPluginManager().registerEvents(conversationService, this);
        Bukkit.getPluginManager().registerEvents(blockBrowserGui, this);
        Bukkit.getPluginManager().registerEvents(playerNameplateService, this);
        Bukkit.getPluginManager().registerEvents(citizensIdentityProbeService, this);
        conversationService.start();
        playerNameplateService.start();
        citizensIdentityProbeService.start();
        registerPlaceholderExpansion();
    }

    @Override
    public void onDisable() {
        if (playerNameplateService != null) playerNameplateService.stop();
        if (citizensIdentityProbeService != null) citizensIdentityProbeService.stop();
    }

    private void registerPlaceholderExpansion() {
        Plugin papi = Bukkit.getPluginManager().getPlugin("PlaceholderAPI");
        if (getConfig().getBoolean("hooks.placeholderapi.enabled", true) && papi != null && papi.isEnabled()) {
            new CommuPlaceholderExpansion(this).register();
            getLogger().info("Registered PlaceholderAPI expansion: %commu_*%.");
        }
    }

    public void reloadCommuData() {
        reloadConfig();
        npcRegistry.load();
        variableRegistry.load();
        styleRegistry.load();
        conditionPresetRegistry.load();
        actionPresetRegistry.load();
        dialogueRegistry.load();
        assignmentRegistry.load();
        questRegistry.load();
        playerQuestStateService.load();
        if (protocolLibHook != null) protocolLibHook.tryLoad();
    }

    @EventHandler
    public void onCitizensEnable(CitizensEnableEvent event) {
        CitizensAPI.getTraitFactory().registerTrait(TraitInfo.create(CommuTrait.class).withName("commu"));
        getLogger().info("Registered CommuTrait with Citizens.");
    }

    public CommuNpcRegistry npcRegistry() { return npcRegistry; }
    public DialogueRegistry dialogueRegistry() { return dialogueRegistry; }
    public AssignmentRegistry assignmentRegistry() { return assignmentRegistry; }
    public QuestRegistry questRegistry() { return questRegistry; }
    public VariableRegistry variableRegistry() { return variableRegistry; }
    public StyleRegistry styleRegistry() { return styleRegistry; }
    public ConditionPresetRegistry conditionPresetRegistry() { return conditionPresetRegistry; }
    public ActionPresetRegistry actionPresetRegistry() { return actionPresetRegistry; }
    public PlayerQuestStateService playerQuestStateService() { return playerQuestStateService; }
    public VariableService variableService() { return variableService; }
    public ConditionEvaluator conditionEvaluator() { return conditionEvaluator; }
    public SentinelHook sentinelHook() { return sentinelHook; }
    public ProtocolLibHook protocolLibHook() { return protocolLibHook; }
    public DenizenBridge denizenBridge() { return denizenBridge; }
    public CommuResolver resolver() { return resolver; }
    public ConversationService conversationService() { return conversationService; }
    public BlockBrowserGui blockBrowserGui() { return blockBrowserGui; }
    public PlayerNameplateService playerNameplateService() { return playerNameplateService; }
}
