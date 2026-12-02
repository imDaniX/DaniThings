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

package me.imdanix.things.listener;

import me.imdanix.things.configuration.ConfigurableListener;
import me.imdanix.things.events.PlayerDamageEntityEvent;
import me.imdanix.things.utils.Rnd;
import me.imdanix.things.utils.Utils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.vehicle.VehicleExitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.net.InetSocketAddress;

public class Things extends ConfigurableListener {
    private boolean fireworkDamage, pvpStatistic, overEnchant, overEnchantStopper, overEnchantSilverfish,
            colorRename, minecartDrop, protectStands, protectFrames;

    public Things() {
        super("things");
    }

    @Override
    public void load(@NotNull ConfigurationSection cfg) {
        fireworkDamage = cfg.getBoolean("firework_damage", true);
        pvpStatistic = cfg.getBoolean("pvp_statistic", true);
        overEnchant = cfg.getBoolean("over_enchant", true);
        overEnchantStopper = cfg.getBoolean("over_enchant_stopper", true);
        overEnchantSilverfish = cfg.getBoolean("over_enchant_silverfish", true);
        colorRename = cfg.getBoolean("disallow_colored_rename", false);
        minecartDrop = cfg.getBoolean("minecart_drop", false);
        protectFrames = cfg.getBoolean("protect_frames", true);
        protectStands = cfg.getBoolean("protect_stands", true);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onStand(VehicleExitEvent event) {
        if (!minecartDrop) return;
        if (event.getExited().getType() == EntityType.PLAYER && event.getVehicle().getType() == EntityType.MINECART) {
            event.getVehicle().remove();
            ((Player) event.getExited()).getInventory().addItem(new ItemStack(Material.MINECART));
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onBlockBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        ItemStack item = event.getPlayer().getInventory().getItemInMainHand();
        if (overEnchantStopper && Utils.checkEnchant(item, Enchantment.EFFICIENCY, 5)) {
            if (Tag.SHULKER_BOXES.isTagged(block.getType()) || Rnd.nextDouble() > 0.05) return;
            event.setDropItems(false);
            Location loc = event.getBlock().getLocation();
            if (overEnchantSilverfish && Rnd.nextDouble() > 0.9) loc.getWorld().spawn(loc, Silverfish.class);
            loc.getWorld().playSound(loc, Sound.ENTITY_GHAST_DEATH, SoundCategory.BLOCKS, 0.2f, 1);
            loc.getWorld().spawnParticle(Particle.LARGE_SMOKE, loc, 6, 0.3, 0.3, 0.3, 0.04);
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onEntityFight(EntityDamageByEntityEvent event) {
        if (!fireworkDamage)
            return;
        if (event.getDamager() instanceof Firework) {
            Entity entity = event.getEntity();
            if (!(entity instanceof Monster) || !((LivingEntity) entity).isGliding())
                event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        ItemStack item1 = event.getInventory().getItem(0);
        ItemStack result = event.getResult();
        if (item1 == null || result == null) return;

        Component name = item1.getItemMeta().displayName();
        if (!colorRename && name != null && LegacyComponentSerializer.legacySection().serialize(name).startsWith("§")) {
            ItemMeta meta = result.getItemMeta();
            meta.displayName(name);
            result.setItemMeta(meta);
        }

        ItemStack item2 = event.getInventory().getItem(1);
        if (overEnchant && item2 != null && item2.getType() == Material.ENCHANTED_BOOK) {
            EnchantmentStorageMeta book = (EnchantmentStorageMeta) item2.getItemMeta();
            if (Utils.getLore(book).contains("§7Неразрушимость")) {
                if (result.getType().isAir()) {
                    result = item1.clone();
                    if (event.getView().getRepairCost() <= 0)
                        event.getView().setRepairCost(1);
                }
                ItemMeta temp = result.getItemMeta();
                temp.setUnbreakable(!temp.isUnbreakable());
                result.setItemMeta(temp);
            }
            if (!result.getType().isAir()) {
                if (Utils.checkEnchant(book, Enchantment.EFFICIENCY, 5))
                    result.addUnsafeEnchantment(Enchantment.EFFICIENCY, book.getStoredEnchantLevel(Enchantment.EFFICIENCY));
                if (Utils.checkEnchant(book, Enchantment.FORTUNE, 3))
                    result.addUnsafeEnchantment(Enchantment.FORTUNE, book.getStoredEnchantLevel(Enchantment.FORTUNE));
            }
            event.setResult(result);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerDeath(PlayerDeathEvent e) {
        if (!pvpStatistic) return;
        Player p = e.getEntity();
        Player killer = p.getKiller();
        if (killer == null) return;
        InetSocketAddress killerAddress = killer.getAddress();
        InetSocketAddress victimAddress = p.getAddress();
        if (
                killerAddress != null && victimAddress != null &&
                killerAddress.getAddress().equals(victimAddress.getAddress())
        ) {
            int kills = killer.getStatistic(Statistic.PLAYER_KILLS);
            killer.setStatistic(Statistic.PLAYER_KILLS, kills > 1 ? kills - 2 : 0);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityDamage(EntityDamageByEntityEvent event) {
        if (!protectStands) return;
        if (event.getEntityType() == EntityType.ARMOR_STAND) {
            EntityDamageEvent.DamageCause cause = event.getCause();
            if (cause == EntityDamageEvent.DamageCause.ENTITY_EXPLOSION ||
                    cause == EntityDamageEvent.DamageCause.BLOCK_EXPLOSION ||
                    cause == EntityDamageEvent.DamageCause.PROJECTILE)
                event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onHangingDestroy(HangingBreakByEntityEvent event) {
        if (!protectFrames) return;
        if (event.getRemover().getType() != EntityType.PLAYER)
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent e) {
        if (e.getDamager() instanceof Player && e.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK) {
            PlayerDamageEntityEvent pE = new PlayerDamageEntityEvent((Player) e.getDamager(), e.getEntity(), e.getDamage(), e.isCancelled());
            Bukkit.getPluginManager().callEvent(pE);
            e.setDamage(pE.getDamage());
            e.setCancelled(pE.isCancelled());
        }
    }
}
