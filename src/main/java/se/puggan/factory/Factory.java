package se.puggan.factory;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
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
    public static Identifier factory_id = new Identifier(MOD_ID, MOD_ID);

    public static ScreenHandlerType<FactoryContainer> containerType;
    public static BlockEntityType<FactoryEntity> blockEntityType;
    public static FactoryBlock factoryBlock;

    public Factory() {
    }

    public void onInitialize() {
        factoryBlock = new FactoryBlock();
        Registry.register(Registries.BLOCK, factory_id, factoryBlock);

        BlockItem factoryItem = new BlockItem(factoryBlock, new Item.Settings());
        Registry.register(Registries.ITEM, factory_id, factoryItem);
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.REDSTONE).register(content -> content.add(factoryItem));

        blockEntityType = Registry.register(Registries.BLOCK_ENTITY_TYPE, factory_id, FabricBlockEntityTypeBuilder.create(FactoryEntity::new, factoryBlock).build(null));

        containerType = Registry.register(Registries.SCREEN_HANDLER, factory_id, new ExtendedScreenHandlerType<>(FactoryContainer::new, BlockPos.PACKET_CODEC));

        PayloadTypeRegistry.playC2S().register(StateEnabledMessage.ID, StateEnabledMessage.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(StateEnabledMessage.ID, StateEnabledMessage::receiveFromClient);
    }

    @Override
    public void onInitializeClient() {
        HandledScreens.register(containerType, FactoryScreen::new);
    }

    @Override
    public void onInitializeServer() {
    }
}
