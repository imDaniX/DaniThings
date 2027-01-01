package me.imdanix.things.mechanisms;

import io.papermc.paper.event.block.BlockPreDispenseEvent;
import io.papermc.paper.persistence.PersistentDataContainerView;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import me.imdanix.things.DaniThings;
import me.imdanix.things.configuration.ConfigurableListener;
import org.bukkit.*;
import org.bukkit.block.*;
import org.bukkit.block.data.Directional;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public final class MechanismListener extends ConfigurableListener {
    private static final double DROPPER_SPREAD = 0.007499999832361937 * 6.0;

    private final Map<UUID, Long2ObjectMap<Set<Material>>> filterCache = new HashMap<>();
    private boolean enabled;
    private int pipeMaxLength = 16;

    public MechanismListener(DaniThings plugin) {
        super(plugin, "mechanisms");
    }

    @Override
    public void load(@NotNull ConfigurationSection cfg) {
        enabled = cfg.getBoolean("enabled", true);
        pipeMaxLength = Math.max(1, cfg.getInt("pipe-max-length", 16));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPreDispense(BlockPreDispenseEvent event) {
        if (!enabled) {
            return;
        }
        Block block = event.getBlock();
        if (!(block.getState(false) instanceof Container container)) {
            return;
        }
        PersistentDataContainerView pdc = container.getPersistentDataContainer();
        boolean isFilter = Mechanisms.isFilter(pdc);
        boolean isPipePump = Mechanisms.isPipePump(pdc);
        if (!isFilter && !isPipePump) {
            return;
        }

        ItemStack slotItem = null;
        if (isFilter) {
            Inventory inventory = container.getInventory();
            int slot = event.getSlot();
            slotItem = inventory.getItem(slot);
            if (slotItem == null || slotItem.isEmpty()) {
                return;
            }
            if (matchesFilter(block, pdc, slotItem.getType())) {
                handleFilter(block, slotItem.asOne());
                inventory.setItem(slot, slotItem.subtract());
                event.setCancelled(true);
                return;
            }
        }

        if (!isPipePump || !(block.getBlockData() instanceof Directional directional)) {
            return;
        }

        switch (PipeTracer.trace(block.getWorld(), block, directional.getFacing(), pipeMaxLength)) {
            case PipeTracer.Result.None.INSTANCE -> { }
            case PipeTracer.Result.Blocked.INSTANCE -> {
                playFailSound(block);
                event.setCancelled(true);
            }
            case PipeTracer.Result.End end -> {
                if (end.exitBlock().equals(block)) {
                    playFailSound(block);
                    event.setCancelled(true);
                    return;
                }
                Inventory inventory = container.getInventory();
                int slot = event.getSlot();
                if (slotItem == null) {
                    slotItem = inventory.getItem(slot);
                    if (slotItem == null || slotItem.isEmpty()) {
                        return;
                    }
                }
                handlePipeEnd(end, slotItem.asOne());
                inventory.setItem(slot, slotItem.subtract());
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInventoryMoveItem(InventoryMoveItemEvent event) {
        if (!enabled) {
            return;
        }
        Inventory initiator = event.getInitiator();
        if (initiator.getType() != InventoryType.DROPPER) {
            return;
        }
        Inventory source = event.getSource();
        if (!source.equals(initiator) || !(source.getHolder(false) instanceof Dropper dropper)) {
            return;
        }
        PersistentDataContainerView pdc = dropper.getPersistentDataContainer();
        if (!Mechanisms.isFilter(pdc)) {
            return;
        }
        Block block = dropper.getBlock();
        ItemStack moving = event.getItem();
        if (!matchesFilter(block, pdc, moving.getType())) {
            return;
        }
        if (dropper.getBlockData() instanceof Directional directional && directional.getFacing() == BlockFace.DOWN) {
            return;
        }
        ItemStack single = moving.asOne();
        if (!source.removeItem(single).isEmpty()) {
            return;
        }
        handleFilter(block, single);
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!enabled || event.getClick() != ClickType.RIGHT || event.getClickedInventory() == null) {
            return;
        }
        ItemStack current = event.getCurrentItem();
        if (current == null || !Mechanisms.isMechanismBlock(current.getType()) || !Mechanisms.isFilter(current.getPersistentDataContainer())) {
            return;
        }

        ItemStack cursor = event.getCursor();
        if (!cursor.isEmpty()) {
            Mechanisms.toggleFilterItem(current, cursor.getType());
        } else if (!Mechanisms.removeLastFilterItem(current)) {
            return;
        }
        event.setCurrentItem(current);
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onRodPlace(BlockPlaceEvent event) {
        if (!enabled || event.getHand() != EquipmentSlot.OFF_HAND) {
            return;
        }
        Block block = event.getBlockPlaced();
        if (Mechanisms.isPipe(block.getType()) && block.getBlockData() instanceof Directional directional) {
            directional.setFacing(directional.getFacing().getOppositeFace());
            block.setBlockData(directional, false);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        Block block = event.getBlockPlaced();
        if (!Mechanisms.isMechanismBlock(block.getType())) {
            return;
        }
        PersistentDataContainerView itemPdc = event.getItemInHand().getPersistentDataContainer();
        boolean isPipePump = Mechanisms.isPipePump(itemPdc);
        boolean isFilter = Mechanisms.isFilter(itemPdc);
        if (!isPipePump && !isFilter) {
            return;
        }
        if (!(block.getState() instanceof TileState state)) {
            return;
        }
        Mechanisms.copyData(itemPdc, state.getPersistentDataContainer(), isPipePump, isFilter);
        state.update(false, false);
        if (isFilter) {
            cacheFilter(block, loadFilterSet(itemPdc));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        evict(event.getBlock());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        evictAll(event.blockList());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        evictAll(event.blockList());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldUnload(WorldUnloadEvent event) {
        filterCache.remove(event.getWorld().getUID());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockDropItem(BlockDropItemEvent event) {
        BlockState blockState = event.getBlockState();
        Material blockType = blockState.getType();
        if (!Mechanisms.isMechanismBlock(blockType) || !(blockState instanceof TileState state)) {
            return;
        }
        PersistentDataContainerView pdc = state.getPersistentDataContainer();
        boolean isPipePump = Mechanisms.isPipePump(pdc);
        boolean isFilter = Mechanisms.isFilter(pdc);
        if (!isPipePump && !isFilter) {
            return;
        }
        for (Item entity : event.getItems()) {
            ItemStack dropped = entity.getItemStack();
            if (dropped.getType() != blockType) {
                continue;
            }
            dropped.editPersistentDataContainer(target -> Mechanisms.copyData(pdc, target, isPipePump, isFilter));
            if (isFilter) {
                Mechanisms.updateFilterLore(dropped, pdc);
            }
            entity.setItemStack(dropped);
            break;
        }
    }

    private boolean matchesFilter(Block block, PersistentDataContainerView pdc, Material material) {
        Long2ObjectMap<Set<Material>> worldCache = filterCache.computeIfAbsent(block.getWorld().getUID(), ignored -> new Long2ObjectOpenHashMap<>());
        long key = blockKey(block);
        Set<Material> cached = worldCache.get(key);
        if (cached == null) {
            cached = loadFilterSet(pdc);
            worldCache.put(key, cached);
        }
        return cached.contains(material);
    }

    private void cacheFilter(Block block, Set<Material> materials) {
        filterCache.computeIfAbsent(block.getWorld().getUID(), ignored -> new Long2ObjectOpenHashMap<>())
                .put(blockKey(block), materials);
    }

    private void evict(Block block) {
        if (filterCache.isEmpty() || !Mechanisms.isMechanismBlock(block.getType())) {
            return;
        }
        UUID worldId = block.getWorld().getUID();
        Long2ObjectMap<Set<Material>> worldCache = filterCache.get(worldId);
        if (worldCache != null && worldCache.remove(blockKey(block)) != null && worldCache.isEmpty()) {
            filterCache.remove(worldId);
        }
    }

    private void evictAll(List<Block> blocks) {
        if (filterCache.isEmpty() || blocks.isEmpty()) {
            return;
        }
        UUID worldId = blocks.getFirst().getWorld().getUID();
        Long2ObjectMap<Set<Material>> worldCache = filterCache.get(worldId);
        if (worldCache == null) {
            return;
        }
        for (Block block : blocks) {
            if (Mechanisms.isMechanismBlock(block.getType())) {
                worldCache.remove(blockKey(block));
            }
        }
        if (worldCache.isEmpty()) {
            filterCache.remove(worldId);
        }
    }

    private static long blockKey(Block block) {
        return ((long) (block.getX() & 0x3FFFFFF) << 38) |
                ((long) (block.getZ() & 0x3FFFFFF) << 12) |
                (block.getY() & 0xFFFL);
    }

    private static Set<Material> loadFilterSet(PersistentDataContainerView pdc) {
        List<Material> items = Mechanisms.getFilterItems(pdc);
        if (items.isEmpty()) {
            return Set.of();
        }
        return EnumSet.copyOf(items);
    }

    private static void handleFilter(Block block, ItemStack item) {
        Block below = block.getRelative(BlockFace.DOWN);
        if (insertIntoContainer(below, item)) {
            return;
        }
        Location dropLoc = block.getLocation().add(0.5, -0.35, 0.5);
        dropLikeDropper(block, dropLoc, item, BlockFace.DOWN);
    }

    private static void handlePipeEnd(PipeTracer.Result.End end, ItemStack item) {
        Block exitBlock = end.exitBlock();
        if (insertIntoContainer(exitBlock, item)) {
            return;
        }
        boolean passable = exitBlock.isPassable();
        Block spawnBlock = passable ? exitBlock : end.lastRod();
        Location dropLoc = spawnBlock.getLocation().add(0.5, passable ? 0.375 : 0.25, 0.5);
        dropLikeDropper(end.lastRod(), dropLoc, item, end.direction());
    }

    private static void dropLikeDropper(Block sourceBlock, Location dropLoc, ItemStack item, BlockFace dir) {
        World world = sourceBlock.getWorld();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double speed = random.nextDouble() * 0.1 + 0.2;
        double vx = dir.getModX() * speed + random.nextGaussian() * DROPPER_SPREAD;
        double vy = (dir.getModY() == 0 ? 0.2 : dir.getModY() * speed) + random.nextGaussian() * DROPPER_SPREAD;
        double vz = dir.getModZ() * speed + random.nextGaussian() * DROPPER_SPREAD;
        world.dropItem(dropLoc, item, dropped -> dropped.setVelocity(new Vector(vx, vy, vz)));
        Location sourceLoc = sourceBlock.getLocation();
        world.playEffect(sourceLoc, Effect.SMOKE_SHOOT, dir);
        world.playSound(sourceLoc.add(0.5, 0.5, 0.5), Sound.BLOCK_DISPENSER_DISPENSE, SoundCategory.BLOCKS, 1.0f, 1.0f);
    }

    private static void playFailSound(Block block) {
        block.getWorld().playSound(block.getLocation().add(0.5, 0.5, 0.5), Sound.BLOCK_DISPENSER_FAIL, SoundCategory.BLOCKS, 1.0f, 1.2f);
    }

    private static boolean insertIntoContainer(Block target, ItemStack item) {
        if (!(target.getState(false) instanceof Container container)) {
            return false;
        }
        return container.getInventory().addItem(item).isEmpty();
    }
}
