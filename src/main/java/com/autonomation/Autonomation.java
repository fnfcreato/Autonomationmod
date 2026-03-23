package com.autonomation;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import com.autonomation.block.MechanicalArmBlock;
import com.autonomation.block.ArmoryBlock;
import com.autonomation.block.entity.MechanicalArmBlockEntity;
import com.autonomation.block.entity.ArmoryBlockEntity;
import com.autonomation.screen.MechanicalArmScreenHandler;
import com.autonomation.screen.ArmoryScreenHandler;

public class Autonomation implements ModInitializer {
    public static final String MOD_ID = "autonomation";

    // Blocks
    public static final RegistryKey<Block> MECHANICAL_ARM_BLOCK_KEY =
        RegistryKey.of(RegistryKeys.BLOCK, Identifier.of(MOD_ID, "mechanical_arm"));
    public static final Block MECHANICAL_ARM_BLOCK = Registry.register(
        Registries.BLOCK, MECHANICAL_ARM_BLOCK_KEY,
        new MechanicalArmBlock(AbstractBlock.Settings.create()
            .registryKey(MECHANICAL_ARM_BLOCK_KEY)
            .strength(3.5f)
            .requiresTool()
        )
    );

    public static final RegistryKey<Block> ARMORY_BLOCK_KEY =
        RegistryKey.of(RegistryKeys.BLOCK, Identifier.of(MOD_ID, "armory"));
    public static final Block ARMORY_BLOCK = Registry.register(
        Registries.BLOCK, ARMORY_BLOCK_KEY,
        new ArmoryBlock(AbstractBlock.Settings.create()
            .registryKey(ARMORY_BLOCK_KEY)
            .strength(3.5f)
            .requiresTool()
        )
    );

    // Items
    public static final RegistryKey<Item> MECHANICAL_ARM_ITEM_KEY =
        RegistryKey.of(RegistryKeys.ITEM, Identifier.of(MOD_ID, "mechanical_arm"));
    public static final Item MECHANICAL_ARM_ITEM = Registry.register(
        Registries.ITEM, MECHANICAL_ARM_ITEM_KEY,
        new BlockItem(MECHANICAL_ARM_BLOCK, new Item.Settings()
            .registryKey(MECHANICAL_ARM_ITEM_KEY)
            .useBlockPrefixedTranslationKey()
        )
    );

    public static final RegistryKey<Item> ARMORY_ITEM_KEY =
        RegistryKey.of(RegistryKeys.ITEM, Identifier.of(MOD_ID, "armory"));
    public static final Item ARMORY_ITEM = Registry.register(
        Registries.ITEM, ARMORY_ITEM_KEY,
        new BlockItem(ARMORY_BLOCK, new Item.Settings()
            .registryKey(ARMORY_ITEM_KEY)
            .useBlockPrefixedTranslationKey()
        )
    );

    // Block Entities
    public static final BlockEntityType<MechanicalArmBlockEntity> MECHANICAL_ARM_BLOCK_ENTITY =
        Registry.register(
            Registries.BLOCK_ENTITY_TYPE,
            Identifier.of(MOD_ID, "mechanical_arm"),
            BlockEntityType.Builder.create(MechanicalArmBlockEntity::new, MECHANICAL_ARM_BLOCK).build()
        );

    public static final BlockEntityType<ArmoryBlockEntity> ARMORY_BLOCK_ENTITY =
        Registry.register(
            Registries.BLOCK_ENTITY_TYPE,
            Identifier.of(MOD_ID, "armory"),
            BlockEntityType.Builder.create(ArmoryBlockEntity::new, ARMORY_BLOCK).build()
        );

    // Screen Handlers
    public static final ScreenHandlerType<MechanicalArmScreenHandler> MECHANICAL_ARM_SCREEN_HANDLER =
        Registry.register(
            Registries.SCREEN_HANDLER,
            Identifier.of(MOD_ID, "mechanical_arm"),
            new ExtendedScreenHandlerType<>(MechanicalArmScreenHandler::new, BlockPos.PACKET_CODEC)
        );

    public static final ScreenHandlerType<ArmoryScreenHandler> ARMORY_SCREEN_HANDLER =
        Registry.register(
            Registries.SCREEN_HANDLER,
            Identifier.of(MOD_ID, "armory"),
            new ExtendedScreenHandlerType<>(ArmoryScreenHandler::new, BlockPos.PACKET_CODEC)
        );

    @Override
    public void onInitialize() {
    }
}
