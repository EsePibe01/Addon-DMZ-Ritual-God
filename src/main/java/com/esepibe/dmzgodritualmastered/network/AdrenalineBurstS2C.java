package com.esepibe.dmzgodritualmastered.network;

import com.esepibe.dmzgodritualmastered.client.ClientAdrenalineEffects;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public final class AdrenalineBurstS2C {
    private final int shakeTicks;
    private final int fovTicks;

    public AdrenalineBurstS2C(int shakeTicks, int fovTicks) {
        this.shakeTicks = shakeTicks;
        this.fovTicks = fovTicks;
    }

    public static void encode(AdrenalineBurstS2C msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.shakeTicks);
        buf.writeVarInt(msg.fovTicks);
    }

    public static AdrenalineBurstS2C decode(FriendlyByteBuf buf) {
        return new AdrenalineBurstS2C(buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(AdrenalineBurstS2C msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientAdrenalineEffects.triggerBurst(msg.shakeTicks, msg.fovTicks)
        ));
        ctx.setPacketHandled(true);
    }
}
