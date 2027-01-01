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

package me.imdanix.things.command;

import io.papermc.paper.command.brigadier.Commands;
import me.imdanix.things.Automessages;
import me.imdanix.things.DaniThings;
import me.imdanix.things.command.commands.*;
import me.imdanix.things.configuration.SimpleConfiguration;
import me.imdanix.things.modifiers.Modifier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class CommandManager {
    private final List<Command> commands = new ArrayList<>();

    public CommandManager(
            DaniThings plugin,
            Automessages automessages,
            Map<String, Modifier> modifiers
    ) {
        SimpleConfiguration config = plugin.config();
        commands.add(new GetuuidCommand());
        commands.add(new ModifierCommand(modifiers));
        commands.add(new MechanismCommand());
        commands.add(new StatsCommand(config));
        commands.add(new BastardCommand(config));
        commands.add(new SilentkickCommand());
        commands.add(new MapCommand(config));
        commands.add(new AutomessagesCommand(config, automessages));
        commands.add(new DanithingsCommand(config, automessages, Collections.unmodifiableList(commands)));
    }

    public void register(Commands registrar) {
        for (Command command : commands) {
            registrar.register(command.build(), command.getDescription(), command.getAliases());
        }
    }
}
