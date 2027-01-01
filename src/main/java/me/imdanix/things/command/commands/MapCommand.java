package me.imdanix.things.command.commands;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.imdanix.things.command.FailInfo;
import me.imdanix.things.configuration.ConfigurableCommand;
import me.imdanix.things.configuration.SimpleConfiguration;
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

    public MapCommand(SimpleConfiguration config) {
        super(config, "map", "&a/map &7- Получить ссылку на веб-карту с вашими координатами.");
    }

    @Override
    public void load(@NotNull ConfigurationSection cfg) {
        this.url = cfg.getString("url", "");
        this.message = clr(cfg.getString("message", "&b&lКарта>&r {url}"));
        this.restrictedMessage = clr(cfg.getString("restricted_message", "&c&lОшибка>&r Карта недоступна в этом мире."));
        this.whitelist = cfg.getBoolean("whitelist", false);
        this.worlds = Set.copyOf(cfg.getStringList("worlds"));
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return literal()
                .executes(this::execute)
                .build();
    }

    private int execute(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();
        if (!(sender instanceof Player player)) {
            return failed(sender, FailInfo.NO_CONSOLE);
        }

        Location loc = player.getLocation();
        String world = loc.getWorld().getName();
        if (worlds.contains(world) != whitelist) {
            if (!restrictedMessage.isEmpty()) {
                player.sendMessage(restrictedMessage);
            }
            return SINGLE_SUCCESS;
        }

        if (message.isEmpty()) {
            return SINGLE_SUCCESS;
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
        return SINGLE_SUCCESS;
    }
}
