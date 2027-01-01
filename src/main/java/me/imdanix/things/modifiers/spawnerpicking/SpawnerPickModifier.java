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

package me.imdanix.things.modifiers.spawnerpicking;

import me.imdanix.things.DaniThings;
import me.imdanix.things.configuration.Configurable;
import me.imdanix.things.modifiers.Modifier;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

import static me.imdanix.things.modifiers.spawnerpicking.SpawnerSetting.setSpawner;
import static me.imdanix.things.utils.Utils.*;

public class SpawnerPickModifier extends Modifier {

    private String modifier;
    private boolean oneUse;

    public SpawnerPickModifier(DaniThings plugin) {
        super(plugin, "spawner_pick");
    }

    @Override
    public void loadModifier(@NotNull ConfigurationSection cfg) {
        this.modifier = clr(cfg.getString("modifier"));
        this.oneUse = cfg.getBoolean("one_use");
        SpawnerSetting.generateSettings(Configurable.section(cfg, "mobs"));
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent e) {
        Block b = e.getBlockPlaced();
        if (b.getType() != Material.SPAWNER) return;
        setSpawner(b, getLore(e.getItemInHand()));
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onBlockBreak(BlockBreakEvent e) {
        if (!this.isEnabled())
            return;
        Player p = e.getPlayer();
        Block bl = e.getBlock();

        ItemStack is = p.getInventory().getItemInMainHand();

        if (bl.getType() == Material.SPAWNER && modifierLine(is) > -1) {
            if (oneUse) {
                ItemMeta im = is.getItemMeta();
                List<String> lore = getLore(im);
                lore.remove(modifier);
                setLore(im, lore);
                is.setItemMeta(im);
            }
            is.damage(oneUse ? 1 : 10, p);
            CreatureSpawner cs = (CreatureSpawner) bl.getState();
            ItemStack drop = SpawnerSetting.generateItem(cs.getSpawnedType());
            if (drop != null) {
                e.setCancelled(true);
                bl.getWorld().dropItem(bl.getLocation().add(0.5, 0.5, 0.5), drop);
                bl.setType(Material.AIR);
            }
        }
    }

    @Override
    public int modifierLine(@Nullable ItemStack item) {
        return findLine(item, modifier);
    }

    @Override
    public void setupItem(@NotNull ItemStack item) {
        addLore(item, modifier);
    }
}
