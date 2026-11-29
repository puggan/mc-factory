package se.puggan.factory;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.screenhandler.v1.ScreenRegistry;
import net.fabricmc.fabric.api.network.ServerSidePacketRegistry;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.screenhandler.v1.ScreenHandlerRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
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
    public static ResourceLocation factory_id = new ResourceLocation(MOD_ID, MOD_ID);

    public static MenuType<FactoryContainer> containerType;
    public static BlockEntityType<FactoryEntity> blockEntityType;
    public static FactoryBlock factoryBlock;

    public Factory() {
    }

    public void onInitialize() {
        factoryBlock = new FactoryBlock();
        Registry.register(Registry.BLOCK, factory_id, factoryBlock);

        Item.Properties itemSetting = new Item.Properties().tab(CreativeModeTab.TAB_REDSTONE);
        Registry.register(Registry.ITEM, factory_id, new BlockItem(factoryBlock, itemSetting));

        blockEntityType = Registry.register(Registry.BLOCK_ENTITY_TYPE, factory_id, FabricBlockEntityTypeBuilder.create(FactoryEntity::new, factoryBlock).build(null));

        containerType = ScreenHandlerRegistry.registerExtended(factory_id, FactoryContainer::new);

        ServerSidePacketRegistry.INSTANCE.register(factory_id, StateEnabledMessage::receiveFromClient);
    }

    @Override
    public void onInitializeClient() {
        ScreenRegistry.register(containerType, FactoryScreen::new);
    }

    @Override
    public void onInitializeServer() {
    }
}
