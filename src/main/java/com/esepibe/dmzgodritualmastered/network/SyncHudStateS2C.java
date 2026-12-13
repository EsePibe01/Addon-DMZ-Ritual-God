package com.esepibe.dmzgodritualmastered.network;

import com.esepibe.dmzgodritualmastered.client.ClientMiniHud;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public final class SyncHudStateS2C {
    private final double masteryPercent;
    private final int adrenalineRemainingTicks;
    private final int adrenalineTotalTicks;
    private final int adrenalineCooldownSeconds;
    private final int adrenalineExhaustionSeconds;
    private final boolean hasDivinePower;
    private final boolean hudVisible;
    private final boolean isSaiyan;

    public SyncHudStateS2C(
            double masteryPercent,
            int adrenalineRemainingTicks,
            int adrenalineTotalTicks,
            int adrenalineCooldownSeconds,
            int adrenalineExhaustionSeconds,
            boolean hasDivinePower,
            boolean hudVisible,
            boolean isSaiyan
    ) {
        this.masteryPercent = masteryPercent;
        this.adrenalineRemainingTicks = adrenalineRemainingTicks;
        this.adrenalineTotalTicks = adrenalineTotalTicks;
        this.adrenalineCooldownSeconds = adrenalineCooldownSeconds;
        this.adrenalineExhaustionSeconds = adrenalineExhaustionSeconds;
        this.hasDivinePower = hasDivinePower;
        this.hudVisible = hudVisible;
        this.isSaiyan = isSaiyan;
    }

    public static void encode(SyncHudStateS2C msg, FriendlyByteBuf buf) {
        buf.writeDouble(msg.masteryPercent);
        buf.writeVarInt(msg.adrenalineRemainingTicks);
        buf.writeVarInt(msg.adrenalineTotalTicks);
        buf.writeVarInt(msg.adrenalineCooldownSeconds);
        buf.writeVarInt(msg.adrenalineExhaustionSeconds);
        buf.writeBoolean(msg.hasDivinePower);
        buf.writeBoolean(msg.hudVisible);
        buf.writeBoolean(msg.isSaiyan);
    }

    public static SyncHudStateS2C decode(FriendlyByteBuf buf) {
        return new SyncHudStateS2C(
                buf.readDouble(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean()
        );
    }

    public static void handle(SyncHudStateS2C msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientMiniHud.updateState(
                        msg.masteryPercent,
                        msg.adrenalineRemainingTicks,
                        msg.adrenalineTotalTicks,
                        msg.adrenalineCooldownSeconds,
                        msg.adrenalineExhaustionSeconds,
                        msg.hasDivinePower,
                        msg.hudVisible,
                        msg.isSaiyan
                )
        ));
        ctx.setPacketHandled(true);
    }
}
