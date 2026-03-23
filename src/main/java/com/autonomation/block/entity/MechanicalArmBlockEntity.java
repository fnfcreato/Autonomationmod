package com.autonomation.block.entity;

import com.autonomation.Autonomation;
import com.autonomation.block.MechanicalArmBlock;
import com.autonomation.screen.MechanicalArmScreenHandler;

import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

public class MechanicalArmBlockEntity extends BlockEntity implements ExtendedScreenHandlerFactory<BlockPos>, Inventory {
    public static final int TOOL_SLOT = 0;
    public static final int FUEL_SLOT = 1;
    public static final int INVENTORY_START = 2;
    public static final int INVENTORY_SIZE = 9;
    public static final int TOTAL_SIZE = 2 + INVENTORY_SIZE; // 11

    private final DefaultedList<ItemStack> items = DefaultedList.ofSize(TOTAL_SIZE, ItemStack.EMPTY);

    private int fuelRemaining = 0;
    private int maxFuel = 0;
    private int swingProgress = 0;
    private boolean sleeping = true;
    private boolean whitelistMode = true;
    private boolean voidJunk = true;
    private final List<String> filterList = new ArrayList<>();

    private final PropertyDelegate propertyDelegate = new PropertyDelegate() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> fuelRemaining;
                case 1 -> maxFuel;
                case 2 -> swingProgress;
                case 3 -> sleeping ? 1 : 0;
                case 4 -> whitelistMode ? 1 : 0;
                case 5 -> voidJunk ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> fuelRemaining = value;
                case 1 -> maxFuel = value;
                case 2 -> swingProgress = value;
                case 3 -> sleeping = value != 0;
                case 4 -> whitelistMode = value != 0;
                case 5 -> voidJunk = value != 0;
            }
        }

        @Override
        public int size() {
            return 6;
        }
    };

    public MechanicalArmBlockEntity(BlockPos pos, BlockState state) {
        super(Autonomation.MECHANICAL_ARM_BLOCK_ENTITY, pos, state);
    }

    @Override
    public BlockPos getScreenOpeningData(ServerPlayerEntity player) {
        return this.pos;
    }

    @Override
    public Text getDisplayName() {
        return Text.translatable("block.autonomation.mechanical_arm");
    }

    @Override
    public ScreenHandler createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity player) {
        return new MechanicalArmScreenHandler(syncId, playerInventory, this, propertyDelegate);
    }

    public boolean isSleeping() {
        return sleeping;
    }

    public boolean isWhitelistMode() {
        return whitelistMode;
    }

    public void toggleWhitelistMode() {
        whitelistMode = !whitelistMode;
        markDirty();
    }

    public boolean isVoidJunk() {
        return voidJunk;
    }

    public void toggleVoidJunk() {
        voidJunk = !voidJunk;
        markDirty();
    }

    public List<String> getFilterList() {
        return filterList;
    }

    public void addFilter(String itemId) {
        if (!filterList.contains(itemId)) {
            filterList.add(itemId);
            markDirty();
        }
    }

    public void removeFilter(String itemId) {
        filterList.remove(itemId);
        markDirty();
    }

    public PropertyDelegate getPropertyDelegate() {
        return propertyDelegate;
    }

    private boolean isToolValid(ItemStack stack) {
        return !stack.isEmpty() && stack.contains(DataComponentTypes.TOOL);
    }

    private int getFuelValue(ItemStack stack) {
        if (stack.isOf(Items.COAL) || stack.isOf(Items.CHARCOAL)) return 40;
        if (stack.isOf(Items.COAL_BLOCK)) return 400;
        if (stack.isOf(Items.BLAZE_ROD)) return 120;
        if (stack.isOf(Items.LAVA_BUCKET)) return 1000;
        return 0;
    }

    private boolean isDesiredDrop(ItemStack stack) {
        String id = stack.getRegistryEntry().getKey()
            .map(k -> k.getValue().toString())
            .orElse("");
        boolean inFilter = filterList.contains(id);
        if (whitelistMode) {
            return filterList.isEmpty() || inFilter;
        } else {
            return !inFilter;
        }
    }

    private boolean tryInsertDrop(ItemStack stack) {
        for (int i = INVENTORY_START; i < TOTAL_SIZE; i++) {
            ItemStack slotStack = items.get(i);
            if (slotStack.isEmpty()) {
                items.set(i, stack.copy());
                stack.setCount(0);
                return true;
            } else if (ItemStack.areItemsAndComponentsEqual(slotStack, stack)) {
                int space = slotStack.getMaxCount() - slotStack.getCount();
                if (space > 0) {
                    int transfer = Math.min(space, stack.getCount());
                    slotStack.increment(transfer);
                    stack.decrement(transfer);
                    if (stack.isEmpty()) return true;
                }
            }
        }
        return stack.isEmpty();
    }

    public static void tick(World world, BlockPos pos, BlockState state, MechanicalArmBlockEntity be) {
        if (!(world instanceof ServerWorld serverWorld)) return;

        boolean powered = state.get(MechanicalArmBlock.POWERED);
        if (!powered) {
            be.swingProgress = 0;
            return;
        }

        ItemStack tool = be.items.get(TOOL_SLOT);
        if (tool.isEmpty() || !be.isToolValid(tool)) {
            be.sleeping = true;
            be.swingProgress = 0;
            be.markDirty();
            return;
        }

        if (be.fuelRemaining <= 0) {
            ItemStack fuelStack = be.items.get(FUEL_SLOT);
            int fuelVal = be.getFuelValue(fuelStack);
            if (fuelVal > 0) {
                be.fuelRemaining = fuelVal;
                be.maxFuel = fuelVal;
                if (fuelStack.isOf(Items.LAVA_BUCKET)) {
                    be.items.set(FUEL_SLOT, new ItemStack(Items.BUCKET));
                } else {
                    fuelStack.decrement(1);
                }
                be.markDirty();
            } else {
                be.sleeping = true;
                be.swingProgress = 0;
                be.markDirty();
                return;
            }
        }

        Direction facing = state.get(MechanicalArmBlock.FACING);
        BlockPos frontCenter = pos.offset(facing);

        BlockPos targetPos = null;
        for (int dy = 1; dy >= -1; dy--) {
            BlockPos check = frontCenter.up(dy);
            BlockState targetState = world.getBlockState(check);
            if (!targetState.isAir() && targetState.getHardness(world, check) >= 0
                && !targetState.isOf(Blocks.BEDROCK)) {
                targetPos = check;
                break;
            }
        }

        if (targetPos == null) {
            boolean wasSleeping = be.sleeping;
            be.sleeping = true;
            be.swingProgress = 0;
            if (!wasSleeping) {
                world.updateNeighborsAlways(pos, state.getBlock());
            }
            be.markDirty();
            return;
        }

        boolean wasSleeping = be.sleeping;
        be.sleeping = false;
        if (wasSleeping) {
            world.updateNeighborsAlways(pos, state.getBlock());
        }

        be.swingProgress++;
        if (be.swingProgress < 4) {
            be.markDirty();
            return;
        }
        be.swingProgress = 0;

        BlockState targetState = world.getBlockState(targetPos);

        LootContextParameterSet.Builder builder = new LootContextParameterSet.Builder(serverWorld)
            .add(LootContextParameters.ORIGIN, Vec3d.ofCenter(targetPos))
            .add(LootContextParameters.TOOL, tool);

        List<ItemStack> drops = targetState.getDroppedStacks(builder);

        world.breakBlock(targetPos, false);

        for (ItemStack drop : drops) {
            if (be.isDesiredDrop(drop)) {
                be.tryInsertDrop(drop);
                if (!drop.isEmpty()) {
                    spawnDrop(world, pos, drop);
                }
            } else {
                if (be.voidJunk) {
                    // void it
                } else {
                    NbtCompound nbt = new NbtCompound();
                    nbt.putBoolean("AutonomationIgnored", true);
                    spawnTaggedDrop(world, pos, drop);
                }
            }
        }

        be.fuelRemaining--;

        // Damage tool (mending does NOT apply)
        if (tool.contains(DataComponentTypes.DAMAGE)) {
            int damage = tool.getDamage();
            int maxDamage = tool.getMaxDamage();
            tool.setDamage(damage + 1);
            if (tool.getDamage() >= maxDamage) {
                be.items.set(TOOL_SLOT, ItemStack.EMPTY);
                be.notifyArmoryToolBroken(serverWorld);
            }
        }

        be.markDirty();
    }

    private static void spawnDrop(World world, BlockPos pos, ItemStack stack) {
        ItemEntity entity = new ItemEntity(world, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, stack);
        world.spawnEntity(entity);
    }

    private static void spawnTaggedDrop(World world, BlockPos pos, ItemStack stack) {
        ItemEntity entity = new ItemEntity(world, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, stack);
        entity.addCommandTag("autonomation_ignored");
        world.spawnEntity(entity);
    }

    private void notifyArmoryToolBroken(ServerWorld world) {
        for (BlockPos checkPos : BlockPos.iterateOutwards(pos, 1, 1, 1)) {
            BlockEntity be = world.getBlockEntity(checkPos);
            if (be instanceof ArmoryBlockEntity armory) {
                armory.onArmToolBroken(this);
            }
        }
    }

    public void insertTool(ItemStack tool) {
        items.set(TOOL_SLOT, tool);
        markDirty();
    }

    @Override
    protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.writeNbt(nbt, registries);
        Inventories.writeNbt(nbt, items, registries);
        nbt.putInt("FuelRemaining", fuelRemaining);
        nbt.putInt("MaxFuel", maxFuel);
        nbt.putInt("SwingProgress", swingProgress);
        nbt.putBoolean("Sleeping", sleeping);
        nbt.putBoolean("WhitelistMode", whitelistMode);
        nbt.putBoolean("VoidJunk", voidJunk);
        NbtList filterNbt = new NbtList();
        for (String s : filterList) {
            filterNbt.add(NbtString.of(s));
        }
        nbt.put("FilterList", filterNbt);
    }

    @Override
    protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.readNbt(nbt, registries);
        items.clear();
        Inventories.readNbt(nbt, items, registries);
        fuelRemaining = nbt.getInt("FuelRemaining").orElse(0);
        maxFuel = nbt.getInt("MaxFuel").orElse(0);
        swingProgress = nbt.getInt("SwingProgress").orElse(0);
        sleeping = nbt.getBoolean("Sleeping").orElse(true);
        whitelistMode = nbt.getBoolean("WhitelistMode").orElse(true);
        voidJunk = nbt.getBoolean("VoidJunk").orElse(true);
        filterList.clear();
        NbtList filterNbt = nbt.getList("FilterList").orElse(new NbtList());
        for (int i = 0; i < filterNbt.size(); i++) {
            NbtElement el = filterNbt.get(i);
            if (el instanceof NbtString s) {
                filterList.add(s.asString());
            }
        }
    }

    // Inventory implementation
    @Override
    public int size() {
        return TOTAL_SIZE;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) return false;
        }
        return true;
    }

    @Override
    public ItemStack getStack(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeStack(int slot, int amount) {
        ItemStack result = Inventories.splitStack(items, slot, amount);
        if (!result.isEmpty()) markDirty();
        return result;
    }

    @Override
    public ItemStack removeStack(int slot) {
        return Inventories.removeStack(items, slot);
    }

    @Override
    public void setStack(int slot, ItemStack stack) {
        items.set(slot, stack);
        if (stack.getCount() > getMaxCountPerStack()) {
            stack.setCount(getMaxCountPerStack());
        }
        markDirty();
    }

    @Override
    public boolean canPlayerUse(PlayerEntity player) {
        return true;
    }

    @Override
    public void clear() {
        items.clear();
    }
}
