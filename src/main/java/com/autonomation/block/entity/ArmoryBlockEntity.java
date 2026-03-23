package com.autonomation.block.entity;

import com.autonomation.Autonomation;
import com.autonomation.screen.ArmoryScreenHandler;

import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class ArmoryBlockEntity extends BlockEntity implements ExtendedScreenHandlerFactory<BlockPos>, Inventory {
    public static final int TOOL_SLOT = 0;
    public static final int TOTAL_SIZE = 1;

    private final DefaultedList<ItemStack> items = DefaultedList.ofSize(TOTAL_SIZE, ItemStack.EMPTY);

    private int connectedArms = 0;

    private final PropertyDelegate propertyDelegate = new PropertyDelegate() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> connectedArms;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            if (index == 0) connectedArms = value;
        }

        @Override
        public int size() {
            return 1;
        }
    };

    public ArmoryBlockEntity(BlockPos pos, BlockState state) {
        super(Autonomation.ARMORY_BLOCK_ENTITY, pos, state);
    }

    @Override
    public BlockPos getScreenOpeningData(ServerPlayerEntity player) {
        return this.pos;
    }

    @Override
    public Text getDisplayName() {
        return Text.translatable("block.autonomation.armory");
    }

    @Override
    public ScreenHandler createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity player) {
        return new ArmoryScreenHandler(syncId, playerInventory, this, propertyDelegate);
    }

    public void onArmToolBroken(MechanicalArmBlockEntity arm) {
        ItemStack toolStack = items.get(TOOL_SLOT);
        if (!toolStack.isEmpty() && toolStack.contains(DataComponentTypes.TOOL)) {
            ItemStack singleTool = toolStack.split(1);
            arm.insertTool(singleTool);
            markDirty();
        }
    }

    public static void tick(World world, BlockPos pos, BlockState state, ArmoryBlockEntity be) {
        if (!(world instanceof ServerWorld)) return;

        int count = 0;
        for (BlockPos checkPos : BlockPos.iterateOutwards(pos, 1, 1, 1)) {
            BlockEntity blockEntity = world.getBlockEntity(checkPos);
            if (blockEntity instanceof MechanicalArmBlockEntity) {
                count++;
            }
        }
        be.connectedArms = count;
        be.markDirty();
    }

    @Override
    protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.writeNbt(nbt, registries);
        Inventories.writeNbt(nbt, items, registries);
    }

    @Override
    protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.readNbt(nbt, registries);
        items.clear();
        Inventories.readNbt(nbt, items, registries);
    }

    // Inventory implementation
    @Override
    public int size() {
        return TOTAL_SIZE;
    }

    @Override
    public boolean isEmpty() {
        return items.get(TOOL_SLOT).isEmpty();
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
