package com.tvhead.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tvhead.TvHead;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TvHeadLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    private static final ResourceLocation CASE = tex("tv_case");
    private static final ResourceLocation CALM = tex("screen_calm");
    private static final ResourceLocation[] GLITCH = {
            tex("screen_glitch_0"), tex("screen_glitch_1"), tex("screen_glitch_2")
    };

    /** Через сколько миллисекунд бездействия экран гаснет (30 секунд). */
    private static final long AFK_MS = 30_000L;

    private final ModelPart tv;
    private final ModelPart antennaL;
    private final ModelPart antennaR;
    private final Map<UUID, TvState> states = new HashMap<>();

    public TvHeadLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent,
                       EntityModelSet models) {
        super(parent);
        ModelPart root = models.bakeLayer(TvHeadModel.LAYER);
        this.tv = root.getChild("tv");
        this.antennaL = tv.getChild("antenna_l");
        this.antennaR = tv.getChild("antenna_r");
    }

    private static ResourceLocation tex(String name) {
        return new ResourceLocation(TvHead.MODID, "textures/entity/" + name + ".png");
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buffer, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (!TvHead.isOwner(player) || player.isInvisible()) return;

        TvState s = states.computeIfAbsent(player.getUUID(), id -> new TvState());
        updateState(s, player);

        ps.pushPose();
        // Телевизор следует за головой (в том числе за анимациями других модов).
        this.getParentModel().head.translateAndRotate(ps);

        animateAntennas(player, limbSwing, limbSwingAmount, ageInTicks);

        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0.0F);
        VertexConsumer caseConsumer = buffer.getBuffer(RenderType.entityCutoutNoCull(CASE));
        tv.render(ps, caseConsumer, light, overlay);

        renderScreen(ps, buffer, s);

        ps.popPose();
    }

    // ---------------------------------------------------------------- состояние

    private void updateState(TvState s, AbstractClientPlayer p) {
        long now = System.currentTimeMillis();
        float dt = Math.min((now - s.lastFrameMs) / 1000f, 0.1f);
        s.lastFrameMs = now;

        // Активность игрока: движение, поворот, удар, использование предмета.
        boolean active = !s.init
                || p.distanceToSqr(s.lx, s.ly, s.lz) > 1.0E-6
                || Math.abs(p.getYRot() - s.lyaw) > 0.5f
                || Math.abs(p.getXRot() - s.lpitch) > 0.5f
                || p.swinging || p.isUsingItem() || p.hurtTime > 0;
        s.init = true;
        s.lx = p.getX(); s.ly = p.getY(); s.lz = p.getZ();
        s.lyaw = p.getYRot(); s.lpitch = p.getXRot();
        if (active) s.lastActiveMs = now;

        boolean afk = now - s.lastActiveMs > AFK_MS;
        boolean sleeping = p.isSleeping();
        boolean dying = p.isDeadOrDying();

        float targetOn = 1f;
        float targetGlitch = 0f;

        if (afk || sleeping) targetOn = 0f;

        if (dying) {
            // Смерть: помехи, потом экран гаснет.
            targetGlitch = 1f;
            if (p.deathTime > 8) targetOn = 0f;
        } else {
            // Удар: короткие сильные помехи.
            if (p.hurtTime > 0) targetGlitch = 1f;
            // Мало здоровья: периодические вспышки помех (чем меньше HP, тем чаще).
            float hp = p.getHealth();
            if (hp <= 6f) {
                long period = hp <= 3f ? 1100L : 2200L;
                if (now % period < 280L) targetGlitch = Math.max(targetGlitch, 0.85f);
            }
        }

        s.on = TvState.approach(s.on, targetOn, (targetOn > s.on ? 4f : 5f) * dt);
        s.glitch = TvState.approach(s.glitch, targetGlitch, (targetGlitch > s.glitch ? 14f : 5f) * dt);
    }

    // ---------------------------------------------------------------- антенны

    private void animateAntennas(AbstractClientPlayer p, float limbSwing, float limbSwingAmount, float age) {
        float amount = Mth.clamp(limbSwingAmount, 0f, 1f);
        float run = p.isSprinting() ? 1.6f : 1f;

        float idle = Mth.sin(age * 0.07f) * 0.03f;
        float swayL = Mth.cos(limbSwing * 1.3324f) * 0.16f * amount * run;
        float swayR = Mth.cos(limbSwing * 1.3324f + 1.4f) * 0.16f * amount * run;
        float lean = -amount * (p.isSprinting() ? 0.45f : 0.15f); // отклон назад при беге

        // Тряска при ударе.
        float shake = Mth.sin(age * 2.5f) * 0.25f * (p.hurtTime / 10f);

        antennaL.zRot = -0.35f + swayL + idle + shake;
        antennaR.zRot = 0.35f + swayR - idle - shake;
        antennaL.xRot = lean + idle;
        antennaR.xRot = lean - idle;
    }

    // ---------------------------------------------------------------- экран

    private void renderScreen(PoseStack ps, MultiBufferSource buffer, TvState s) {
        float on = s.on;
        if (on <= 0.01f) return;

        // Эффект старого ТВ: при выключении картинка сжимается в линию.
        float sy = on * on * (3f - 2f * on);
        float alpha = Math.min(1f, on * 1.5f);

        float cy = -4.5f;
        float half = 3.5f * Math.max(sy, 0.04f);
        float y0 = cy - half, y1 = cy + half;
        float z = -3.03f; // чуть впереди корпуса, утоплен за рамкой

        float calmAlpha = alpha * (1f - s.glitch);
        if (calmAlpha > 0.01f) {
            VertexConsumer vc = buffer.getBuffer(RenderType.eyes(CALM));
            quad(ps, vc, -4f, y0, 4f, y1, z, calmAlpha);
        }

        float glitchAlpha = alpha * s.glitch;
        if (glitchAlpha > 0.01f) {
            long t = System.currentTimeMillis();
            int frame = (int) ((t / 70L) % 3L);
            // Дёрганье по горизонтали, как у сломанного ТВ.
            float jitter = (((t / 45L) % 3L) - 1L) * 0.5f * s.glitch;
            VertexConsumer vc = buffer.getBuffer(RenderType.eyes(GLITCH[frame]));
            quad(ps, vc, -4f + jitter, y0, 4f + jitter, y1, z - 0.01f, glitchAlpha);
        }
    }

    /** Рисует квадрат экрана. Координаты в пикселях модели (1/16 блока). */
    private static void quad(PoseStack ps, VertexConsumer vc, float x0, float y0, float x1, float y1,
                             float z, float a) {
        PoseStack.Pose pose = ps.last();
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();
        float k = 1f / 16f;
        vertex(vc, m, n, x0 * k, y1 * k, z * k, 0f, 1f, a);
        vertex(vc, m, n, x1 * k, y1 * k, z * k, 1f, 1f, a);
        vertex(vc, m, n, x1 * k, y0 * k, z * k, 1f, 0f, a);
        vertex(vc, m, n, x0 * k, y0 * k, z * k, 0f, 0f, a);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, Matrix3f n,
                               float x, float y, float z, float u, float v, float a) {
        vc.vertex(m, x, y, z)
                .color(1f, 1f, 1f, a)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT) // экран светится в темноте
                .normal(n, 0f, 0f, -1f)
                .endVertex();
    }
}
