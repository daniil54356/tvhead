package com.tvhead.client;

import com.tvhead.TvHead;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = TvHead.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientForgeEvents {
    private ClientForgeEvents() {}

    /** Прячем обычную голову (и слой шляпы со скина) у владельца телевизора. */
    @SubscribeEvent
    public static void hideHead(RenderLivingEvent.Pre<?, ?> event) {
        if (event.getEntity() instanceof AbstractClientPlayer player && TvHead.isOwner(player)) {
            Object model = event.getRenderer().getModel();
            if (model instanceof PlayerModel<?> playerModel) {
                playerModel.head.visible = false;
                playerModel.hat.visible = false;
            }
        }
    }
}
