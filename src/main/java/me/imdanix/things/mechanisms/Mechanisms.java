package me.imdanix.things.mechanisms;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import io.papermc.paper.persistence.PersistentDataContainerView;
import me.imdanix.things.DaniThings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public final class Mechanisms {
    public static final NamespacedKey PIPE_PUMP_KEY = new NamespacedKey(DaniThings.NAMESPACE, "pipe_pump");
    public static final NamespacedKey FILTER_KEY = new NamespacedKey(DaniThings.NAMESPACE, "filter");
    public static final NamespacedKey FILTER_ITEMS_KEY = new NamespacedKey(DaniThings.NAMESPACE, "filter_items");

    private Mechanisms() { }

    public static boolean isMechanismBlock(Material type) {
        return type == Material.DROPPER || type == Material.DISPENSER;
    }

    public static boolean isPipePump(PersistentDataContainerView pdc) {
        return Boolean.TRUE.equals(pdc.get(PIPE_PUMP_KEY, PersistentDataType.BOOLEAN));
    }

    public static boolean isFilter(PersistentDataContainerView pdc) {
        return Boolean.TRUE.equals(pdc.get(FILTER_KEY, PersistentDataType.BOOLEAN));
    }

    public static boolean isPipe(Material material) {
        return Tag.LIGHTNING_RODS.isTagged(material);
    }

    public static List<Material> getFilterItems(PersistentDataContainerView pdc) {
        List<String> stored = pdc.get(FILTER_ITEMS_KEY, PersistentDataType.LIST.strings());
        if (stored == null || stored.isEmpty()) {
            return List.of();
        }
        return resolveMaterials(stored);
    }

    public static void toggleFilterItem(ItemStack filterItem, Material material) {
        List<String> stored = filterItem.getPersistentDataContainer().get(FILTER_ITEMS_KEY, PersistentDataType.LIST.strings());
        List<Material> items = stored == null || stored.isEmpty() ? new ArrayList<>(1) : resolveMaterials(stored);
        if (!items.remove(material)) {
            items.add(material);
        }
        applyFilterItems(filterItem, items);
    }

    public static boolean removeLastFilterItem(ItemStack filterItem) {
        List<String> stored = filterItem.getPersistentDataContainer().get(FILTER_ITEMS_KEY, PersistentDataType.LIST.strings());
        if (stored == null || stored.isEmpty()) {
            return false;
        }
        List<Material> items = resolveMaterials(stored);
        if (items.isEmpty()) {
            return false;
        }
        items.removeLast();
        applyFilterItems(filterItem, items);
        return true;
    }

    private static List<Material> resolveMaterials(List<String> stored) {
        List<Material> materials = new ArrayList<>(stored.size());
        for (String name : stored) {
            Material material = Material.getMaterial(name);
            if (material != null) {
                materials.add(material);
            }
        }
        return materials;
    }

    private static void applyFilterItems(ItemStack filterItem, List<Material> items) {
        filterItem.editPersistentDataContainer(pdc -> {
            if (items.isEmpty()) {
                pdc.remove(FILTER_ITEMS_KEY);
            } else {
                List<String> names = new ArrayList<>(items.size());
                for (Material item : items) {
                    names.add(item.name());
                }
                pdc.set(FILTER_ITEMS_KEY, PersistentDataType.LIST.strings(), names);
            }
        });
        updateFilterLore(filterItem, items);
    }

    public static void updateFilterLore(ItemStack item, PersistentDataContainerView pdc) {
        updateFilterLore(item, getFilterItems(pdc));
    }

    private static void updateFilterLore(ItemStack item, List<Material> materials) {
        if (materials.isEmpty()) {
            item.unsetData(DataComponentTypes.LORE);
            return;
        }
        List<Component> lines = new ArrayList<>(materials.size());
        for (Material material : materials) {
            lines.add(Component.translatable(material, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        }
        item.setData(DataComponentTypes.LORE, ItemLore.lore(lines));
    }

    public static void copyData(PersistentDataContainerView from, PersistentDataContainer to, boolean pipePump, boolean filter) {
        if (pipePump) {
            to.set(PIPE_PUMP_KEY, PersistentDataType.BOOLEAN, true);
        } else {
            to.remove(PIPE_PUMP_KEY);
        }
        if (filter) {
            to.set(FILTER_KEY, PersistentDataType.BOOLEAN, true);
        } else {
            to.remove(FILTER_KEY);
        }
        List<String> items = from.get(FILTER_ITEMS_KEY, PersistentDataType.LIST.strings());
        if (items == null || items.isEmpty()) {
            to.remove(FILTER_ITEMS_KEY);
        } else {
            to.set(FILTER_ITEMS_KEY, PersistentDataType.LIST.strings(), items);
        }
    }
}
