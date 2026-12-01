package com.zooi.wkartifacts.client.model;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
public class JudgementWingsModel extends HierarchicalModel<AbstractClientPlayer> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("wkartifacts", "judgement_wings"),"main");
    private final ModelPart root;
    private final ModelPart bone;
    private final ModelPart bone2;
    private final ModelPart bone3;
    private final ModelPart bone4;
    private final ModelPart bone5;
    private final ModelPart rightBone;
    private final ModelPart rightBone2;
    private final ModelPart rightBone3;
    private final ModelPart rightBone4;
    private final ModelPart rightBone5;
    @Override
    public @NotNull ModelPart root() {return root;}
    public JudgementWingsModel(ModelPart root) {
        this.root = root;
        this.bone = root.getChild("bone");
        this.bone2 = this.bone.getChild("bone2");
        this.bone3 = this.bone2.getChild("bone3");
        this.bone4 = this.bone3.getChild("bone4");
        this.bone5 = this.bone4.getChild("bone5");
        this.rightBone = root.getChild("right_bone");
        this.rightBone2 = this.rightBone.getChild("bone2");
        this.rightBone3 = this.rightBone2.getChild("bone3");
        this.rightBone4 = this.rightBone3.getChild("bone4");
        this.rightBone5 = this.rightBone4.getChild("bone5");
    }
    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();
        float wingX = 5.0F;
        float wingY = 1.0F;
        float wingZ = -0.1277F;
        PartDefinition bone = partdefinition.addOrReplaceChild("bone",
                CubeListBuilder.create().texOffs(21, 22).addBox(
                                -1.5446F,
                                -2.2616F,
                                -0.3723F,
                                4.0F,
                                5.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        )
                        .texOffs(39, 5)
                        .addBox(
                                -1.5446F,
                                -3.2616F,
                                -0.3723F,
                                1.0F,
                                5.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offset(-wingX, wingY, wingZ)
        );
        bone.addOrReplaceChild("cube_r1",
                CubeListBuilder.create().texOffs(28, 13).addBox(
                                -2.0F,
                                -0.5F,
                                -0.5F,
                                3.0F,
                                1.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offsetAndRotation(
                        1.101F,
                        -2.0199F,
                        0.1277F,
                        0.0F,
                        0.0F,
                        0.4014F
                )
        );
        PartDefinition bone2 = bone.addOrReplaceChild("bone2",
                CubeListBuilder.create().texOffs(12, 5).addBox(
                                -4.0F,
                                -6.0F,
                                0.0F,
                                3.0F,
                                5.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        )
                        .texOffs(52, 47)
                        .addBox(-6.0F, -6.6F, 0.0F, 2.0F, 1.0F, 1.0F)
                        .texOffs(52, 47)
                        .addBox(-6.0F, -5.4F, 0.0F, 2.0F, 1.0F, 1.0F)
                        .texOffs(52, 47)
                        .addBox(-6.0F, -4.2F, 0.0F, 2.0F, 1.0F, 1.0F)
                        .texOffs(52, 47)
                        .addBox(-6.0F, -3.0F, 0.0F, 2.0F, 1.0F, 1.0F)
                        .texOffs(52, 47)
                        .addBox(-6.0F, -1.8F, 0.0F, 2.0F, 1.0F, 1.0F),
                PartPose.offset(-0.0446F, 2.7384F, -0.3723F)
        );
        bone2.addOrReplaceChild("cube_r2",
                CubeListBuilder.create().texOffs(2, 11).addBox(
                                -2.0F,
                                -0.5F,
                                -0.5F,
                                3.0F,
                                1.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offsetAndRotation(
                        -4.1637F,
                        -6.0629F,
                        0.5F,
                        0.0F,
                        0.0F,
                        0.2269F
                )
        );
        bone2.addOrReplaceChild("cube_r3",
                CubeListBuilder.create().texOffs(18, 9).addBox(
                                -2.0F,
                                -0.5F,
                                -0.5F,
                                3.0F,
                                1.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offsetAndRotation(
                        -2.1637F,
                        -5.6629F,
                        0.5F,
                        0.0F,
                        0.0F,
                        0.2269F
                )
        );
        bone2.addOrReplaceChild("cube_r4",
                CubeListBuilder.create().texOffs(28, 15).addBox(
                                -2.0F,
                                -0.5F,
                                -0.5F,
                                3.0F,
                                1.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offsetAndRotation(
                        -2.3234F,
                        -0.7563F,
                        0.5F,
                        0.0F,
                        0.0F,
                        0.2793F
                )
        );
        PartDefinition bone3 = bone2.addOrReplaceChild("bone3",
                CubeListBuilder.create().texOffs(2, 6).addBox(
                                -4.0F,
                                -6.0F,
                                0.0F,
                                2.0F,
                                5.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        )
                        .texOffs(52, 47)
                        .addBox(-6.0F, -6.6F, 0.0F, 2.0F, 1.0F, 1.0F)
                        .texOffs(52, 47)
                        .addBox(-6.0F, -5.4F, 0.0F, 2.0F, 1.0F, 1.0F)
                        .texOffs(53, 6)
                        .addBox(-6.0F, -4.2F, 0.0F, 2.0F, 1.0F, 1.0F)
                        .texOffs(43, 6)
                        .addBox(-6.0F, -3.0F, 0.0F, 2.0F, 1.0F, 1.0F)
                        .texOffs(32, 8)
                        .addBox(-6.0F, -1.8F, 0.0F, 2.0F, 1.0F, 1.0F),
                PartPose.offset(-2.0F, -0.4F, 0.0F)
        );
        bone3.addOrReplaceChild("cube_r5",
                CubeListBuilder.create().texOffs(30, 15).addBox(
                                -2.0F,
                                -0.5F,
                                -0.5F,
                                2.0F,
                                1.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offsetAndRotation(
                        -3.9436F,
                        -0.9451F,
                        0.5F,
                        0.0F,
                        0.0F,
                        0.1745F
                )
        );
        PartDefinition bone4 = bone3.addOrReplaceChild("bone4",
                CubeListBuilder.create().texOffs(2, 25).addBox(
                                -4.0F,
                                -6.0F,
                                0.0F,
                                2.0F,
                                5.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offset(-2.0F, -0.4F, 0.0F)
        );
        bone4.addOrReplaceChild("cube_r6",
                CubeListBuilder.create().texOffs(12, 5).addBox(
                                -1.0F,
                                -0.5F,
                                -0.5F,
                                3.0F,
                                1.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offsetAndRotation(
                        -4.7F,
                        -6.2F,
                        0.5F,
                        0.0F,
                        0.0F,
                        0.3491F
                )
        );
        bone4.addOrReplaceChild("cube_r7",
                CubeListBuilder.create().texOffs(15, 22).addBox(
                                -1.0F,
                                -0.5F,
                                -0.5F,
                                2.0F,
                                1.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offsetAndRotation(
                        -4.7F,
                        -5.0F,
                        0.5F,
                        0.0F,
                        0.0F,
                        0.3491F
                )
        );
        bone4.addOrReplaceChild("cube_r8",
                CubeListBuilder.create().texOffs(4, 9).addBox(
                                -1.0F,
                                -0.5F,
                                -0.5F,
                                2.0F,
                                1.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offsetAndRotation(
                        -4.8F,
                        -3.8F,
                        0.5F,
                        0.0F,
                        0.0F,
                        0.3491F
                )
        );
        bone4.addOrReplaceChild("cube_r9",
                CubeListBuilder.create().texOffs(10, 17).addBox(
                                -1.0F,
                                -0.5F,
                                -0.5F,
                                2.0F,
                                1.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offsetAndRotation(
                        -4.8F,
                        -1.3F,
                        0.5F,
                        0.0F,
                        0.0F,
                        0.3491F
                )
        );
        bone4.addOrReplaceChild("cube_r10",
                CubeListBuilder.create().texOffs(23, 10).addBox(
                                -1.0F,
                                -0.5F,
                                -0.5F,
                                2.0F,
                                1.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offsetAndRotation(
                        -4.7F,
                        -2.5F,
                        0.5F,
                        0.0F,
                        0.0F,
                        0.3491F
                )
        );
        PartDefinition bone5 = bone4.addOrReplaceChild("bone5",CubeListBuilder.create(),PartPose.offset(-6.7F, -6.5F, 0.5F));
        bone5.addOrReplaceChild("cube_r11",
                CubeListBuilder.create().texOffs(12, 5).addBox(
                                -1.0F,
                                -0.5F,
                                -0.5F,
                                3.0F,
                                1.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offsetAndRotation(
                        -1.0F,
                        0.3F,
                        0.0F,
                        0.0F,
                        0.0F,
                        0.3491F
                )
        );
        bone5.addOrReplaceChild("cube_r12",
                CubeListBuilder.create().texOffs(12, 5).addBox(
                                -1.0F,
                                -0.5F,
                                -0.5F,
                                3.0F,
                                1.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offsetAndRotation(
                        0.0F,
                        1.3F,
                        0.0F,
                        0.0F,
                        0.0F,
                        0.3491F
                )
        );
        bone5.addOrReplaceChild("cube_r13",
                CubeListBuilder.create().texOffs(12, 5).addBox(
                                -1.0F,
                                -0.5F,
                                -0.5F,
                                3.0F,
                                1.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offsetAndRotation(
                        0.0F,
                        2.6F,
                        0.0F,
                        0.0F,
                        0.0F,
                        0.3491F
                )
        );
        bone5.addOrReplaceChild("cube_r14",
                CubeListBuilder.create().texOffs(12, 5).addBox(
                                -1.0F,
                                -0.5F,
                                -0.5F,
                                3.0F,
                                1.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offsetAndRotation(
                        0.0F,
                        0.0F,
                        0.0F,
                        0.0F,
                        0.0F,
                        0.3491F
                )
        );
        PartDefinition rightBone = partdefinition.addOrReplaceChild("right_bone",
                CubeListBuilder.create().texOffs(21, 22).addBox(
                                -2.4554F,
                                -2.2616F,
                                -0.3723F,
                                4.0F,
                                5.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        )
                        .texOffs(39, 5)
                        .addBox(
                                0.5446F,
                                -3.2616F,
                                -0.3723F,
                                1.0F,
                                5.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offset(wingX, wingY, wingZ)
        );
        rightBone.addOrReplaceChild("cube_r1",
                CubeListBuilder.create().texOffs(28, 13).addBox(
                                -1.0F,
                                -0.5F,
                                -0.5F,
                                3.0F,
                                1.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offsetAndRotation(
                        -1.101F,
                        -2.0199F,
                        0.1277F,
                        0.0F,
                        0.0F,
                        -0.4014F
                )
        );
        PartDefinition rightBone2 = rightBone.addOrReplaceChild("bone2",
                CubeListBuilder.create().texOffs(12, 5).addBox(
                                1.0F,
                                -6.0F,
                                0.0F,
                                3.0F,
                                5.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        )
                        .texOffs(52, 47)
                        .addBox(4.0F, -6.6F, 0.0F, 2.0F, 1.0F, 1.0F)
                        .texOffs(52, 47)
                        .addBox(4.0F, -5.4F, 0.0F, 2.0F, 1.0F, 1.0F)
                        .texOffs(52, 47)
                        .addBox(4.0F, -4.2F, 0.0F, 2.0F, 1.0F, 1.0F)
                        .texOffs(52, 47)
                        .addBox(4.0F, -3.0F, 0.0F, 2.0F, 1.0F, 1.0F)
                        .texOffs(52, 47)
                        .addBox(4.0F, -1.8F, 0.0F, 2.0F, 1.0F, 1.0F),
                PartPose.offset(0.0446F, 2.7384F, -0.3723F)
        );
        rightBone2.addOrReplaceChild("cube_r2",
                CubeListBuilder.create().texOffs(2, 11).addBox(
                                -1.0F,
                                -0.5F,
                                -0.5F,
                                3.0F,
                                1.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offsetAndRotation(
                        4.1637F,
                        -6.0629F,
                        0.5F,
                        0.0F,
                        0.0F,
                        -0.2269F
                )
        );
        rightBone2.addOrReplaceChild("cube_r3",
                CubeListBuilder.create().texOffs(18, 9).addBox(
                                -1.0F,
                                -0.5F,
                                -0.5F,
                                3.0F,
                                1.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offsetAndRotation(
                        2.1637F,
                        -5.6629F,
                        0.5F,
                        0.0F,
                        0.0F,
                        -0.2269F
                )
        );
        rightBone2.addOrReplaceChild("cube_r4",
                CubeListBuilder.create().texOffs(28, 15).addBox(
                                -1.0F,
                                -0.5F,
                                -0.5F,
                                3.0F,
                                1.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offsetAndRotation(
                        2.3234F,
                        -0.7563F,
                        0.5F,
                        0.0F,
                        0.0F,
                        -0.2793F
                )
        );
        PartDefinition rightBone3 = rightBone2.addOrReplaceChild("bone3",
                CubeListBuilder.create().texOffs(2, 6).addBox(
                                2.0F,
                                -6.0F,
                                0.0F,
                                2.0F,
                                5.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        )
                        .texOffs(52, 47)
                        .addBox(4.0F, -6.6F, 0.0F, 2.0F, 1.0F, 1.0F)
                        .texOffs(52, 47)
                        .addBox(4.0F, -5.4F, 0.0F, 2.0F, 1.0F, 1.0F)
                        .texOffs(53, 6)
                        .addBox(4.0F, -4.2F, 0.0F, 2.0F, 1.0F, 1.0F)
                        .texOffs(43, 6)
                        .addBox(4.0F, -3.0F, 0.0F, 2.0F, 1.0F, 1.0F)
                        .texOffs(32, 8)
                        .addBox(4.0F, -1.8F, 0.0F, 2.0F, 1.0F, 1.0F),
                PartPose.offset(2.0F, -0.4F, 0.0F)
        );
        rightBone3.addOrReplaceChild("cube_r5",
                CubeListBuilder.create().texOffs(30, 15).addBox(
                                0.0F,
                                -0.5F,
                                -0.5F,
                                2.0F,
                                1.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offsetAndRotation(
                        3.9436F,
                        -0.9451F,
                        0.5F,
                        0.0F,
                        0.0F,
                        -0.1745F
                )
        );
        PartDefinition rightBone4 = rightBone3.addOrReplaceChild("bone4",
                CubeListBuilder.create().texOffs(2, 25).addBox(
                                2.0F,
                                -6.0F,
                                0.0F,
                                2.0F,
                                5.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offset(2.0F, -0.4F, 0.0F)
        );
        rightBone4.addOrReplaceChild("cube_r6",
                CubeListBuilder.create().texOffs(12, 5).addBox(
                                -2.0F,
                                -0.5F,
                                -0.5F,
                                3.0F,
                                1.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offsetAndRotation(
                        4.7F,
                        -6.2F,
                        0.5F,
                        0.0F,
                        0.0F,
                        -0.3491F
                )
        );
        rightBone4.addOrReplaceChild("cube_r7",
                CubeListBuilder.create().texOffs(15, 22).addBox(
                                -1.0F,
                                -0.5F,
                                -0.5F,
                                2.0F,
                                1.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offsetAndRotation(
                        4.7F,
                        -5.0F,
                        0.5F,
                        0.0F,
                        0.0F,
                        -0.3491F
                )
        );
        rightBone4.addOrReplaceChild("cube_r8",
                CubeListBuilder.create().texOffs(4, 9).addBox(
                                -1.0F,
                                -0.5F,
                                -0.5F,
                                2.0F,
                                1.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offsetAndRotation(
                        4.8F,
                        -3.8F,
                        0.5F,
                        0.0F,
                        0.0F,
                        -0.3491F
                )
        );
        rightBone4.addOrReplaceChild("cube_r9",
                CubeListBuilder.create().texOffs(10, 17).addBox(
                                -1.0F,
                                -0.5F,
                                -0.5F,
                                2.0F,
                                1.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offsetAndRotation(
                        4.8F,
                        -1.3F,
                        0.5F,
                        0.0F,
                        0.0F,
                        -0.3491F
                )
        );
        rightBone4.addOrReplaceChild("cube_r10",
                CubeListBuilder.create().texOffs(23, 10).addBox(
                                -1.0F,
                                -0.5F,
                                -0.5F,
                                2.0F,
                                1.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offsetAndRotation(
                        4.7F,
                        -2.5F,
                        0.5F,
                        0.0F,
                        0.0F,
                        -0.3491F
                )
        );

        PartDefinition rightBone5 = rightBone4.addOrReplaceChild("bone5",
                CubeListBuilder.create(),
                PartPose.offset(6.7F, -6.5F, 0.5F)
        );

        rightBone5.addOrReplaceChild("cube_r11",
                CubeListBuilder.create().texOffs(12, 5).addBox(
                                -2.0F,
                                -0.5F,
                                -0.5F,
                                3.0F,
                                1.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offsetAndRotation(
                        1.0F,
                        0.3F,
                        0.0F,
                        0.0F,
                        0.0F,
                        -0.3491F
                )
        );

        rightBone5.addOrReplaceChild("cube_r12",
                CubeListBuilder.create().texOffs(12, 5).addBox(
                                -2.0F,
                                -0.5F,
                                -0.5F,
                                3.0F,
                                1.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offsetAndRotation(
                        0.0F,
                        1.3F,
                        0.0F,
                        0.0F,
                        0.0F,
                        -0.3491F
                )
        );
        rightBone5.addOrReplaceChild("cube_r13",
                CubeListBuilder.create().texOffs(12, 5).addBox(
                                -2.0F,
                                -0.5F,
                                -0.5F,
                                3.0F,
                                1.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offsetAndRotation(
                        0.0F,
                        2.6F,
                        0.0F,
                        0.0F,
                        0.0F,
                        -0.3491F
                )
        );
        rightBone5.addOrReplaceChild("cube_r14",
                CubeListBuilder.create().texOffs(12, 5).addBox(
                                -2.0F,
                                -0.5F,
                                -0.5F,
                                3.0F,
                                1.0F,
                                1.0F,
                                new CubeDeformation(0.0F)
                        ),
                PartPose.offsetAndRotation(
                        0.0F,
                        0.0F,
                        0.0F,
                        0.0F,
                        0.0F,
                        -0.3491F
                )
        );
        return LayerDefinition.create(meshdefinition, 64, 64);
    }
    @Override
    public void setupAnim(AbstractClientPlayer player,float limbSwing,float limbSwingAmount,float ageInTicks,float netHeadYaw,float headPitch) {
        setupAnimation(player, ageInTicks, 0.0F);
    }
    public void setupAnimation(AbstractClientPlayer player,float ageInTicks,float partialTick) {
        bone.getAllParts().forEach(ModelPart::resetPose);
        rightBone.getAllParts().forEach(ModelPart::resetPose);
        float time = ageInTicks + partialTick;
        boolean isFlying = player.getPersistentData().getBoolean("JudgementFlight");
        if (isFlying) {
            float flapSpeed = 0.628318F;
            float flap = (float) Math.sin(time * flapSpeed);
            float wave = (float) Math.sin(time * flapSpeed - 0.45F);
            float wave2 = (float) Math.sin(time * flapSpeed - 0.90F);
            bone.yRot = flap * 0.30F;
            bone.zRot = flap * 0.10F;
            bone2.yRot = flap * 0.42F;
            bone2.zRot = wave * 0.08F;
            bone3.yRot = flap * 0.34F;
            bone3.zRot = wave * 0.07F;
            bone4.yRot = flap * 0.25F;
            bone4.zRot = wave2 * 0.06F;
            bone5.yRot = flap * 0.16F;
            bone5.zRot = wave2 * 0.05F;
            bone.y += flap * 0.20F;
            bone2.y += wave * 0.12F;
            bone3.y += wave2 * 0.10F;
            bone4.y += wave2 * 0.07F;
            bone5.y += wave2 * 0.04F;
            rightBone.yRot = -flap * 0.30F;
            rightBone.zRot = -flap * 0.10F;
            rightBone2.yRot = -flap * 0.42F;
            rightBone2.zRot = -wave * 0.08F;
            rightBone3.yRot = -flap * 0.34F;
            rightBone3.zRot = -wave * 0.07F;
            rightBone4.yRot = -flap * 0.25F;
            rightBone4.zRot = -wave2 * 0.06F;
            rightBone5.yRot = -flap * 0.16F;
            rightBone5.zRot = -wave2 * 0.05F;
            rightBone.y += flap * 0.20F;
            rightBone2.y += wave * 0.12F;
            rightBone3.y += wave2 * 0.10F;
            rightBone4.y += wave2 * 0.07F;
            rightBone5.y += wave2 * 0.04F;
            return;
        }
        float idle = (float) Math.sin(time * 0.045F);
        float idle2 = (float) Math.sin(time * 0.045F - 0.6F);
        bone.yRot = 0.18F + idle * 0.025F;
        bone.zRot = 0.10F + idle * 0.015F;
        bone2.yRot = 0.32F + idle2 * 0.035F;
        bone2.zRot = 0.08F + idle2 * 0.015F;
        bone3.yRot = 0.26F + idle2 * 0.025F;
        bone3.zRot = 0.06F + idle * 0.012F;
        bone4.yRot = 0.20F + idle * 0.020F;
        bone4.zRot = 0.05F + idle2 * 0.010F;
        bone5.yRot = 0.14F + idle2 * 0.015F;
        bone5.zRot = 0.04F + idle * 0.008F;
        bone.y += idle * 0.035F;
        bone2.y += idle2 * 0.025F;
        bone3.y += idle * 0.020F;
        bone4.y += idle2 * 0.015F;
        bone5.y += idle * 0.010F;
        rightBone.yRot = -0.18F - idle * 0.025F;
        rightBone.zRot = -0.10F - idle * 0.015F;
        rightBone2.yRot = -0.32F - idle2 * 0.035F;
        rightBone2.zRot = -0.08F - idle2 * 0.015F;
        rightBone3.yRot = -0.26F - idle2 * 0.025F;
        rightBone3.zRot = -0.06F - idle * 0.012F;
        rightBone4.yRot = -0.20F - idle * 0.020F;
        rightBone4.zRot = -0.05F - idle2 * 0.010F;
        rightBone5.yRot = -0.14F - idle2 * 0.015F;
        rightBone5.zRot = -0.04F - idle * 0.008F;
        rightBone.y += idle * 0.035F;
        rightBone2.y += idle2 * 0.025F;
        rightBone3.y += idle * 0.020F;
        rightBone4.y += idle2 * 0.015F;
        rightBone5.y += idle * 0.010F;
    }
}