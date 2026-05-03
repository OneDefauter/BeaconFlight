package com.extracraftx.minecraft.beaconflight.mixin;

import com.extracraftx.minecraft.beaconflight.events.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BeaconBlockEntity.class)
public abstract class BeaconBlockEntityMixin {
    @Inject(method = "applyEffects", at = @At("TAIL"))
    private static void onApplyPlayerEffects(
            Level world,
            BlockPos pos,
            int beaconLevel,
            Holder<MobEffect> primaryEffect,
            Holder<MobEffect> secondaryEffect,
            CallbackInfo info
    ) {
        if (world.isClientSide() || primaryEffect == null) {
            return;
        }

        double range = beaconLevel * 10 + 10;
        int duration = (9 + beaconLevel * 2) * 20;
        AABB box = new AABB(pos).inflate(range).expandTowards(0.0, world.getHeight(), 0.0);

        for (Player player : world.getEntitiesOfClass(Player.class, box)) {
            EventHandler.onBeaconUpdate(player, duration, beaconLevel);
        }
    }
}
