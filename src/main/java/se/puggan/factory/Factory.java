package se.puggan.factory;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import se.puggan.factory.blocks.FactoryBlock;
import se.puggan.factory.container.FactoryContainer;
import se.puggan.factory.container.FactoryEntity;
import se.puggan.factory.container.FactoryScreen;
import se.puggan.factory.network.StateEnabledMessage;

public class Factory implements ModInitializer, DedicatedServerModInitializer, ClientModInitializer {
    // Directly reference a log4j logger.
    public static final Logger LOGGER = LogManager.getLogger();
    public static String MOD_ID = "factory";
    public static ResourceLocation factory_id = ResourceLocation.fromNamespaceAndPath(MOD_ID, MOD_ID);

    public static MenuType<FactoryContainer> containerType;
    public static BlockEntityType<FactoryEntity> blockEntityType;
    public static FactoryBlock factoryBlock;

    public Factory() {
    }

    public void onInitialize() {
        ResourceKey<net.minecraft.world.level.block.Block> blockKey = ResourceKey.create(Registries.BLOCK, factory_id);
        factoryBlock = new FactoryBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CRAFTING_TABLE).setId(blockKey));
        Registry.register(BuiltInRegistries.BLOCK, blockKey, factoryBlock);

        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, factory_id);
        BlockItem factoryItem = new BlockItem(factoryBlock, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix());
        Registry.register(BuiltInRegistries.ITEM, itemKey, factoryItem);
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.REDSTONE_BLOCKS).register(content -> content.accept(factoryItem));

        blockEntityType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, factory_id, FabricBlockEntityTypeBuilder.create(FactoryEntity::new, factoryBlock).build());

        containerType = Registry.register(BuiltInRegistries.MENU, factory_id, new ExtendedScreenHandlerType<>(FactoryContainer::new, BlockPos.STREAM_CODEC));

        PayloadTypeRegistry.playC2S().register(StateEnabledMessage.ID, StateEnabledMessage.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(StateEnabledMessage.ID, StateEnabledMessage::receiveFromClient);
    }

    @Override
    public void onInitializeClient() {
        MenuScreens.register(containerType, FactoryScreen::new);
    }

    @Override
    public void onInitializeServer() {
    }
}
