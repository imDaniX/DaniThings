package me.imdanix.things.modifiers;

import io.papermc.paper.datacomponent.DataComponentTypes;
import me.imdanix.things.DaniThings;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

import static me.imdanix.things.utils.Utils.*;

public class CommandModifier extends Modifier {
    private Map<String, Entry> byId = Map.of();
    private Map<String, Entry> byLore = Map.of();

    public CommandModifier(DaniThings plugin) {
        super(plugin, "command");
    }

    @Override
    public void loadModifier(@NotNull ConfigurationSection cfg) {
        Map<String, Entry> loadedById = new HashMap<>();
        Map<String, Entry> loadedByLore = new HashMap<>();
        ConfigurationSection items = cfg.getConfigurationSection("items");
        if (items != null) {
            for (String id : items.getKeys(false)) {
                ConfigurationSection section = items.getConfigurationSection(id);
                if (section == null) {
                    continue;
                }
                String rawLore = section.getString("modifier");
                List<String> commands = section.getStringList("commands");
                if (rawLore == null || rawLore.isEmpty() || commands.isEmpty()) {
                    continue;
                }
                String lore = clr(rawLore);
                String permission = section.getString("permission");
                if (permission != null && permission.isEmpty()) {
                    permission = null;
                }
                Entry entry = new Entry(
                        lore,
                        permission,
                        section.getBoolean("consume", false),
                        List.copyOf(commands)
                );
                loadedById.put(id.toLowerCase(Locale.ROOT), entry);
                loadedByLore.putIfAbsent(lore, entry);
            }
        }
        this.byId = loadedById;
        this.byLore = loadedByLore;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (!isEnabled() || event.useItemInHand() == Event.Result.DENY || byLore.isEmpty()) {
            return;
        }
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        EquipmentSlot hand = event.getHand();
        if (hand != EquipmentSlot.HAND && hand != EquipmentSlot.OFF_HAND) {
            return;
        }
        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItem(hand);
        Entry entry = findEntry(item);
        if (entry == null) {
            return;
        }
        if (entry.permission() != null && !player.hasPermission(entry.permission())) {
            return;
        }
        event.setCancelled(true);
        if (entry.consume()) {
            Integer maxDamage = item.getData(DataComponentTypes.MAX_DAMAGE);
            if (maxDamage != null && maxDamage > 0) {
                player.damageItemStack(hand, 1);
            } else {
                item.subtract();
            }
        }
        Location loc = player.getLocation();
        String name = player.getName();
        String world = loc.getWorld().getName();
        String x = Integer.toString(loc.getBlockX());
        String y = Integer.toString(loc.getBlockY());
        String z = Integer.toString(loc.getBlockZ());
        for (String command : entry.commands()) {
            Bukkit.dispatchCommand(
                    Bukkit.getConsoleSender(),
                    command
                            .replace("{player}", name)
                            .replace("{world}", world)
                            .replace("{x}", x)
                            .replace("{y}", y)
                            .replace("{z}", z)
            );
        }
    }

    private @Nullable Entry findEntry(@Nullable ItemStack item) {
        if (item == null || item.isEmpty() || !item.hasItemMeta()) {
            return null;
        }
        for (String line : getLore(item)) {
            Entry entry = byLore.get(line);
            if (entry != null) {
                return entry;
            }
        }
        return null;
    }

    @Override
    public int modifierLine(@Nullable ItemStack item) {
        if (item == null || item.isEmpty() || !item.hasItemMeta() || byLore.isEmpty()) {
            return -1;
        }
        List<String> lore = getLore(item);
        for (int i = 0; i < lore.size(); i++) {
            if (byLore.containsKey(lore.get(i))) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public void setupItem(@NotNull ItemStack item) { }

    public boolean setupItem(@NotNull ItemStack item, @NotNull String id) {
        Entry entry = byId.get(id.toLowerCase(Locale.ROOT));
        if (entry == null) {
            return false;
        }
        addLore(item, entry.lore());
        return true;
    }

    public @NotNull Set<String> getIds() {
        return byId.keySet();
    }

    private record Entry(String lore, @Nullable String permission, boolean consume, List<String> commands) { }
}
