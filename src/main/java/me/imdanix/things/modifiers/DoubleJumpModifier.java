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

import com.destroystokyo.paper.event.player.PlayerArmorChangeEvent;
import me.imdanix.things.DaniThings;
import org.bukkit.Bukkit;
import org.bukkit.Particle;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

import static me.imdanix.things.utils.Utils.addLore;
import static me.imdanix.things.utils.Utils.clr;

public class DoubleJumpModifier extends Modifier {
    private static final PotionEffect SPEED = new PotionEffect(PotionEffectType.SPEED, 40, 2);
    private static final PotionEffect JUMP = new PotionEffect(PotionEffectType.JUMP_BOOST, 60, 3, true);
    private static final Vector Y_VECTOR = new Vector(0, 0.8, 0);
    private final Set<UUID> wearing;
    private final Map<UUID, Long> lastJumps = new HashMap<>();
    private String modifier;

    public DoubleJumpModifier(DaniThings plugin) {
        super(plugin, "double_jump");
        wearing = new HashSet<>();
        Bukkit.getScheduler().scheduleSyncRepeatingTask(plugin, () -> {
            if (!isEnabled()) return;
            Iterator<UUID> iter = wearing.iterator();
            while (iter.hasNext()) {
                Player player = Bukkit.getPlayer(iter.next());
                if (player == null || modifierLine(player.getInventory().getBoots()) < 0) {
                    iter.remove();
                    continue;
                }
                player.addPotionEffect(JUMP);
            }
        }, 40, 40);
    }

    @EventHandler
    public void onWear(PlayerArmorChangeEvent event) {
        if (event.getSlot() != EquipmentSlot.FEET) return;
        updateWearing(event.getPlayer(), event.getNewItem());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        updateWearing(player, player.getInventory().getBoots());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        wearing.remove(event.getPlayer().getUniqueId());
        lastJumps.remove(event.getPlayer().getUniqueId());
    }

    private void updateWearing(Player player, ItemStack boots) {
        if (modifierLine(boots) > -1)
            wearing.add(player.getUniqueId());
        else wearing.remove(player.getUniqueId());
    }

    @EventHandler(ignoreCancelled = true)
    public void onShift(PlayerToggleSneakEvent event) {
        Player player = event.getPlayer();
        if (!event.isSneaking() || !isEnabled() || !wearing.contains(player.getUniqueId())) return;
        if (!player.getLocation().subtract(0, 0.1, 0).getBlock().getType().isSolid() && checkDelay(player)) {
            player.setVelocity(player.getVelocity().add(Y_VECTOR));
            player.addPotionEffect(SPEED);
            player.getWorld().spawnParticle(Particle.CLOUD, player.getLocation(), 10, 0.5, 0.1, 0.5, 0.1);
        }
    }

    private boolean checkDelay(Player player) {
        long now = System.currentTimeMillis();
        Long last = lastJumps.get(player.getUniqueId());
        if (last != null && now - last <= 2000)
            return false;
        lastJumps.put(player.getUniqueId(), now);
        return true;
    }

    @Override
    public void loadModifier(@NotNull ConfigurationSection cfg) {
        modifier = clr(cfg.getString("modifier"));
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
