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

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import me.imdanix.things.command.Command;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static me.imdanix.things.utils.Utils.clr;

public class GetuuidCommand extends Command {
    public GetuuidCommand() {
        super("getuuid", "&a/getuuid <игрок> &7- Получить UUID &eигрока&7.");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return literal()
                .then(Commands.argument("player", StringArgumentType.word())
                        .suggests(Command::suggestPlayers)
                        .executes(this::execute))
                .build();
    }

    private int execute(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();
        String id = getUUID(StringArgumentType.getString(ctx, "player")).toString();
        if (sender instanceof Player) {
            sender.sendMessage(clr("&b&lGetUUID>&r Нажмите &eшифт+лкм&f по надписи ниже, чтобы ввести её в чат"));
            sender.sendMessage(Component.text(id).insertion(id));
        } else {
            sender.sendMessage(id);
        }
        return SINGLE_SUCCESS;
    }

    private static UUID getUUID(String p) {
        Player player = Bukkit.getServer().getPlayer(p);
        if (player == null) {
            OfflinePlayer offPlayer = Bukkit.getOfflinePlayer(p);
            return getUUID(offPlayer);
        } else return player.getUniqueId();
    }

    private static UUID getUUID(OfflinePlayer player) {
        if (Bukkit.getOnlineMode()) {
            return UUID.nameUUIDFromBytes(("OfflinePlayer:" + player.getName()).getBytes(StandardCharsets.UTF_8));
        }
        return player.getUniqueId();
    }
}
