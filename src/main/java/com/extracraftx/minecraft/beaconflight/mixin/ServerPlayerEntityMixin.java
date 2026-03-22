package com.extracraftx.minecraft.beaconflight.mixin;

import com.extracraftx.minecraft.beaconflight.compat.PlayerModeCompat;
import com.extracraftx.minecraft.beaconflight.events.EventHandler;
import com.extracraftx.minecraft.beaconflight.interfaces.FlyEffectable;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerAbilities;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.GameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerEntity.class)
public abstract class ServerPlayerEntityMixin implements FlyEffectable {
    private static final int XP_DRAIN_INTERVAL_TICKS = EventHandler.DEFAULT_TICKS_PER_SECOND;

    private int flyTicksLeft = 0;
    private int xpDrainTicks = 0;
    private float xpCounter;

    @Override
    public void allowFlight(int ticks, boolean setFlying) {
        flyTicksLeft = Math.max(flyTicksLeft, ticks);
        if (hasFlightFuel()) {
            enableFlight(setFlying);
        }
    }

    @Override
    public void disallowFlight() {
        ServerPlayerEntity player = self();
        PlayerAbilities abilities = player.getAbilities();
        boolean shouldGiveSlowFalling = abilities.flying || !player.isOnGround();

        flyTicksLeft = 0;
        xpDrainTicks = 0;
        xpCounter = 0;

        if (PlayerModeCompat.isCreativeOrSpectator(player)) {
            return;
        }

        abilities.allowFlying = false;
        abilities.flying = false;
        player.sendAbilitiesUpdate();
        if (shouldGiveSlowFalling && com.extracraftx.minecraft.beaconflight.config.Config.INSTANCE.slowFallingTime > 0) {
            player.addStatusEffect(new StatusEffectInstance(
                    StatusEffects.SLOW_FALLING,
                    com.extracraftx.minecraft.beaconflight.config.Config.INSTANCE.slowFallingTime * EventHandler.DEFAULT_TICKS_PER_SECOND
            ));
        }
    }

    @Override
    public void tickFlight() {
        ServerPlayerEntity player = self();
        if (flyTicksLeft <= 0) {
            if (!PlayerModeCompat.isCreativeOrSpectator(player) && player.getAbilities().allowFlying) {
                disallowFlight();
            }
            return;
        }

        if (PlayerModeCompat.isCreativeOrSpectator(player)) {
            flyTicksLeft = 0;
            xpDrainTicks = 0;
            xpCounter = 0;
            return;
        }

        if (!EventHandler.meetsPersistentRequirements(player)) {
            disallowFlight();
            return;
        }

        if (!hasFlightFuel()) {
            disallowFlight();
            return;
        }

        PlayerAbilities abilities = player.getAbilities();
        enableFlight(false);

        float xpDrainRate = com.extracraftx.minecraft.beaconflight.config.Config.INSTANCE.xpDrainRate;
        if (xpDrainRate > 0) {
            if (abilities.flying) {
                xpDrainTicks++;
                if (xpDrainTicks >= XP_DRAIN_INTERVAL_TICKS) {
                    xpDrainTicks = 0;
                    xpCounter += xpDrainRate;
                    int xpToDrain = (int) Math.floor(xpCounter);
                    if (xpToDrain > 0) {
                        player.addExperience(-xpToDrain);
                        xpCounter -= xpToDrain;
                    }
                    if (!hasFlightFuel()) {
                        disallowFlight();
                        return;
                    }
                }
            } else {
                xpDrainTicks = 0;
            }
        }

        flyTicksLeft--;
        if (flyTicksLeft <= 0) {
            disallowFlight();
        }
    }

    @Override
    public void setFlightTicks(int ticks) {
        flyTicksLeft = ticks;
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void onTick(CallbackInfo info) {
        EventHandler.onPlayerTick(this);
    }

    @Inject(method = "changeGameMode", at = @At("RETURN"))
    private void onChangeGameMode(GameMode gameMode, CallbackInfoReturnable<Boolean> info) {
        if (info.getReturnValue()) {
            EventHandler.onSetGameMode(gameMode, this);
        }
    }

    private boolean hasFlightFuel() {
        ServerPlayerEntity player = self();
        return com.extracraftx.minecraft.beaconflight.config.Config.INSTANCE.xpDrainRate <= 0
                || player.totalExperience > 0
                || player.experienceLevel > 0
                || player.experienceProgress > 0.0F;
    }

    private void enableFlight(boolean setFlying) {
        ServerPlayerEntity player = self();
        PlayerAbilities abilities = player.getAbilities();
        boolean changed = !abilities.allowFlying;
        abilities.allowFlying = true;
        if (setFlying) {
            changed |= !abilities.flying;
            abilities.flying = true;
        }
        if (changed) {
            player.sendAbilitiesUpdate();
        }
    }

    private ServerPlayerEntity self() {
        return (ServerPlayerEntity) (Object) this;
    }
}
