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
import me.imdanix.things.utils.Rnd;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import static me.imdanix.things.utils.Utils.*;

public class ChancedDurabilityModifier extends Modifier implements Scalable {

    private String modifier, replacedModifier;

    public ChancedDurabilityModifier(DaniThings plugin) {
        super(plugin, "chanced_durability");
    }

    @Override
    public void loadModifier(@NotNull ConfigurationSection cfg) {
        this.modifier = clr(cfg.getString("modifier"));
        this.replacedModifier = this.modifier.replace("{chance}", "%");
    }

    @EventHandler(ignoreCancelled = true)
    public void onItemDamage(PlayerItemDamageEvent e) {
        if (!isEnabled()) return;
        ItemStack item = e.getItem();
        int line = modifierLine(item);
        if (line > -1) {
            double chance = getDouble(getLore(item).get(line), true);
            if (chance == 0)
                return;
            chance /= 100;
            int finalDamage = 0;
            for (int i = 0; i < e.getDamage(); i++)
                if (Rnd.nextDouble() > chance)
                    ++finalDamage;
            e.setDamage(finalDamage);
        }
    }

    @Override
    public int modifierLine(@Nullable ItemStack item) {
        return findPercentLine(item, replacedModifier);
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
