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

package me.imdanix.things.command.commands;

import me.imdanix.things.command.FailInfo;
import me.imdanix.things.configuration.ConfigurableCommand;
import me.imdanix.things.listener.Bastard;
import me.imdanix.things.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;

import java.util.List;

import static me.imdanix.things.utils.Utils.clr;

public class BastardCommand extends ConfigurableCommand {
    private static final PotionEffect GLOW = new PotionEffect(
            PotionEffectType.GLOWING,
            2400,
            0
    );

    private List<String> commands, location, locationCommands;
    private String broadcast, broadcastReason;

    public BastardCommand() {
        super("bastard", "&a/bastard <игрок> &7- Посмотреть где находится игрок на данный момент.");
    }

    @Override
    public void load(@NotNull ConfigurationSection cfg) {
        this.commands = cfg.getStringList("commands");
        this.location = clr(cfg.getStringList("location"));
        this.locationCommands = cfg.getStringList("location_commands");
        this.broadcast = clr(cfg.getString("broadcast"));
        this.broadcastReason = clr(cfg.getString("broadcast_reason"));
    }

    @Override
    public void execCommand(CommandSender sender, String[] args) {
        if (!sender.hasPermission("danithings.command.bastard")) {
            failed(sender, FailInfo.NO_PERMISSION);
            return;
        }
        if (args.length < 1) {
            failed(sender, FailInfo.WRONG_ARG);
            return;
        }
        if (args.length == 1) {
            if (!sender.hasPermission("danithings.command.bastard.show")) {
                failed(sender, FailInfo.NO_PERMISSION);
                return;
            }
            Player p = Bukkit.getPlayerExact(args[0]);
            if (p == null) {
                failed(sender, FailInfo.OFFLINE_PLAYER);
                return;
            }
            if (!Bastard.isBastard(p)) {
                sender.sendMessage(clr("&cОшибка>&f Данный игрок не является бастардом!"));
                sender.sendMessage(getDescription());
                return;
            }
            p.addPotionEffect(GLOW);
            Location loc = p.getLocation();
            String x = Integer.toString(loc.getBlockX());
            String y = Integer.toString(loc.getBlockY());
            String z = Integer.toString(loc.getBlockZ());
            String world = loc.getWorld().getName();
            location.forEach(line -> sender.sendMessage(line
                    .replace("{player}", p.getName())
                    .replace("{x}", x)
                    .replace("{y}", y)
                    .replace("{z}", z)
                    .replace("{world}", world)));
            locationCommands.forEach(c -> Bukkit.dispatchCommand(
                    Bukkit.getConsoleSender(),
                    c.replace("{player}", p.getName())
                            .replace("{sender}", sender.getName())
                            .replace("{x}", x)
                            .replace("{y}", y)
                            .replace("{z}", z)
                            .replace("{world}", world)
            ));
        } else {
            if (!sender.hasPermission("danithings.command.bastard.set")) {
                failed(sender, FailInfo.NO_PERMISSION);
                return;
            }
            int hours;
            try {
                hours = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                hours = 0;
            }
            if (hours <= 0) {
                sender.sendMessage(clr("&a/bastard <игрок> <часы> [причина] &7 - Выдать &eигроку&7 бастарда на некоторое &eвремя&f."));
                return;
            }
            Player p = Bukkit.getPlayerExact(args[0]);
            if (p == null)
                sender.sendMessage(clr("&cПредупреждение>&f Данный игрок в настоящее время оффлайн."));
            String name = p == null ? args[0] : p.getName();
            String hoursText = Integer.toString(hours);
            commands.forEach(c -> Bukkit.dispatchCommand(
                    Bukkit.getConsoleSender(),
                    c.replace("{player}", name).replace("{hours}", hoursText)
            ));
            if (args.length == 2) {
                if (!broadcast.isEmpty())
                    Utils.broadcast(broadcast
                            .replace("{player}", name)
                            .replace("{hours}", hoursText));
            } else {
                args[0] = "";
                args[1] = "";
                if (!broadcastReason.isEmpty())
                    Utils.broadcast(broadcastReason
                            .replace("{player}", name)
                            .replace("{hours}", hoursText)
                            .replace("{reason}", clr(String.join(" ", args).substring(2))));
            }
        }
    }
}
