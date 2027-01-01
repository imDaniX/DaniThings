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

import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import me.imdanix.things.Automessages;
import me.imdanix.things.command.Command;
import me.imdanix.things.configuration.SimpleConfiguration;
import org.bukkit.command.CommandSender;

import java.util.List;

import static me.imdanix.things.utils.Utils.clr;

public class DanithingsCommand extends Command {
    private static final String HEADER = clr("&6DaniThings by imDaniX just for fun.");
    private static final String RELOAD_INFO = clr("&a/danithings reload &7- Перезагрузить файл конфигураций.");

    private final SimpleConfiguration config;
    private final Automessages automessages;
    private final List<Command> commands;

    public DanithingsCommand(
            SimpleConfiguration config,
            Automessages automessages,
            List<Command> commands
    ) {
        super("danithings", "&a/danithings &7- Открыть список команд плагина.");
        this.config = config;
        this.automessages = automessages;
        this.commands = commands;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return literal()
                .executes(ctx -> {
                    CommandSender sender = ctx.getSource().getSender();
                    sender.sendMessage(HEADER);
                    if (sender.hasPermission("danithings.command.reload")) {
                        sender.sendMessage(RELOAD_INFO);
                    }
                    for (Command command : commands) {
                        if (command.canUse(sender)) {
                            sender.sendMessage(command.getDescription());
                        }
                    }
                    return SINGLE_SUCCESS;
                })
                .then(Commands.literal("reload")
                        .requires(source -> source.getSender().hasPermission("danithings.command.reload"))
                        .executes(ctx -> {
                            config.reloadConfig();
                            automessages.reload();
                            ctx.getSource().getSender().sendMessage(clr("&b&lDaniThings>&r Плагин был &aуспешно&f перезагружен."));
                            return SINGLE_SUCCESS;
                        }))
                .build();
    }
}
