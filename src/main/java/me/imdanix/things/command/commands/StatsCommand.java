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

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import me.imdanix.things.command.FailInfo;
import me.imdanix.things.configuration.ConfigurableCommand;
import me.imdanix.things.configuration.SimpleConfiguration;
import me.imdanix.things.hooks.Hooks;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

import static me.imdanix.things.utils.Utils.clr;

public class StatsCommand extends ConfigurableCommand {
    private List<String> stats;

    public StatsCommand(SimpleConfiguration config) {
        super(config, "stats", "&a/stats [игрок] &7- Узнать статистику свою или &eигрока");
    }

    @Override
    public void load(@NotNull ConfigurationSection cfg) {
        this.stats = clr(cfg.getStringList("list"));
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return literal()
                .executes(this::showSelf)
                .then(Commands.argument("player", ArgumentTypes.player())
                        .requires(source -> source.getSender().hasPermission("danithings.command.stats.other"))
                        .executes(this::showOther))
                .build();
    }

    private int showSelf(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();
        if (!(sender instanceof Player p)) {
            return failed(sender, FailInfo.NO_CONSOLE);
        }
        stats.forEach(l -> sender.sendMessage(Hooks.PAPI_HOOK.setPlaceholders(p, l)));
        return SINGLE_SUCCESS;
    }

    private int showOther(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSender sender = ctx.getSource().getSender();
        Player p = ctx.getArgument("player", PlayerSelectorArgumentResolver.class)
                .resolve(ctx.getSource())
                .getFirst();
        stats.forEach(l -> sender.sendMessage(clr(Hooks.PAPI_HOOK.setPlaceholders(p, l))));
        return SINGLE_SUCCESS;
    }
}
