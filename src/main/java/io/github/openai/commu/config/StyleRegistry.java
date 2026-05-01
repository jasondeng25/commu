package io.github.openai.commu.config;

import io.github.openai.commu.CommuPlugin;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

public final class StyleRegistry {
    private final CommuPlugin plugin;
    private final Map<String, String> optionStyles = new LinkedHashMap<>();
    private final Map<String, String> hoverStyles = new LinkedHashMap<>();
    private String prefixFormat = "<gray>【<gold>{prefix}</gold>】</gray>";
    private String lineFormat = "{prefix_component} <white>{text}</white>";
    private String optionPrefixFormat = "";
    private String unknownPrefix = "???";
    private String questPrefix = "";
    private String systemPrefix = "";
    private String questFormat = "<yellow>{text}</yellow>";
    private String systemInfoFormat = "<gray>{text}</gray>";
    private String systemErrorFormat = "<red>{text}</red>";
    private boolean showClickHint = false;
    private String clickHint = "";

    public StyleRegistry(CommuPlugin plugin) { this.plugin = plugin; }

    public void load() {
        optionStyles.clear();
        hoverStyles.clear();
        File file = new File(plugin.getDataFolder(), "styles.yml");
        if (!file.exists()) {
            plugin.saveResource("examples/styles.example.yml", false);
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        prefixFormat = yaml.getString("chat.prefix-format", prefixFormat);
        lineFormat = yaml.getString("chat.line-format", lineFormat);
        optionPrefixFormat = yaml.getString("chat.option-prefix-format", optionPrefixFormat);
        unknownPrefix = yaml.getString("chat.unknown-prefix", unknownPrefix);
        questPrefix = yaml.getString("system.quest-prefix", questPrefix);
        systemPrefix = yaml.getString("system.system-prefix", systemPrefix);
        questFormat = yaml.getString("system.quest-format", questFormat);
        systemInfoFormat = yaml.getString("system.info-format", systemInfoFormat);
        systemErrorFormat = yaml.getString("system.error-format", systemErrorFormat);
        showClickHint = yaml.getBoolean("system.show-click-hint", showClickHint);
        clickHint = yaml.getString("system.click-hint", clickHint);
        ConfigurationSection options = yaml.getConfigurationSection("options");
        if (options != null) for (String k : options.getKeys(false)) optionStyles.put(k.toLowerCase(), options.getString(k, "<yellow>【{index}】</yellow> <white>{text}</white>"));
        ConfigurationSection hovers = yaml.getConfigurationSection("hover");
        if (hovers != null) for (String k : hovers.getKeys(false)) hoverStyles.put(k.toLowerCase(), hovers.getString(k, "<gray>Click to choose</gray>"));
    }

    public String prefixFormat() { return prefixFormat; }
    public String lineFormat() { return lineFormat; }
    public String optionPrefixFormat() { return optionPrefixFormat; }
    public String unknownPrefix() { return unknownPrefix; }
    public String optionStyle(String key) { return optionStyles.getOrDefault(key == null ? "normal" : key.toLowerCase(), optionStyles.getOrDefault("normal", "<yellow>【{index}】</yellow> <white>{text}</white>")); }
    public String hoverStyle(String key) { return hoverStyles.getOrDefault(key == null ? "normal" : key.toLowerCase(), hoverStyles.getOrDefault("normal", "<gray>Click to choose</gray>")); }
    public Map<String, String> optionStyles() { return optionStyles; }
    public String questPrefix() { return questPrefix; }
    public String systemPrefix() { return systemPrefix; }
    public String questFormat() { return questFormat; }
    public String systemInfoFormat() { return systemInfoFormat; }
    public String systemErrorFormat() { return systemErrorFormat; }
    public boolean showClickHint() { return showClickHint; }
    public String clickHint() { return clickHint; }
}
