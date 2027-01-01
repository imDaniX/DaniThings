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

package me.imdanix.things.modifiers;

import me.imdanix.things.DaniThings;
import me.imdanix.things.configuration.ConfigurableListener;
import me.imdanix.things.utils.Utils;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public abstract class Modifier extends ConfigurableListener {
    private final String id;
    private boolean enabled;

    public Modifier(DaniThings plugin, String id) {
        super(plugin, "modifiers." + id);
        this.id = id;
    }

    public String getId() {
        return id;
    }

    @Override
    public final void load(@NotNull ConfigurationSection cfg) {
        this.enabled = cfg.getBoolean("enabled", false);
        loadModifier(cfg);
    }

    public boolean isEnabled() {
        return enabled;
    }

    public abstract void loadModifier(@NotNull ConfigurationSection cfg);

    public abstract int modifierLine(@Nullable ItemStack item);

    public abstract void setupItem(@NotNull ItemStack item);

    protected static int findLine(@Nullable ItemStack item, @NotNull String modifier) {
        return Utils.getLore(item).indexOf(modifier);
    }

    protected static int findPercentLine(@Nullable ItemStack item, @NotNull String replacedModifier) {
        List<String> lore = Utils.getLore(item);
        for (int i = 0; i < lore.size(); i++) {
            if (Utils.PERCENT_PATTERN.matcher(lore.get(i)).replaceAll("").equals(replacedModifier))
                return i;
        }
        return -1;
    }
}
