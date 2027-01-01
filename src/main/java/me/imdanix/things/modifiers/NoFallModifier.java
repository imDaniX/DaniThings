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
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import static me.imdanix.things.utils.Utils.*;

public class NoFallModifier extends Modifier implements Scalable {
    private boolean percentUsage;
    private EquipmentSlot slot;
    private String modifier, replacedModifier;

    public NoFallModifier(DaniThings plugin) {
        super(plugin, "no_fall");
    }

    @Override
    public void loadModifier(@NotNull ConfigurationSection cfg) {
        this.modifier = clr(cfg.getString("modifier"));
        this.replacedModifier = modifier.replace("{value}", "%");
        this.slot = EquipmentSlot.valueOf(cfg.getString("slot", "FEET").toUpperCase());
        this.percentUsage = cfg.getBoolean("percent_usage");
    }

    @EventHandler(ignoreCancelled = true)
    public void onFall(EntityDamageEvent e) {
        if (!isEnabled() || e.getEntityType() != EntityType.PLAYER || e.getCause() != EntityDamageEvent.DamageCause.FALL)
            return;
        ItemStack item;
        PlayerInventory inv = ((Player) e.getEntity()).getInventory();
        item = switch (slot) {
            case HEAD -> inv.getHelmet();
            case CHEST -> inv.getChestplate();
            case LEGS -> inv.getLeggings();
            case FEET -> inv.getBoots();
            case HAND -> inv.getItemInMainHand();
            case OFF_HAND -> inv.getItemInOffHand();
            default -> null;
        };
        int line = modifierLine(item);
        if (line < 0) return;
        if (percentUsage) {
            double reduction = getDouble(getLore(item).get(line), true);
            e.setDamage(e.getDamage() * Math.max(0, 100 - reduction) / 100);
        } else {
            e.setDamage(0);
        }
    }

    @Override
    public int modifierLine(@Nullable ItemStack item) {
        return percentUsage ? findPercentLine(item, replacedModifier) : findLine(item, modifier);
    }

    @Override
    public void setupItem(@NotNull ItemStack item) {
        addLore(item, modifier.replace("{value}", "100%"));
    }

    @Override
    public @NotNull ItemStack setupItem(@NotNull ItemStack item, double percent) {
        addLore(item, modifier.replace("{value}", percent + "%"));
        return item;
    }
}
