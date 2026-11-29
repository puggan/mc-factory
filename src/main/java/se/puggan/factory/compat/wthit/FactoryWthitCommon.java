package se.puggan.factory.compat.wthit;

import mcp.mobius.waila.api.ICommonRegistrar;
import mcp.mobius.waila.api.IData;
import mcp.mobius.waila.api.IDataProvider;
import mcp.mobius.waila.api.IWailaCommonPlugin;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import se.puggan.factory.container.FactoryEntity;
import se.puggan.factory.container.FactoryStatus;

/**
 * WTHIT support, server half: sends the factory's status. Listed in waila_plugins.json, so it is only
 * loaded when WTHIT is installed. The client half (FactoryWthitClient) shows it.
 */
public class FactoryWthitCommon implements IWailaCommonPlugin {
    public static final IData.Type<StatusData> TYPE = IData.createType(ResourceLocation.fromNamespaceAndPath("factory", "status"));

    public record StatusData(FactoryStatus status) implements IData {
        public static final StreamCodec<RegistryFriendlyByteBuf, StatusData> STREAM_CODEC =
                FactoryStatus.STREAM_CODEC.map(StatusData::new, StatusData::status);

        @Override
        public IData.Type<StatusData> type() {
            return TYPE;
        }
    }

    @Override
    public void register(ICommonRegistrar registrar) {
        registrar.dataType(TYPE, StatusData.STREAM_CODEC);
        registrar.blockData((IDataProvider<FactoryEntity>) (data, accessor, config) ->
                data.addImmediate(new StatusData(accessor.getTarget().getStatus())), FactoryEntity.class);
    }
}
