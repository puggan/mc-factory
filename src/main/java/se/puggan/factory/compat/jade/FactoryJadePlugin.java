package se.puggan.factory.compat.jade;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import se.puggan.factory.Factory;
import se.puggan.factory.blocks.FactoryBlock;
import se.puggan.factory.container.FactoryEntity;
import se.puggan.factory.container.FactoryStatus;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.StreamServerDataProvider;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/**
 * Jade support: shows what a factory is doing ("Producing Stick", "Input empty: Oak Planks", ...).
 * Only loaded by Jade (the "jade" entrypoint on Fabric, the annotation on NeoForge), so Jade stays optional.
 */
@WailaPlugin("factory")
public class FactoryJadePlugin implements IWailaPlugin {
    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(StatusProvider.INSTANCE, FactoryEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(StatusProvider.INSTANCE, FactoryBlock.class);
    }

    /** The server sends the factory's status; the client adds it as one line. */
    public enum StatusProvider implements IBlockComponentProvider, StreamServerDataProvider<BlockAccessor, FactoryStatus> {
        INSTANCE;

        private static final Identifier UID = Identifier.fromNamespaceAndPath(Factory.MOD_ID, "status");

        @Override
        public Identifier getUid() {
            return UID;
        }

        @Override
        public FactoryStatus streamData(BlockAccessor accessor) {
            return ((FactoryEntity) accessor.getBlockEntity()).getStatus();
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, FactoryStatus> streamCodec() {
            return FactoryStatus.STREAM_CODEC;
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            decodeFromData(accessor).ifPresent(status -> tooltip.add(status.describe()));
        }
    }
}
