package com.autonomation.screen;

import com.autonomation.Autonomation;
import com.autonomation.block.entity.MechanicalArmBlockEntity;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.math.BlockPos;

public class MechanicalArmScreenHandler extends ScreenHandler {
    private final Inventory inventory;
    private final PropertyDelegate propertyDelegate;
    private final BlockPos pos;

    // Client constructor
    public MechanicalArmScreenHandler(int syncId, PlayerInventory playerInventory, BlockPos pos) {
        this(syncId, playerInventory, new SimpleInventory(MechanicalArmBlockEntity.TOTAL_SIZE), new ArrayPropertyDelegate(6));
        // store pos for client reference if needed
    }

    // Server constructor
    public MechanicalArmScreenHandler(int syncId, PlayerInventory playerInventory, Inventory inventory, PropertyDelegate propertyDelegate) {
        super(Autonomation.MECHANICAL_ARM_SCREEN_HANDLER, syncId);
        this.inventory = inventory;
        this.propertyDelegate = propertyDelegate;
        this.pos = BlockPos.ORIGIN;

        checkSize(inventory, MechanicalArmBlockEntity.TOTAL_SIZE);

        // Tool slot (slot 0) - accepts tools only
        addSlot(new Slot(inventory, MechanicalArmBlockEntity.TOOL_SLOT, 26, 35) {
            @Override
            public boolean canInsert(ItemStack stack) {
                return stack.contains(DataComponentTypes.TOOL);
            }

            @Override
            public int getMaxItemCount() {
                return 1;
            }
        });

        // Fuel slot (slot 1)
        addSlot(new Slot(inventory, MechanicalArmBlockEntity.FUEL_SLOT, 26, 62) {
            @Override
            public boolean canInsert(ItemStack stack) {
                return stack.isOf(Items.COAL) || stack.isOf(Items.CHARCOAL)
                    || stack.isOf(Items.COAL_BLOCK) || stack.isOf(Items.BLAZE_ROD)
                    || stack.isOf(Items.LAVA_BUCKET);
            }
        });

        // Output inventory (9 slots in 3x3 grid)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                addSlot(new Slot(inventory, MechanicalArmBlockEntity.INVENTORY_START + row * 3 + col,
                    62 + col * 18, 17 + row * 18));
            }
        }

        // Player inventory
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }

        // Player hotbar
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
        }

        addProperties(propertyDelegate);
    }

    public int getFuelRemaining() {
        return propertyDelegate.get(0);
    }

    public int getMaxFuel() {
        return propertyDelegate.get(1);
    }

    public int getSwingProgress() {
        return propertyDelegate.get(2);
    }

    public boolean isSleeping() {
        return propertyDelegate.get(3) != 0;
    }

    public boolean isWhitelistMode() {
        return propertyDelegate.get(4) != 0;
    }

    public boolean isVoidJunk() {
        return propertyDelegate.get(5) != 0;
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int slotIndex) {
        ItemStack newStack = ItemStack.EMPTY;
        Slot slot = this.slots.get(slotIndex);
        if (slot.hasStack()) {
            ItemStack originalStack = slot.getStack();
            newStack = originalStack.copy();

            int invSlots = MechanicalArmBlockEntity.TOTAL_SIZE;
            if (slotIndex < invSlots) {
                // From block to player
                if (!insertItem(originalStack, invSlots, invSlots + 36, true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                // From player to block
                if (originalStack.contains(DataComponentTypes.TOOL)) {
                    if (!insertItem(originalStack, 0, 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (isFuel(originalStack)) {
                    if (!insertItem(originalStack, 1, 2, false)) {
                        return ItemStack.EMPTY;
                    }
                } else {
                    return ItemStack.EMPTY;
                }
            }

            if (originalStack.isEmpty()) {
                slot.setStack(ItemStack.EMPTY);
            } else {
                slot.markDirty();
            }
        }
        return newStack;
    }

    private boolean isFuel(ItemStack stack) {
        return stack.isOf(Items.COAL) || stack.isOf(Items.CHARCOAL)
            || stack.isOf(Items.COAL_BLOCK) || stack.isOf(Items.BLAZE_ROD)
            || stack.isOf(Items.LAVA_BUCKET);
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return inventory.canPlayerUse(player);
    }
}
