package se.puggan.factory;

import net.minecraft.core.registries.Registries;
import java.util.Set;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import se.puggan.factory.blocks.FactoryBlock;
import se.puggan.factory.container.FactoryContainer;
import se.puggan.factory.container.FactoryEntity;
import se.puggan.factory.container.FactoryScreen;
import se.puggan.factory.network.FactoryNetwork;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod("factory")
public class Factory {
    public static final Logger LOGGER = LogManager.getLogger();
    public static String MOD_ID = "factory";
    public static Identifier factory_id = Identifier.fromNamespaceAndPath(MOD_ID, MOD_ID);

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MOD_ID);

    public static final DeferredHolder<Block, FactoryBlock> BLOCK = BLOCKS.register("factory",
            id -> new FactoryBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CRAFTING_TABLE).setId(ResourceKey.create(Registries.BLOCK, id))));
    public static final DeferredHolder<Item, BlockItem> ITEM = ITEMS.register("factory",
            id -> new BlockItem(BLOCK.get(), new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id)).useBlockDescriptionPrefix()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FactoryEntity>> BLOCK_ENTITY = BLOCK_ENTITIES.register("factory",
            () -> new BlockEntityType<>(FactoryEntity::new, Set.of(BLOCK.get())));
    /** The client side menu is created from the block position sent by Player.openMenu(provider, pos) */
    public static final DeferredHolder<MenuType<?>, MenuType<FactoryContainer>> MENU = MENUS.register("factory",
            () -> IMenuTypeExtension.create(FactoryContainer::new));

    public Factory(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        MENUS.register(modEventBus);
        modEventBus.addListener(Factory::addToCreativeTab);
        modEventBus.addListener(Factory::registerCapabilities);
        modEventBus.addListener(FactoryNetwork::register);
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            modEventBus.addListener(Factory::registerScreens);
        }
    }

    private static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.REDSTONE_BLOCKS) {
            event.accept(ITEM.get());
        }
    }

    /**
     * Hoppers and other mods use the factory's WorldlyContainer sides (input slots sorted emptiest first,
     * only the output can be extracted), like vanilla sided containers do.
     */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Item.BLOCK, BLOCK_ENTITY.get(), WorldlyContainerWrapper::new);
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(MENU.get(), FactoryScreen::new);
    }
}
