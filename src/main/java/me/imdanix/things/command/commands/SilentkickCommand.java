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
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import me.imdanix.things.command.Command;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

public class SilentkickCommand extends Command {
    public SilentkickCommand() {
        super("silentkick", "&a/silentkick <игрок> [причина]&7- Кикнуть &eигрока &7без объявлений.");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return literal()
                .executes(ctx -> {
                    ctx.getSource().getSender().sendMessage(getDescription());
                    return SINGLE_SUCCESS;
                })
                .then(Commands.argument("player", ArgumentTypes.player())
                        .executes(ctx -> kick(ctx, null))
                        .then(Commands.argument("reason", StringArgumentType.greedyString())
                                .executes(ctx -> kick(ctx, StringArgumentType.getString(ctx, "reason")))))
                .build();
    }

    private int kick(
            CommandContext<CommandSourceStack> ctx,
            @Nullable String reason
    ) throws CommandSyntaxException {
        Player target = ctx.getArgument("player", PlayerSelectorArgumentResolver.class)
                .resolve(ctx.getSource())
                .getFirst();
        if (reason != null) {
            target.kick(LegacyComponentSerializer.legacyAmpersand().deserialize(reason));
        } else {
            target.kick(Component.empty());
        }
        return SINGLE_SUCCESS;
    }
}
