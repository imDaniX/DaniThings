package me.imdanix.things.command.commands;

import me.imdanix.things.command.FailInfo;
import me.imdanix.things.configuration.ConfigurableCommand;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

import static me.imdanix.things.utils.Utils.clr;

public class MapCommand extends ConfigurableCommand {
    private String url = "";
    private String message = "";
    private String restrictedMessage = "";
    private boolean whitelist;
    private Set<String> worlds = Set.of();

    public MapCommand() {
        super("map", "&a/map &7- Получить ссылку на веб-карту с вашими координатами.");
    }

    @Override
    public void load(@NotNull ConfigurationSection cfg) {
        this.url = cfg.getString("url", "");
        this.message = clr(cfg.getString("message", "&b&lКарта>&f {url}"));
        this.restrictedMessage = clr(cfg.getString("restricted_message", "&c&lОшибка>&f Карта недоступна в этом мире."));
        this.whitelist = cfg.getBoolean("whitelist", false);
        this.worlds = Set.copyOf(cfg.getStringList("worlds"));
    }

    @Override
    public void execCommand(CommandSender sender, String[] args) {
        if (!sender.hasPermission("danithings.command.map")) {
            failed(sender, FailInfo.NO_PERMISSION);
            return;
        }
        if (!(sender instanceof Player player)) {
            failed(sender, FailInfo.NO_CONSOLE);
            return;
        }

        Location loc = player.getLocation();
        String world = loc.getWorld().getName();
        if (worlds.contains(world) != whitelist) {
            if (!restrictedMessage.isEmpty()) {
                player.sendMessage(restrictedMessage);
            }
            return;
        }

        if (message.isEmpty()) {
            return;
        }

        String x = Integer.toString(loc.getBlockX());
        String y = Integer.toString(loc.getBlockY());
        String z = Integer.toString(loc.getBlockZ());
        String link = url
                .replace("{world}", world)
                .replace("{x}", x)
                .replace("{y}", y)
                .replace("{z}", z);
        String text = message
                .replace("{world}", world)
                .replace("{x}", x)
                .replace("{y}", y)
                .replace("{z}", z);

        Component component = LegacyComponentSerializer.legacySection().deserialize(text);
        if (!link.isEmpty()) {
            component = component.replaceText(builder -> builder
                    .matchLiteral("{url}")
                    .replacement(Component.text(link).clickEvent(ClickEvent.openUrl(link))));
        }
        player.sendMessage(component);
    }
}
