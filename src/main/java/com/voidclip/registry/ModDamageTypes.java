package com.voidclip.registry;

import com.voidclip.VoidClip;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

public final class ModDamageTypes {
    public static final ResourceKey<DamageType> TAKEN = key("taken");
    public static final ResourceKey<DamageType> FOUND = key("found");
    public static final ResourceKey<DamageType> REDACTED = key("redacted");
    public static final ResourceKey<DamageType> PARTY = key("party");
    public static final ResourceKey<DamageType> CAKED = key("caked");

    private static ResourceKey<DamageType> key(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, VoidClip.id(name));
    }

    public static DamageSource source(Level level, ResourceKey<DamageType> key, @Nullable Entity attacker) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key), attacker);
    }

    private ModDamageTypes() {}
}
