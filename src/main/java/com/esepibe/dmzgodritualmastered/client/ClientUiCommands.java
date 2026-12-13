package com.esepibe.dmzgodritualmastered.client;

import com.esepibe.dmzgodritualmastered.DmzGodRitualMasteredMod;
import com.esepibe.dmzgodritualmastered.config.AddonConfig;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DmzGodRitualMasteredMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientUiCommands {

    private ClientUiCommands() {}

    @SubscribeEvent
    public static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(
                Commands.literal("dmzgodui")
                        .then(Commands.literal("hud")
                                .then(Commands.literal("toggle")
                                        .executes(ctx -> {
                                            boolean next = !AddonConfig.CLIENT_MINI_HUD_ENABLED.get();
                                            AddonConfig.CLIENT_MINI_HUD_ENABLED.set(next);
                                            AddonConfig.SPEC.save();
                                            ctx.getSource().sendSuccess(() -> Component.literal("§6[DMZ God] §fMini-HUD: " + (next ? "§aON" : "§cOFF")), false);
                                            return 1;
                                        }))
                                .then(Commands.literal("always")
                                        .executes(ctx -> {
                                            boolean next = !AddonConfig.CLIENT_MINI_HUD_ALWAYS_SHOW.get();
                                            AddonConfig.CLIENT_MINI_HUD_ALWAYS_SHOW.set(next);
                                            AddonConfig.SPEC.save();
                                            ctx.getSource().sendSuccess(() -> Component.literal("§6[DMZ God] §fMini-HUD siempre visible (solo Saiyans): " + (next ? "§aON" : "§cOFF")), false);
                                            return 1;
                                        }))
                                .then(Commands.literal("corner")
                                        .then(Commands.literal("TOP_LEFT").executes(ctx -> setCorner(ctx.getSource(), "TOP_LEFT")))
                                        .then(Commands.literal("TOP_RIGHT").executes(ctx -> setCorner(ctx.getSource(), "TOP_RIGHT")))
                                        .then(Commands.literal("BOTTOM_LEFT").executes(ctx -> setCorner(ctx.getSource(), "BOTTOM_LEFT")))
                                        .then(Commands.literal("BOTTOM_RIGHT").executes(ctx -> setCorner(ctx.getSource(), "BOTTOM_RIGHT")))))
                        .then(Commands.literal("vignette")
                                .then(Commands.literal("toggle")
                                        .executes(ctx -> {
                                            boolean next = !AddonConfig.CLIENT_ADRENALINE_VIGNETTE.get();
                                            AddonConfig.CLIENT_ADRENALINE_VIGNETTE.set(next);
                                            AddonConfig.SPEC.save();
                                            ctx.getSource().sendSuccess(() -> Component.translatable("command.dmzgodritualmastered.vignette_toggled", (next ? "§aON" : "§cOFF")), false);
                                            return 1;
                                        })))
                        .then(Commands.literal("camerafx")
                                .then(Commands.literal("toggle")
                                        .executes(ctx -> {
                                            boolean next = !AddonConfig.CLIENT_ADRENALINE_CAMERA_FX.get();
                                            AddonConfig.CLIENT_ADRENALINE_CAMERA_FX.set(next);
                                            AddonConfig.SPEC.save();
                                            ctx.getSource().sendSuccess(() -> Component.literal("§6[DMZ God] §fEfectos de camara: " + (next ? "§aON" : "§cOFF")), false);
                                            return 1;
                                        })))
        );
    }

    private static int setCorner(CommandSourceStack source, String corner) {
        AddonConfig.CLIENT_MINI_HUD_CORNER.set(corner);
        AddonConfig.SPEC.save();
        source.sendSuccess(() -> Component.literal("§6[DMZ God] §fEsquina del Mini-HUD: §e" + corner), false);
        return 1;
    }
}
