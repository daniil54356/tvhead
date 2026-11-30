package com.tvhead;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.common.Mod;

@Mod(TvHead.MODID)
public class TvHead {
    public static final String MODID = "tvhead";

    /** Ник игрока, у которого есть телевизор вместо головы. */
    public static final String OWNER = "daniil1213";

    public static boolean isOwner(Player player) {
        return player.getGameProfile().getName().equalsIgnoreCase(OWNER);
    }
}
