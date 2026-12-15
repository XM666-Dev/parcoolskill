package com.xm666.parcoolskill.mixin.tacz;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.tacz.guns.item.ModernKineticGunItem;
import com.tacz.guns.resource.pojo.data.attachment.EffectData;
import com.xm666.parcoolskill.event.PlayerAttackEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

public class GunMeleeMixin {
    @Mixin(ModernKineticGunItem.class)
    private static class ModernKineticGunItemMixin {
        @Inject(method = "doPerLivingHurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
        private static void modifyCriticalHit(LivingEntity user, LivingEntity target, float knockback, float damage, List<EffectData> effects, CallbackInfo ci, @Share("critEvent") LocalRef<CriticalHitEvent> critEventRef) {
            if (!(user instanceof Player player)) return;

            var critEvent = new CriticalHitEvent(player, target, 1.0F, false);
            var playerAttackEvent = new PlayerAttackEvent.Pre(critEvent);
            MinecraftForge.EVENT_BUS.post(playerAttackEvent);
            if (!playerAttackEvent.isCriticalHit()) return;

            critEvent.setDamageModifier(playerAttackEvent.getDamageMultiplier());
            try {
                var field = CriticalHitEvent.class.getDeclaredField("vanillaCritical");
                field.setAccessible(true);
                field.set(critEvent, true);
            } catch (NoSuchFieldException | IllegalAccessException e) {
                throw new RuntimeException(e);
            }
            critEventRef.set(critEvent);
        }

        @WrapOperation(method = "doPerLivingHurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
        private static boolean onHurt(LivingEntity instance, DamageSource source, float amount, Operation<Boolean> original, LivingEntity user, @Share("critEvent") LocalRef<CriticalHitEvent> critEventRef) {
            if (!(user instanceof Player player)) return original.call(instance, source, amount);

            var critEvent = critEventRef.get();
            if (critEvent == null) {
                critEvent = new CriticalHitEvent(player, instance, 1.0F, false);
            }
            var flag = original.call(instance, source, amount * critEvent.getDamageModifier());
            var playerAttackEvent = new PlayerAttackEvent.Post(critEvent, source);
            MinecraftForge.EVENT_BUS.post(playerAttackEvent);
            return flag;
        }
    }
}
