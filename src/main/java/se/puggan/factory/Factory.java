package se.puggan.factory;

import java.util.Set;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import se.puggan.factory.blocks.FactoryBlock;
import se.puggan.factory.container.FactoryContainer;
import se.puggan.factory.container.FactoryEntity;
import se.puggan.factory.container.FactoryScreen;
import se.puggan.factory.network.FactoryNetwork;

// The value here should match an entry in the META-INF/mods.toml file
@Mod("factory")
public class Factory {
    public static final Logger LOGGER = LogManager.getLogger();
    public static String MOD_ID = "factory";
    public static Identifier factory_id = Identifier.fromNamespaceAndPath(MOD_ID, MOD_ID);

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, MOD_ID);

    public static final RegistryObject<FactoryBlock> BLOCK = BLOCKS.register("factory",
            () -> new FactoryBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CRAFTING_TABLE).setId(BLOCKS.key("factory"))));
    public static final RegistryObject<Item> ITEM = ITEMS.register("factory",
            () -> new BlockItem(BLOCK.get(), new Item.Properties().setId(ITEMS.key("factory")).useBlockDescriptionPrefix()));
    public static final RegistryObject<BlockEntityType<FactoryEntity>> BLOCK_ENTITY = BLOCK_ENTITIES.register("factory",
            () -> new BlockEntityType<>(FactoryEntity::new, Set.of(BLOCK.get())));
    /** The client side menu is created from the block position sent by ServerPlayer.openMenu(provider, pos) */
    public static final RegistryObject<MenuType<FactoryContainer>> MENU = MENUS.register("factory",
            () -> IForgeMenuType.create(FactoryContainer::new));

    public Factory(FMLJavaModLoadingContext context) {
        BusGroup modBusGroup = context.getModBusGroup();
        BLOCKS.register(modBusGroup);
        ITEMS.register(modBusGroup);
        BLOCK_ENTITIES.register(modBusGroup);
        MENUS.register(modBusGroup);
        FMLClientSetupEvent.getBus(modBusGroup).addListener(Factory::setupClient);
        BuildCreativeModeTabContentsEvent.BUS.addListener(Factory::addToCreativeTab);
        FactoryNetwork.init();
    }

    private static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.REDSTONE_BLOCKS) {
            event.accept(ITEM);
        }
    }

    private static void setupClient(final FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(MENU.get(), FactoryScreen::new));
    }
}
