package com.tvhead.client;

import com.tvhead.TvHead;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

/** 3D-модель телевизора: корпус из 5 брусков (рамка + задняя часть) и две антенны. */
public final class TvHeadModel {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(TvHead.MODID, "tv_head"), "main");

    private TvHeadModel() {}

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Перед модели = -Z. Голова игрока: y от -8 до 0. Телевизор чуть больше головы.
        PartDefinition tv = root.addOrReplaceChild("tv", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5f, -9f, -3f, 10f, 9f, 7f)    // задняя часть (z -3..4)
                        .texOffs(0, 16).addBox(-5f, -9f, -5f, 10f, 1f, 2f)   // рамка сверху
                        .texOffs(0, 19).addBox(-5f, -1f, -5f, 10f, 1f, 2f)   // рамка снизу
                        .texOffs(0, 22).addBox(-5f, -8f, -5f, 1f, 7f, 2f)    // рамка слева
                        .texOffs(8, 22).addBox(4f, -8f, -5f, 1f, 7f, 2f),    // рамка справа
                PartPose.ZERO);

        // Антенны растут вверх из верха корпуса, наклон задаётся в слое (качание).
        tv.addOrReplaceChild("antenna_l", CubeListBuilder.create()
                        .texOffs(40, 0).addBox(-0.5f, -6f, -0.5f, 1f, 6f, 1f),
                PartPose.offsetAndRotation(-2f, -9f, 0f, 0f, 0f, -0.35f));
        tv.addOrReplaceChild("antenna_r", CubeListBuilder.create()
                        .texOffs(46, 0).addBox(-0.5f, -6f, -0.5f, 1f, 6f, 1f),
                PartPose.offsetAndRotation(2f, -9f, 0f, 0f, 0f, 0.35f));

        return LayerDefinition.create(mesh, 64, 64);
    }
}
