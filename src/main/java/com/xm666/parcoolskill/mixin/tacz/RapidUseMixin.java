package com.xm666.parcoolskill.mixin.tacz;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.tacz.guns.api.client.animation.ObjectAnimationRunner;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.item.ModernKineticGunScriptAPI;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import com.xm666.parcoolskill.skill.handler.BackflipHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

public class RapidUseMixin {
    @Mixin(value = GunData.class, remap = false)
    private static class GunDataMixin {
        @ModifyReturnValue(method = "getShootInterval", at = @At("RETURN"))
        private long modifyShootInterval(long original, LivingEntity shooter, FireMode fireMode) {
            if (shooter instanceof Player player && BackflipHandler.hasSkillTime(player) && fireMode != FireMode.AUTO)
                return original / 2L;

            return original;
        }
    }

    @Mixin(value = ModernKineticGunScriptAPI.class, remap = false)
    private static class ModernKineticGunScriptAPIMixin {
        @Shadow
        private LivingEntity shooter;

        @ModifyReturnValue(method = "getReloadTime", at = @At("RETURN"))
        private long modifyReloadTime(long original) {
            if (shooter instanceof Player player && BackflipHandler.hasSkillTime(player))
                return original * 2L;

            return original;
        }
    }

    @OnlyIn(Dist.CLIENT)
    @Mixin(value = ObjectAnimationRunner.class, remap = false)
    private static class ObjectAnimationRunnerMixin {
        @ModifyReturnValue(method = "elapsedSinceLastUpdate", at = @At(value = "RETURN", ordinal = 1))
        private long modifyAlphaProgress(long alphaProgress) {
            var mc = Minecraft.getInstance();
            var player = mc.player;
            if (player != null && BackflipHandler.hasSkillTime(player))
                return alphaProgress * 2L;

            return alphaProgress;
        }
    }
}
