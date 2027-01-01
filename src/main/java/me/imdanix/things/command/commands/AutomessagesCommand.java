package me.imdanix.things.command.commands;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import me.imdanix.things.Automessages;
import me.imdanix.things.command.FailInfo;
import me.imdanix.things.configuration.ConfigurableCommand;
import me.imdanix.things.configuration.SimpleConfiguration;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import static me.imdanix.things.utils.Utils.clr;

public class AutomessagesCommand extends ConfigurableCommand {
    private final Automessages automessages;
    private String enabledMessage = "";
    private String disabledMessage = "";

    public AutomessagesCommand(SimpleConfiguration config, Automessages automessages) {
        super(config, "automessages", "&a/automessages &7- Включить или выключить автосообщения.", "automsg");
        this.automessages = automessages;
    }

    @Override
    public void load(@NotNull ConfigurationSection cfg) {
        this.enabledMessage = clr(cfg.getString("enabled", "&b&lАвтосообщения>&r Показ автосообщений &aвключен&f."));
        this.disabledMessage = clr(cfg.getString("disabled", "&b&lАвтосообщения>&r Показ автосообщений &cвыключен&f."));
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build() {
        return literal()
                .executes(this::toggle)
                .build();
    }

    private int toggle(CommandContext<CommandSourceStack> ctx) {
        CommandSender sender = ctx.getSource().getSender();
        if (!(sender instanceof Player player)) {
            return failed(sender, FailInfo.NO_CONSOLE);
        }
        String message = automessages.toggle(player) ? enabledMessage : disabledMessage;
        if (!message.isEmpty()) {
            player.sendMessage(message);
        }
        return SINGLE_SUCCESS;
    }
}
