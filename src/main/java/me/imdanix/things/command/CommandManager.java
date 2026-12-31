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
import me.imdanix.things.command.commands.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CommandManager {
    private final List<Command> commands = new ArrayList<>();

    public CommandManager() {
        commands.add(new GetuuidCommand());
        commands.add(new ModifierCommand());
        commands.add(new MechanismCommand());
        commands.add(new StatsCommand());
        commands.add(new BastardCommand());
        commands.add(new SilentkickCommand());
        commands.add(new MapCommand());
        commands.add(new DanithingsCommand(Collections.unmodifiableList(commands)));
    }

    public void register(Commands registrar) {
        for (Command command : commands) {
            registrar.register(command.build(), command.getDescription());
        }
    }
}
