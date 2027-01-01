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

package me.imdanix.things.modifiers.itemsaver;

import me.imdanix.things.DaniThings;
import me.imdanix.things.modifiers.Modifier;
import me.imdanix.things.modifiers.Scalable;
import me.imdanix.things.utils.Rnd;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

import static me.imdanix.things.utils.Utils.*;

public class SavingModifier extends Modifier implements Scalable {

    private final Map<UUID, Set<SavedItem>> players = new HashMap<>();
    private String modifier, replacedModifier;
    private boolean percentUsage;

    public SavingModifier(DaniThings plugin) {
        super(plugin, "item_saver");
    }

    @Override
    public void loadModifier(@NotNull ConfigurationSection cfg) {
        init(cfg.getString("modifier"), cfg.getBoolean("percent_usage"));
    }

    private void init(String modifier, boolean percentUsage) {
        this.modifier = clr(modifier);
        this.replacedModifier = this.modifier.replace("{chance}", "%");
        this.percentUsage = percentUsage;
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onDeath(PlayerDeathEvent e) {
        List<ItemStack> drops = e.getDrops();
        Player player = e.getEntity();
        Inventory inv = player.getInventory();
        Set<SavedItem> items = new HashSet<>();
        int slot = 0;
        for (ItemStack item : inv.getContents()) {
            int line = modifierLine(item);
            if (line > -1 && (!percentUsage || Rnd.nextDouble(100) < getDouble(getLore(item).get(line), true))) {
                items.add(new SavedItem(item, slot));
                drops.remove(item);
            }
            slot++;
        }
        if (items.isEmpty()) return;
        players.put(player.getUniqueId(), items);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onRespawn(PlayerRespawnEvent e) {
        Player p = e.getPlayer();
        Set<SavedItem> items = players.remove(p.getUniqueId());
        if (items != null) {
            Inventory inv = p.getInventory();
            items.forEach(i -> inv.setItem(i.getSlot(), i));
        }
    }

    @Override
    public int modifierLine(@Nullable ItemStack item) {
        return percentUsage ? findPercentLine(item, replacedModifier) : findLine(item, modifier);
    }

    @Override
    public void setupItem(@NotNull ItemStack item) {
        addLore(item, modifier.replace("{chance}", "100%"));
    }

    @Override
    public @NotNull ItemStack setupItem(@NotNull ItemStack item, double percent) {
        addLore(item, modifier.replace("{chance}", percent + "%"));
        return item;
    }
}
