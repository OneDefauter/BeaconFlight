package com.extracraftx.minecraft.beaconflight.mixin;

import com.extracraftx.minecraft.beaconflight.events.EventHandler;
import net.minecraft.block.entity.BeaconBlockEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BeaconBlockEntity.class)
public abstract class BeaconBlockEntityMixin {
    @Inject(method = "applyPlayerEffects", at = @At("TAIL"))
    private static void onApplyPlayerEffects(
            World world,
            BlockPos pos,
            int beaconLevel,
            RegistryEntry<StatusEffect> primaryEffect,
            RegistryEntry<StatusEffect> secondaryEffect,
            CallbackInfo info
    ) {
        if (world.isClient() || primaryEffect == null) {
            return;
        }

        double range = beaconLevel * 10 + 10;
        int duration = (9 + beaconLevel * 2) * 20;
        Box box = new Box(pos).expand(range).stretch(0.0, world.getHeight(), 0.0);

        for (PlayerEntity player : world.getNonSpectatingEntities(PlayerEntity.class, box)) {
            EventHandler.onBeaconUpdate(player, duration, beaconLevel);
        }
    }
}
