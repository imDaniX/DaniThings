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

package me.imdanix.things.modifiers.hottouch;

import me.imdanix.things.DaniThings;
import me.imdanix.things.configuration.Configurable;
import me.imdanix.things.events.PlayerDamageEntityEvent;
import me.imdanix.things.modifiers.Modifier;
import me.imdanix.things.modifiers.Scalable;
import me.imdanix.things.utils.Rnd;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import static me.imdanix.things.utils.Utils.*;

public class HotTouchModifier extends Modifier implements Scalable {
    private String modifier, replacedModifier;
    private int fireMobs;
    private boolean percentUsage;

    public HotTouchModifier(DaniThings plugin) {
        super(plugin, "hot_touch");
    }

    @Override
    public void loadModifier(@NotNull ConfigurationSection cfg) {
        this.modifier = clr(cfg.getString("modifier"));
        this.replacedModifier = this.modifier.replace("{chance}", "%");
        this.fireMobs = cfg.getInt("fire_mobs");
        this.percentUsage = cfg.getBoolean("percent_usage");
        HotItem.generateItems(Configurable.section(cfg, "blocks"));
    }

    @EventHandler(ignoreCancelled = true)
    public void onAttack(PlayerDamageEntityEvent e) {
        if (!isEnabled() || fireMobs == 0 || e.getDamage() < 4)
            return;
        if (modifierLine(e.getPlayer().getInventory().getItemInMainHand()) > -1)
            e.getDamaged().setFireTicks(fireMobs);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onBlockBreak(BlockBreakEvent e) {
        if (!(isEnabled() && e.isDropItems()))
            return;
        Block block = e.getBlock();
        ItemStack is = e.getPlayer().getInventory().getItemInMainHand();
        int line = modifierLine(is);
        if (line > -1) {
            HotItem item = HotItem.getHotItem(block.getType());
            if (item != null) {
                if (percentUsage && getDouble(getLore(is).get(line), true) < Rnd.nextDouble() * 100)
                    return;
                ItemStack drop = item.generateItem();
                e.setDropItems(false);
                if (item.isFortuneAffects())
                    drop.setAmount(fortunedAmount(drop.getAmount(), is.getEnchantmentLevel(Enchantment.FORTUNE)));
                block.getWorld().dropItem(block.getLocation().add(0.5, 0.5, 0.5), drop);
            }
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

    private static int fortunedAmount(int amount, int level) {
        if (level <= 0)
            return amount;
        int bonus = Math.max(0, Rnd.nextInt(level + 2) - 1);
        return amount * (bonus + 1);
    }
}
