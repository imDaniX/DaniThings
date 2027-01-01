/*
 * Copyright (C) 2020 imDaniX
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package me.imdanix.things.modifiers;

import me.imdanix.things.DaniThings;
import me.imdanix.things.configuration.SimpleConfiguration;
import me.imdanix.things.hooks.Hooks;
import me.imdanix.things.utils.UUIDDataType;
import me.imdanix.things.utils.Utils;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class TeleporterModifier extends Modifier implements Scalable {
    private static final NamespacedKey SIZE = new NamespacedKey(DaniThings.NAMESPACE, "teleporter-size");
    private static final NamespacedKey TP_UUID = new NamespacedKey(DaniThings.NAMESPACE, "teleporter-uuid");
    private final SimpleConfiguration locationsCfg;
    private final Map<UUID, Location> locations;
    private final ItemStack matter;
    private String usedModifier, modifier, unusedModifier;

    public TeleporterModifier(DaniThings plugin) {
        super(plugin, "teleporter");
        locationsCfg = new SimpleConfiguration(plugin, "teleporter", false);
        locations = new HashMap<>();

        matter = new ItemStack(Material.PURPLE_DYE);
        matter.addUnsafeEnchantment(Enchantment.UNBREAKING, 1);
        ItemMeta meta = matter.getItemMeta();
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        matter.setItemMeta(meta);
    }

    @Override
    public void loadModifier(@NotNull ConfigurationSection cfg) {
        locations.clear();
        ItemMeta meta = Utils.setLoreLine(matter.getItemMeta(), 0, Utils.clr(cfg.getString("matter-lore")));
        Utils.setDisplayName(meta, Utils.clr(cfg.getString("matter-name")));
        matter.setItemMeta(meta);
        usedModifier = Utils.clr(cfg.getString("used", "Used"));
        modifier = Utils.clr(cfg.getString("modifier", "Active"));
        unusedModifier = Utils.clr(cfg.getString("unused", "Unused"));
        locationsCfg.reloadConfig();
        YamlConfiguration locsCfg = locationsCfg.getYml();
        for (String s : locsCfg.getKeys(false)) {
            String location = locsCfg.getString(s);
            if (location != null)
                locations.put(UUID.fromString(s), Utils.locationFromString(location));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onClick(PlayerInteractEvent e) {
        if (!isEnabled() || !isRight(e.getAction())) return;
        if (e.getHand() != EquipmentSlot.HAND) return;
        ItemStack item = e.getItem();
        if (item == null) return;
        int line = modifierLine(item);
        if (line > -1) {
            e.setCancelled(true);
            Player player = e.getPlayer();
            ItemMeta meta = item.getItemMeta();
            PersistentDataContainer container = meta.getPersistentDataContainer();
            UUID id = container.get(TP_UUID, UUIDDataType.UUID);
            int size = container.getOrDefault(SIZE, PersistentDataType.INTEGER, 10);

            if (item.containsEnchantment(Enchantment.UNBREAKING)) {                                        // Active
                Location target = id == null ? null : locations.get(id);
                if (target == null || !target.isWorldLoaded()) {
                    player.playSound(player.getLocation(), Sound.BLOCK_LAVA_EXTINGUISH, 1.0f, 0.5f);
                    return;
                }
                int lvl = item.getEnchantmentLevel(Enchantment.UNBREAKING);
                if (item.getEnchantmentLevel(Enchantment.UNBREAKING) > 1) {
                    item.addUnsafeEnchantment(Enchantment.UNBREAKING, lvl - 1);
                } else {
                    item.setItemMeta(Utils.setLoreLine(meta, line, usedModifier));
                    item.removeEnchantment(Enchantment.UNBREAKING);
                }
                Hooks.ESS_HOOK.teleport(player, target);
            } else if (id != null) {
                ItemStack off = player.getInventory().getItemInOffHand();                                // Used
                if (player.isSneaking() && off.getType() == Material.COAL) {
                    boolean found = false;
                    for (ItemStack i : player.getInventory()) {
                        if (matter.isSimilar(i)) {
                            Utils.removeOne(i);
                            found = true;
                            break;
                        }
                    }
                    if (!found) return;
                    locations.remove(id);
                    locationsCfg.getYml().set(id.toString(), null);
                    locationsCfg.saveConfig();
                    container.remove(TP_UUID);
                    item.setItemMeta(Utils.setLoreLine(meta, line, unusedModifier));
                } else if (matter.isSimilar(off)) {
                    Utils.removeOne(off);
                    item.setItemMeta(Utils.setLoreLine(meta, line, modifier));
                    item.addUnsafeEnchantment(Enchantment.UNBREAKING, size);
                } else player.playSound(player.getLocation(), Sound.BLOCK_LAVA_EXTINGUISH, 1.0f, 0.5f);
            } else {                                                                                    // Unused
                boolean add = item.getAmount() > 1;
                if (add) {
                    item.subtract();
                    item = item.asOne();
                }
                do id = UUID.randomUUID();
                while (locations.containsKey(id));
                container.set(TP_UUID, UUIDDataType.UUID, id);
                locations.put(id, player.getLocation());
                locationsCfg.getYml().set(id.toString(), Utils.locationToString(player.getLocation()));
                locationsCfg.saveConfig();
                item.setItemMeta(Utils.setLoreLine(meta, line, modifier));
                item.addUnsafeEnchantment(Enchantment.UNBREAKING, size);
                if (add) player.getInventory().addItem(item);
            }
        }
    }

    private static boolean isRight(Action act) {
        return act == Action.RIGHT_CLICK_AIR || act == Action.RIGHT_CLICK_BLOCK;
    }

    @Override
    public int modifierLine(@Nullable ItemStack item) {
        if (item == null || item.getType() != Material.PAPER) return -1;
        ItemMeta meta = item.getItemMeta();
        if (!meta.getPersistentDataContainer().has(SIZE, PersistentDataType.INTEGER)) return -1;
        List<String> lore = Utils.getLore(meta);
        for (int line = 0; line < lore.size(); line++) {
            String s = lore.get(line);
            if (s.equals(modifier) || s.equals(unusedModifier) || s.equals(usedModifier)) return line;
        }
        return -1;
    }

    @Override
    public void setupItem(@NotNull ItemStack item) {
        setupItem(item, 10);
    }

    @Override
    public @NotNull ItemStack setupItem(@NotNull ItemStack item, double value) {
        if (value < 1)
            return matter.asQuantity(item.getAmount());
        ItemMeta meta = item.getItemMeta();
        Utils.setLoreLine(meta, 0, unusedModifier);
        meta.getPersistentDataContainer().set(SIZE, PersistentDataType.INTEGER, (int) value);
        item.setItemMeta(meta);
        return item;
    }
}
