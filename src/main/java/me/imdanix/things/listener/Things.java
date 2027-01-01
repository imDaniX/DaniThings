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

import com.destroystokyo.paper.MaterialTags;
import me.imdanix.things.DaniThings;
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
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.BlockInventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.net.InetSocketAddress;
import java.util.Locale;

public class Things extends ConfigurableListener {
    private boolean fireworkDamage, pvpStatistic, overEnchant, colorRename, protectStands, protectFrames, protectSpawners;
    private double overEnchantStopper, overEnchantSilverfish;

    public Things(DaniThings plugin) {
        super(plugin, "things");
    }

    @Override
    public void load(@NotNull ConfigurationSection cfg) {
        fireworkDamage = cfg.getBoolean("firework_damage", true);
        pvpStatistic = cfg.getBoolean("pvp_statistic", true);
        overEnchant = cfg.getBoolean("over_enchant", true);
        overEnchantStopper = cfg.getDouble("over_enchant_stopper", 5);
        overEnchantSilverfish = cfg.getDouble("over_enchant_silverfish", 10);
        colorRename = cfg.getBoolean("disallow_colored_rename", false);
        protectFrames = cfg.getBoolean("protect_frames", true);
        protectStands = cfg.getBoolean("protect_stands", true);
        protectSpawners = cfg.getBoolean("protect_spawners", true);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onBlockBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        ItemStack item = event.getPlayer().getInventory().getItemInMainHand();
        if (overEnchantStopper > 0 && Utils.checkEnchant(item, Enchantment.EFFICIENCY, 5)) {
            if (Rnd.nextDouble(100) >= overEnchantStopper || block.getState(false) instanceof BlockInventoryHolder) return;
            event.setDropItems(false);
            Location loc = event.getBlock().getLocation();
            if (Rnd.nextDouble(100) < overEnchantSilverfish) loc.getWorld().spawn(loc, Silverfish.class);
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

    @EventHandler(ignoreCancelled = true)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (!protectSpawners) return;
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getClickedBlock() == null || event.getClickedBlock().getType() != Material.SPAWNER) return;

        ItemStack item = event.getItem();
        if (item == null || !MaterialTags.SPAWN_EGGS.isTagged(item)) return;

        String materialName = item.getType().name().toLowerCase(Locale.ROOT);

        if (event.getPlayer().hasPermission("danithings.spawner." + materialName)) {
            event.setCancelled(true);
        }
    }
}
