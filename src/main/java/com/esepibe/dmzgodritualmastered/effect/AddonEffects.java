package com.esepibe.dmzgodritualmastered.effect;

import com.esepibe.dmzgodritualmastered.DmzGodRitualMasteredMod;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class AddonEffects {
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, DmzGodRitualMasteredMod.MOD_ID);

    public static final RegistryObject<MobEffect> DIVINE_POWER =
            MOB_EFFECTS.register("divine_power", DivinePowerEffect::new);

    public static final RegistryObject<MobEffect> ADRENALINE_MODE =
            MOB_EFFECTS.register("adrenaline_mode", AdrenalineEffect::new);

    private AddonEffects() {}
}
