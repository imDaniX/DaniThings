package me.imdanix.things.listener;

import it.unimi.dsi.fastutil.objects.Object2LongMap;
import it.unimi.dsi.fastutil.objects.Object2LongMaps;
import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap;
import me.imdanix.things.configuration.ConfigurableListener;
import net.kyori.adventure.text.Component;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

import static net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacyAmpersand;

public class Chat extends ConfigurableListener {
    private volatile Object2LongMap<UUID> cooldownStarts = Object2LongMaps.emptyMap();
    private volatile boolean disabled;
    private volatile long nearbyCooldown;
    private volatile Component message = Component.empty();

    public Chat() {
        super("things.chat");
    }

    @Override
    public void load(@NotNull ConfigurationSection cfg) {
        this.disabled = !cfg.getBoolean("enable", false);
        this.nearbyCooldown = cfg.getLong("nearby-cooldown", 30) * 1000;
        this.message = legacyAmpersand().deserialize(cfg.getString("message", ""));
        this.cooldownStarts = Object2LongMaps.synchronize(new Object2LongOpenHashMap<>(0));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        if (disabled || event.getRecipients().size() > 1) return;
        Player player = event.getPlayer();
        if (!player.hasPermission("danithings.chat.nearby")) return;
        Object2LongMap<UUID> cooldowns = this.cooldownStarts;
        long now = System.currentTimeMillis();
        if (cooldowns.getOrDefault(player.getUniqueId(), 0L) + nearbyCooldown < now) {
            cooldowns.put(player.getUniqueId(), now);
            player.sendActionBar(message);
        }
    }
}
