package com.xm666.parcoolskill.compat;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

public class TaCZHandler {
    public static boolean modifyMinInterval;
    private static final ResourceLocation GUN = ResourceLocation.fromNamespaceAndPath(
            "tacz",
            "modern_kinetic_gun"
    );

    public static boolean isGunInMainHand(Player player) {
        var stack = player.getMainHandItem();
        return stack.getItemHolder().is(GUN);
    }
}
