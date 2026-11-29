package se.puggan.factory.compat.wthit;

import mcp.mobius.waila.api.IRegistrar;
import mcp.mobius.waila.api.TooltipPosition;
import mcp.mobius.waila.api.IData;
import mcp.mobius.waila.api.IDataProvider;
import mcp.mobius.waila.api.IWailaPlugin;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import se.puggan.factory.blocks.FactoryBlock;
import se.puggan.factory.container.FactoryEntity;
import se.puggan.factory.container.FactoryStatus;

/**
 * WTHIT support: sends the factory's status and shows it (FactoryWthitClient). Listed in
 * waila_plugins.json, so it is only loaded when WTHIT is installed.
 */
public class FactoryWthitCommon implements IWailaPlugin {
    public static final IData.Type<StatusData> TYPE = IData.createType(new ResourceLocation("factory", "status"));

    public record StatusData(FactoryStatus status) implements IData {
        public static final StreamCodec<RegistryFriendlyByteBuf, StatusData> STREAM_CODEC =
                FactoryStatus.STREAM_CODEC.map(StatusData::new, StatusData::status);

        @Override
        public IData.Type<StatusData> type() {
            return TYPE;
        }
    }

    @Override
    public void register(IRegistrar registrar) {
        registrar.addDataType(TYPE, StatusData.STREAM_CODEC);
        registrar.addComponent(FactoryWthitClient.PROVIDER, TooltipPosition.BODY, FactoryBlock.class);
        registrar.addBlockData((IDataProvider<FactoryEntity>) (data, accessor, config) ->
                data.addImmediate(new StatusData(accessor.getTarget().getStatus())), FactoryEntity.class);
    }
}
