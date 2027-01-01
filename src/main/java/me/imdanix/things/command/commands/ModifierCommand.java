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

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import me.imdanix.things.command.Command;
import me.imdanix.things.command.FailInfo;
import me.imdanix.things.modifiers.CommandModifier;
import me.imdanix.things.modifiers.Modifier;
import me.imdanix.things.modifiers.Scalable;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.ToIntBiFunction;

import static me.imdanix.things.utils.Utils.clr;

public class ModifierCommand extends Command {
    private final Map<String, Modifier> modifiers;

    public ModifierCommand(Map<String, Modifier> modifiers) {
        super("modifier", "&a/modifier <модификатор> [шанс] &7- Применить &eмодификатор&7 с определенным &eшансом&7&o(если возможно)&7 к предмету в руке.");
        this.modifiers = modifiers;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        LiteralArgumentBuilder<CommandSourceStack> root = literal()
                .executes(ctx -> {
                    CommandSender sender = ctx.getSource().getSender();
                    sender.sendMessage(getDescription());
                    sender.sendMessage(clr("&aСписок модификаторов:&f ") + String.join(", ", modifiers.keySet()));
                    return SINGLE_SUCCESS;
                });

        modifiers.forEach((id, mod) -> root.then(buildModifier(id, mod)));
        return root.build();
    }

    private LiteralArgumentBuilder<CommandSourceStack> buildModifier(String id, Modifier mod) {
        LiteralArgumentBuilder<CommandSourceStack> node = Commands.literal(id);
        if (mod instanceof CommandModifier commandModifier) {
            return node
                    .executes(ctx -> {
                        ctx.getSource().getSender().sendMessage(clr("&aСписок модификаторов:&f ") + String.join(", ", commandModifier.getIds()));
                        return SINGLE_SUCCESS;
                    })
                    .then(Commands.argument("id", StringArgumentType.word())
                            .suggests((ctx, builder) -> suggestCommandIds(commandModifier, builder))
                            .executes(ctx -> apply(ctx.getSource().getSender(), (player, item) -> {
                                if (!commandModifier.setupItem(item, StringArgumentType.getString(ctx, "id"))) {
                                    return failed(player, FailInfo.WRONG_ARG);
                                }
                                return SINGLE_SUCCESS;
                            })));
        }
        node.executes(ctx -> apply(ctx.getSource().getSender(), (player, item) -> {
            mod.setupItem(item);
            return SINGLE_SUCCESS;
        }));
        if (mod instanceof Scalable scalable) {
            node.then(Commands.argument("value", DoubleArgumentType.doubleArg(0))
                    .executes(ctx -> {
                        double value = DoubleArgumentType.getDouble(ctx, "value");
                        return apply(ctx.getSource().getSender(), (player, item) -> {
                            player.getInventory().setItemInMainHand(scalable.setupItem(item, value));
                            return SINGLE_SUCCESS;
                        });
                    }));
        }
        return node;
    }

    private int apply(CommandSender sender, ToIntBiFunction<Player, ItemStack> action) {
        if (!(sender instanceof Player player)) {
            return failed(sender, FailInfo.NO_CONSOLE);
        }
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getType().isAir()) {
            return failed(sender, FailInfo.EMPTY_HAND);
        }
        return action.applyAsInt(player, item);
    }

    private static CompletableFuture<Suggestions> suggestCommandIds(
            CommandModifier commandModifier,
            SuggestionsBuilder builder
    ) {
        String remaining = builder.getRemainingLowerCase();
        for (String commandId : commandModifier.getIds()) {
            if (commandId.toLowerCase(Locale.ROOT).startsWith(remaining)) {
                builder.suggest(commandId);
            }
        }
        return builder.buildFuture();
    }
}
