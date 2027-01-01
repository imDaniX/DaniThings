package me.imdanix.things.command.commands;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import me.imdanix.things.command.Command;
import me.imdanix.things.command.FailInfo;
import me.imdanix.things.mechanisms.Mechanisms;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import static me.imdanix.things.utils.Utils.clr;

public class MechanismCommand extends Command {
    public MechanismCommand() {
        super("mechanism", "&a/mechanism <filter|pump> &7- Пометить &eраздатчик/выбрасыватель&7 как механизм.");
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return literal()
                .executes(ctx -> {
                    ctx.getSource().getSender().sendMessage(getDescription());
                    return SINGLE_SUCCESS;
                })
                .then(Commands.literal("filter")
                        .executes(ctx -> apply(ctx, "filter", Mechanisms.FILTER_KEY)))
                .then(Commands.literal("pump")
                        .executes(ctx -> apply(ctx, "pump", Mechanisms.PIPE_PUMP_KEY)))
                .build();
    }

    private int apply(
            CommandContext<CommandSourceStack> ctx,
            String type,
            NamespacedKey key
    ) {
        CommandSender sender = ctx.getSource().getSender();
        if (!(sender instanceof Player player)) {
            return failed(sender, FailInfo.NO_CONSOLE);
        }

        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.isEmpty()) {
            return failed(sender, FailInfo.EMPTY_HAND);
        }
        if (!Mechanisms.isMechanismBlock(item.getType())) {
            sender.sendMessage(clr("&c&lОшибка>&r Возьмите раздатчик или выбрасыватель в основную руку."));
            return 0;
        }

        if (Boolean.TRUE.equals(item.getPersistentDataContainer().get(key, PersistentDataType.BOOLEAN))) {
            sender.sendMessage(clr("&b&lMechanisms>&r Предмет уже помечен как &e" + type + "&f."));
            return 0;
        }

        item.editPersistentDataContainer(pdc -> pdc.set(key, PersistentDataType.BOOLEAN, true));
        player.getInventory().setItemInMainHand(item);
        sender.sendMessage(clr("&b&lMechanisms>&r Предмет помечен как &a" + type + "&f."));
        return SINGLE_SUCCESS;
    }
}
