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

package me.imdanix.things.utils;

import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@SuppressWarnings("deprecation")
public class Utils {
    public static final Pattern PERCENT_PATTERN = Pattern.compile("(?<!§)\\d+(\\.\\d+)?(?=%)");
    public static final Pattern NUM_PATTERN = Pattern.compile("(?<!§)\\d+(\\.\\d+)?");

    public static @NotNull String clr(@Nullable String s) {
        return s == null ? clr("&4Error") : ChatColor.translateAlternateColorCodes('&', s);
    }

    public static @NotNull List<String> clr(@NotNull List<String> list) {
        List<String> clred = new ArrayList<>();
        list.forEach(s -> clred.add(clr(s)));
        return clred;
    }

    public static @NotNull List<String> getLore(@Nullable ItemStack item) {
        return item == null ? new ArrayList<>() : getLore(item.getItemMeta());
    }

    public static @NotNull List<String> getLore(@Nullable ItemMeta meta) {
        List<String> lore = meta == null ? null : meta.getLore();
        return lore == null ? new ArrayList<>() : lore;
    }

    public static void setLore(@NotNull ItemMeta meta, @NotNull List<String> lore) {
        meta.setLore(lore);
    }

    public static void addLore(@NotNull ItemStack item, @NotNull String line) {
        ItemMeta meta = item.getItemMeta();
        List<String> lore = getLore(meta);
        lore.add(line);
        setLore(meta, lore);
        item.setItemMeta(meta);
    }

    public static @NotNull ItemMeta setLoreLine(@NotNull ItemMeta meta, int line, @NotNull String str) {
        List<String> lore = getLore(meta);
        if (lore.size() > line)
            lore.set(line, str);
        else
            lore.add(str);
        setLore(meta, lore);
        return meta;
    }

    public static void setDisplayName(@NotNull ItemMeta meta, @Nullable String name) {
        meta.setDisplayName(name);
    }

    public static void broadcast(@NotNull String message) {
        Bukkit.broadcast(LegacyComponentSerializer.legacySection().deserialize(message));
    }

    public static boolean checkEnchant(@NotNull EnchantmentStorageMeta book, @NotNull Enchantment ench, int lvl) {
        return book.hasStoredEnchant(ench) && book.getStoredEnchantLevel(ench) > lvl;
    }

    public static boolean checkEnchant(@NotNull ItemStack item, @NotNull Enchantment ench, int lvl) {
        return item.containsEnchantment(ench) && item.getEnchantmentLevel(ench) > lvl;
    }

    public static double getDouble(@NotNull String s, boolean search) {
        try {
            if (search) {
                Matcher matcher = NUM_PATTERN.matcher(s);
                if (matcher.find())
                    return Double.parseDouble(matcher.group());
            }
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static void removeOne(@NotNull ItemStack item) {
        item.setAmount(item.getAmount() - 1);
    }

    public static @NotNull Location locationFromString(@NotNull String str) {
        String[] split = str.split(",");
        return new Location(
                Bukkit.getWorld(split[0]),
                Double.parseDouble(split[1]),
                Double.parseDouble(split[2]),
                Double.parseDouble(split[3]),
                Float.parseFloat(split[4]),
                Float.parseFloat(split[5])
        );
    }

    public static @NotNull String locationToString(@NotNull Location loc) {
        return loc.getWorld().getName() + "," +
                loc.getX() + "," + loc.getY() + "," + loc.getZ() + "," +
                loc.getYaw() + "," + loc.getPitch();
    }
}
