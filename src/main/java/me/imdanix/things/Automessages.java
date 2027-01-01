package me.imdanix.things;

import ink.glowing.text.InkyMessage;
import ink.glowing.text.placeholder.Placeholder;
import me.imdanix.things.configuration.SimpleConfiguration;
import me.imdanix.things.utils.Rnd;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class Automessages {
    private static final NamespacedKey TOGGLE_KEY = new NamespacedKey(DaniThings.NAMESPACE, "automessages");
    private static final String DEFAULT_WORLD = "_default_";

    private final JavaPlugin plugin;
    private final SimpleConfiguration messagesFile;
    private final InkyMessage inky = InkyMessage.inkyMessage();
    private final Map<String, MessagePool> worldPools = new HashMap<>();

    private MessagePool defaultPool = new MessagePool(Map.of());
    private boolean random;
    private @Nullable BukkitTask task;

    public Automessages(JavaPlugin plugin) {
        this.plugin = plugin;
        this.messagesFile = new SimpleConfiguration(plugin, "automessages");
        apply(messagesFile.getYml());
    }

    public void reload() {
        messagesFile.reloadConfig();
        apply(messagesFile.getYml());
    }

    private void apply(YamlConfiguration yml) {
        if (task != null) {
            task.cancel();
            task = null;
        }

        boolean enabled = yml.getBoolean("enabled", true);
        int interval = yml.getInt("interval", 180);
        random = yml.getBoolean("random", false);

        List<Placeholder> placeholders = parsePlaceholders(yml.getConfigurationSection("placeholders"));
        loadMessages(yml.getConfigurationSection("worlds"), placeholders);

        if (enabled && interval > 0 && hasMessages()) {
            long ticks = interval * 20L;
            task = Bukkit.getScheduler().runTaskTimer(plugin, this::broadcast, ticks, ticks);
        }
    }

    private void loadMessages(@Nullable ConfigurationSection worlds, List<Placeholder> placeholders) {
        defaultPool = new MessagePool(Map.of());
        worldPools.clear();
        if (worlds == null) {
            return;
        }
        for (String world : worlds.getKeys(false)) {
            ConfigurationSection section = worlds.getConfigurationSection(world);
            MessagePool pool = section == null ? new MessagePool(Map.of()) : parsePool(section, placeholders);
            if (world.equals(DEFAULT_WORLD)) {
                defaultPool = pool;
            } else {
                worldPools.put(world, pool);
            }
        }
    }

    private List<Placeholder> parsePlaceholders(@Nullable ConfigurationSection section) {
        if (section == null) {
            return List.of();
        }
        List<Placeholder> placeholders = new ArrayList<>();
        for (String key : section.getKeys(false)) {
            String value = section.getString(key);
            if (value != null) {
                placeholders.add(Placeholder.placeholder(key, inky.deserialize(value)));
            }
        }
        return List.copyOf(placeholders);
    }

    private MessagePool parsePool(ConfigurationSection section, List<Placeholder> placeholders) {
        Map<String, Component> messages = new LinkedHashMap<>();
        for (String id : section.getKeys(false)) {
            List<String> lines = section.getStringList(id);
            if (!lines.isEmpty()) {
                messages.put(id, inky.deserialize(String.join("\n", lines), placeholders));
            }
        }
        return new MessagePool(messages);
    }

    private boolean hasMessages() {
        return !defaultPool.messages.isEmpty() ||
                worldPools.values().stream().anyMatch(pool -> !pool.messages.isEmpty());
    }

    private void broadcast() {
        Map<MessagePool, Component> picked = new IdentityHashMap<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!isEnabled(player)) {
                continue;
            }
            MessagePool pool = worldPools.getOrDefault(player.getWorld().getName(), defaultPool);
            if (pool.messages.isEmpty()) {
                continue;
            }
            Component message = picked.computeIfAbsent(pool, p -> p.next(random));
            player.sendMessage(message);
        }
    }

    public @Nullable Component getMessage(String world, String id) {
        MessagePool pool = worldPools.getOrDefault(world, defaultPool);
        Component message = pool.byId.get(id);
        return message != null ? message : defaultPool.byId.get(id);
    }

    public boolean sendMessage(Player player, String id) {
        Component message = getMessage(player.getWorld().getName(), id);
        if (message == null) {
            return false;
        }
        player.sendMessage(message);
        return true;
    }

    public boolean isEnabled(Player player) {
        return !Boolean.FALSE.equals(player.getPersistentDataContainer().get(TOGGLE_KEY, PersistentDataType.BOOLEAN));
    }

    public boolean toggle(Player player) {
        boolean enabled = !isEnabled(player);
        if (enabled) {
            player.getPersistentDataContainer().remove(TOGGLE_KEY);
        } else {
            player.getPersistentDataContainer().set(TOGGLE_KEY, PersistentDataType.BOOLEAN, false);
        }
        return enabled;
    }

    private static final class MessagePool {
        final Map<String, Component> byId;
        final List<Component> messages;
        int index;

        MessagePool(Map<String, Component> byId) {
            this.byId = byId;
            this.messages = List.copyOf(byId.values());
        }

        Component next(boolean random) {
            if (random) {
                return messages.get(Rnd.nextInt(messages.size()));
            }
            Component message = messages.get(index);
            index = (index + 1) % messages.size();
            return message;
        }
    }
}
