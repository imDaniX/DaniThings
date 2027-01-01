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

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

import static me.imdanix.things.utils.Utils.clr;

public abstract class Command {
    protected static final int SINGLE_SUCCESS = com.mojang.brigadier.Command.SINGLE_SUCCESS;
    private final String id;
    private final String description;
    private final List<String> aliases;

    public Command(String id, String description, String... aliases) {
        this.id = id;
        this.description = clr(description);
        this.aliases = List.of(aliases);
    }

    public String getDescription() {
        return description;
    }

    public List<String> getAliases() {
        return aliases;
    }

    public boolean canUse(CommandSender sender) {
        return sender.hasPermission("danithings.command." + id);
    }

    protected LiteralArgumentBuilder<CommandSourceStack> literal() {
        return Commands.literal(id)
                .requires(source -> canUse(source.getSender()));
    }

    protected int failed(CommandSender sender, FailInfo info) {
        sender.sendMessage(info.toString());
        sender.sendMessage(description);
        return 0;
    }

    protected static CompletableFuture<Suggestions> suggestPlayers(
            CommandContext<CommandSourceStack> ctx,
            SuggestionsBuilder builder
    ) {
        CommandSender sender = ctx.getSource().getSender();
        Player viewer = sender instanceof Player player ? player : null;
        String remaining = builder.getRemainingLowerCase();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (viewer != null && !viewer.canSee(player)) {
                continue;
            }
            String name = player.getName();
            if (name.toLowerCase(Locale.ROOT).startsWith(remaining)) {
                builder.suggest(name);
            }
        }
        return builder.buildFuture();
    }

    public abstract LiteralCommandNode<CommandSourceStack> build();
}
