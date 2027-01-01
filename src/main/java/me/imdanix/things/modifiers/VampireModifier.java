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
import me.imdanix.things.events.PlayerDamageEntityEvent;
import me.imdanix.things.utils.Rnd;
import org.bukkit.Tag;
import org.bukkit.attribute.Attribute;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

import static me.imdanix.things.utils.Utils.addLore;
import static me.imdanix.things.utils.Utils.clr;

public class VampireModifier extends Modifier {

    private String modifier;
    private double chance, minDamage, heal;

    public VampireModifier(DaniThings plugin) {
        super(plugin, "vampire");
    }

    @Override
    public void loadModifier(@NotNull ConfigurationSection cfg) {
        this.modifier = clr(cfg.getString("modifier"));
        this.chance = cfg.getDouble("chance");
        this.minDamage = cfg.getDouble("min_damage");
        this.heal = cfg.getDouble("heal");
    }

    @EventHandler(ignoreCancelled = true)
    public void onAttack(PlayerDamageEntityEvent e) {
        if (!isEnabled())
            return;
        Player p = e.getPlayer();
        if (Tag.ENTITY_TYPES_UNDEAD.isTagged(e.getDamaged().getType()))
            return;
        if (modifierLine(p.getInventory().getItemInMainHand()) > -1 && Rnd.nextDouble() < chance && e.getDamage() >= minDamage) {
            double health = p.getHealth() + e.getDamage() * heal;
            p.setHealth(Math.min(health, Objects.requireNonNull(p.getAttribute(Attribute.MAX_HEALTH)).getValue()));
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
