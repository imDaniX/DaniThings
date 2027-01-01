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

package me.imdanix.things;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import me.imdanix.things.command.CommandManager;
import me.imdanix.things.configuration.SimpleConfiguration;
import me.imdanix.things.hardmode.HardElytras;
import me.imdanix.things.listener.Bastard;
import me.imdanix.things.listener.BetterTNT;
import me.imdanix.things.listener.DragonEgg;
import me.imdanix.things.listener.Things;
import me.imdanix.things.mechanisms.MechanismListener;
import me.imdanix.things.modifiers.*;
import me.imdanix.things.modifiers.hottouch.HotTouchModifier;
import me.imdanix.things.modifiers.itemsaver.SavingModifier;
import me.imdanix.things.modifiers.spawnerpicking.SpawnerPickModifier;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class DaniThings extends JavaPlugin {
    public static final String NAMESPACE = "danithings";

    private SimpleConfiguration config;

    public SimpleConfiguration config() {
        return config;
    }

    @Override
    public void onEnable() {
        config = new SimpleConfiguration(this, "config");
        Automessages automessages = new Automessages(this);

        new Bastard(this);
        new Things(this);
        new DragonEgg(this);
        new HardElytras(this);
        new BetterTNT(this);
        new MechanismListener(this);

        Map<String, Modifier> modifiers = new LinkedHashMap<>();
        for (Modifier modifier : Arrays.asList(
                new SavingModifier(this),
                new SpawnerPickModifier(this),
                new ChancedDurabilityModifier(this),
                new ExpWithdrawModifier(this),
                new VampireModifier(this),
                new HotTouchModifier(this),
                new NoFallModifier(this),
                new TeleporterModifier(this),
                new DoubleJumpModifier(this),
                new CommandModifier(this)
        )) {
            modifiers.put(modifier.getId(), modifier);
        }

        CommandManager cmd = new CommandManager(this, automessages, Collections.unmodifiableMap(modifiers));
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> cmd.register(event.registrar()));

        config.loadConfigurables();

        BlockPopulator populator = new EndPopulator();
        if (config.getYml().getBoolean("things.end_corals"))
            for (World world : Bukkit.getWorlds())
                if (world.getEnvironment() == World.Environment.THE_END)
                    world.getPopulators().add(populator);
    }
}
