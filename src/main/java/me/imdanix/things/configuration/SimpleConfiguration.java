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

package me.imdanix.things.configuration;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;

public class SimpleConfiguration {
    private final JavaPlugin plugin;
    private final Map<String, Configurable> configurableObjects;
    private final File file;

    private YamlConfiguration yml;

    public SimpleConfiguration(JavaPlugin plugin, String name) {
        this(plugin, name, true);
    }

    public SimpleConfiguration(JavaPlugin plugin, String name, boolean resource) {
        this.plugin = plugin;
        configurableObjects = new HashMap<>();
        file = new File(plugin.getDataFolder(), name + ".yml");
        if (!file.exists()) {
            if (resource) {
                plugin.saveResource(name + ".yml", false);
            } else {
                try {
                    Files.createDirectories(file.getParentFile().toPath());
                    Files.createFile(file.toPath());
                } catch (IOException e) {
                    plugin.getLogger().log(Level.SEVERE, "Failed to create " + file, e);
                }
            }
        }
        yml = YamlConfiguration.loadConfiguration(file);
    }

    public YamlConfiguration getYml() {
        return yml;
    }

    public void saveConfig() {
        try {
            yml.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to save " + file, e);
        }
    }

    public void reloadConfig() {
        try {
            yml = YamlConfiguration.loadConfiguration(file);
            loadConfigurables();
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to reload " + file, e);
        }
    }

    public void register(String path, Configurable cfg) {
        configurableObjects.put(path, cfg);
    }

    public void loadConfigurables() {
        configurableObjects.forEach((id, configurable) -> configurable.load(Configurable.section(yml, id)));
    }

}
