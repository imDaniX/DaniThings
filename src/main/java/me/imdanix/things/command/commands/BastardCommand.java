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

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import me.imdanix.things.command.Command;
import me.imdanix.things.command.FailInfo;
import me.imdanix.things.configuration.ConfigurableCommand;
import me.imdanix.things.configuration.SimpleConfiguration;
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
import org.jetbrains.annotations.Nullable;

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

    public BastardCommand(SimpleConfiguration config) {
        super(config, "bastard", "&a/bastard <игрок> &7- Посмотреть где находится игрок на данный момент.");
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
    public LiteralCommandNode<CommandSourceStack> build() {
        return literal()
                .then(Commands.argument("player", StringArgumentType.word())
                        .suggests(Command::suggestPlayers)
                        .executes(this::show)
                        .then(Commands.argument("hours", IntegerArgumentType.integer(1))
                                .requires(source -> source.getSender().hasPermission("danithings.command.bastard.set"))
                                .executes(ctx -> set(ctx, null))
                                .then(Commands.argument("reason", StringArgumentType.greedyString())
                                        .executes(ctx -> set(ctx, StringArgumentType.getString(ctx, "reason"))))))
                .build();
    }

    private int show(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();
        if (!sender.hasPermission("danithings.command.bastard.show")) {
            return failed(sender, FailInfo.NO_PERMISSION);
        }
        String targetName = StringArgumentType.getString(ctx, "player");
        Player p = Bukkit.getPlayerExact(targetName);
        if (p == null) {
            return failed(sender, FailInfo.OFFLINE_PLAYER);
        }
        if (!Bastard.isBastard(p)) {
            sender.sendMessage(clr("&c&lОшибка>&r Данный игрок не является бастардом!"));
            sender.sendMessage(getDescription());
            return 0;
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
        return SINGLE_SUCCESS;
    }

    private int set(CommandContext<CommandSourceStack> ctx, @Nullable String reason) {
        CommandSender sender = ctx.getSource().getSender();
        String targetName = StringArgumentType.getString(ctx, "player");
        int hours = IntegerArgumentType.getInteger(ctx, "hours");
        Player p = Bukkit.getPlayerExact(targetName);
        if (p == null) {
            sender.sendMessage(clr("&c&lПредупреждение>&r Данный игрок в настоящее время оффлайн."));
        }
        String name = p == null ? targetName : p.getName();
        String hoursText = Integer.toString(hours);
        commands.forEach(c -> Bukkit.dispatchCommand(
                Bukkit.getConsoleSender(),
                c.replace("{player}", name).replace("{hours}", hoursText)
        ));
        if (reason == null) {
            if (!broadcast.isEmpty()) {
                Utils.broadcast(broadcast
                        .replace("{player}", name)
                        .replace("{hours}", hoursText));
            }
        } else if (!broadcastReason.isEmpty()) {
            Utils.broadcast(broadcastReason
                    .replace("{player}", name)
                    .replace("{hours}", hoursText)
                    .replace("{reason}", clr(reason)));
        }
        return SINGLE_SUCCESS;
    }
}
