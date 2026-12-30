package me.imdanix.things.command.commands;

import me.imdanix.things.command.Command;
import me.imdanix.things.command.FailInfo;
import me.imdanix.things.mechanisms.Mechanisms;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.Locale;

import static me.imdanix.things.utils.Utils.clr;

public class MechanismCommand extends Command {
    public MechanismCommand() {
        super("mechanism", "&a/mechanism <filter|pump> &7- Пометить &eраздатчик/выбрасыватель&7 как механизм.");
    }

    @Override
    public void execCommand(CommandSender sender, String[] args) {
        if (!sender.hasPermission("danithings.command.mechanism")) {
            failed(sender, FailInfo.NO_PERMISSION);
            return;
        }
        if (!(sender instanceof Player player)) {
            failed(sender, FailInfo.NO_CONSOLE);
            return;
        }
        if (args.length == 0) {
            sender.sendMessage(getDescription());
            return;
        }

        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.isEmpty()) {
            failed(sender, FailInfo.EMPTY_HAND);
            return;
        }
        if (!Mechanisms.isMechanismBlock(item.getType())) {
            sender.sendMessage(clr("&c&lОшибка>&f Возьмите раздатчик или выбрасыватель в основную руку."));
            return;
        }

        String type = args[0].toLowerCase(Locale.ROOT);
        NamespacedKey key = switch (type) {
            case "filter" -> Mechanisms.FILTER_KEY;
            case "pump" -> Mechanisms.PIPE_PUMP_KEY;
            default -> null;
        };
        if (key == null) {
            failed(sender, FailInfo.WRONG_ARG);
            return;
        }

        if (Boolean.TRUE.equals(item.getPersistentDataContainer().get(key, PersistentDataType.BOOLEAN))) {
            sender.sendMessage(clr("&bMechanisms>&f Предмет уже помечен как &e" + type + "&f."));
            return;
        }

        item.editPersistentDataContainer(pdc -> pdc.set(key, PersistentDataType.BOOLEAN, true));
        player.getInventory().setItemInMainHand(item);
        sender.sendMessage(clr("&bMechanisms>&f Предмет помечен как &a" + type + "&f."));
    }
}
