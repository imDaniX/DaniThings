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

import me.imdanix.things.command.Command;
import me.imdanix.things.command.FailInfo;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Arrays;

public class SilentkickCommand extends Command {
    public SilentkickCommand() {
        super("silentkick", "&a/silentkick <игрок> [причина]&7- Кикнуть &eигрока &7без объявлений.");
    }

    @Override
    public void execCommand(CommandSender sender, String[] args) {
        if (!sender.hasPermission("danithings.command.silentkick")) {
            failed(sender, FailInfo.NO_PERMISSION);
            return;
        }
        if (args.length == 0) {
            sender.sendMessage(getDescription());
            return;
        }
        for (Player pl : Bukkit.getOnlinePlayers()) {
            if (pl.getName().equalsIgnoreCase(args[0])) {
                if (args.length > 1) {
                    String reason = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
                    pl.kick(LegacyComponentSerializer.legacyAmpersand().deserialize(reason));
                } else pl.kick(Component.empty());
                return;
            }
        }
        failed(sender, FailInfo.OFFLINE_PLAYER);
    }
}
