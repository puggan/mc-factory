package se.puggan.factory.compat.jade;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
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
    private static final Identifier UID = Identifier.fromNamespaceAndPath("factory", "status");

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(StatusData.INSTANCE, FactoryEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(StatusLine.INSTANCE, FactoryBlock.class);
    }

    /** Server side: sends the factory's status. (Jade wants data and tooltip providers to be separate.) */
    public enum StatusData implements StreamServerDataProvider<BlockAccessor, FactoryStatus> {
        INSTANCE;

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
    }

    /** Client side: adds the status as one line. */
    public enum StatusLine implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public Identifier getUid() {
            return UID;
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            StatusData.INSTANCE.decodeFromData(accessor).ifPresent(status -> tooltip.add(status.describe()));
        }
    }
}
