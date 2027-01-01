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
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import static me.imdanix.things.utils.Utils.addLore;
import static me.imdanix.things.utils.Utils.clr;

public class ExpWithdrawModifier extends Modifier {

    private String modifier;
    private int minLevel;

    public ExpWithdrawModifier(DaniThings plugin) {
        super(plugin, "exp_withdraw");
    }

    @Override
    public void loadModifier(@NotNull ConfigurationSection cfg) {
        this.modifier = clr(cfg.getString("modifier"));
        this.minLevel = cfg.getInt("min_level");
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerInteract(PlayerInteractEvent e) {
        if (!isEnabled()) return;
        Player player = e.getPlayer();
        if (player.getLevel() >= minLevel && modifierLine(e.getItem()) > -1) {
            int xpOnLevel = (int) (player.getExp() * player.getExpToLevel());
            if (xpOnLevel > 10) player.giveExp(-10);
            else if (xpOnLevel == 10) player.setExp(0);
            else {
                int num = 10 - xpOnLevel;
                player.setExp(0.0f);
                player.setLevel(player.getLevel() - 1);
                float newXp = ((float) (player.getExpToLevel() - num) / (float) player.getExpToLevel());
                player.setExp(newXp);
            }
            player.getWorld().spawnEntity(player.getLocation(), EntityType.EXPERIENCE_BOTTLE);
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
