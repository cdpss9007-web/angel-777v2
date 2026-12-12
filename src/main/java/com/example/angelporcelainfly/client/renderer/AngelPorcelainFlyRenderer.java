package com.example.angelporcelainfly.client.renderer;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import com.example.angelporcelainfly.client.model.AngelPorcelainFlyModel;
import com.example.angelporcelainfly.entity.AngelPorcelainFlyEntity;
import com.example.angelporcelainfly.entity.AngelVariant;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

public class AngelPorcelainFlyRenderer extends MobRenderer<AngelPorcelainFlyEntity, AngelPorcelainFlyModel> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(AngelPorcelainFlyMod.MOD_ID, "textures/entity/angel_porcelain_fly.png");

    private static final ResourceLocation HALO_RAY_TEX =
            ResourceLocation.fromNamespaceAndPath(AngelPorcelainFlyMod.MOD_ID, "textures/entity/angel_halo_ray.png");

    private static final int RAY_COUNT = 64;

    public AngelPorcelainFlyRenderer(EntityRendererProvider.Context context) {
        super(context, new AngelPorcelainFlyModel(context.bakeLayer(AngelPorcelainFlyModel.LAYER_LOCATION)), 0.45F);
    }

    @Override
    public ResourceLocation getTextureLocation(AngelPorcelainFlyEntity entity) {
        return TEXTURE;
    }

    @Nullable
    @Override
    protected RenderType getRenderType(AngelPorcelainFlyEntity entity, boolean bodyVisible, boolean translucent, boolean glowing) {
        ResourceLocation texture = this.getTextureLocation(entity);
        if (translucent) {
            return RenderType.itemEntityTranslucentCull(texture);
        } else if (bodyVisible) {
            return RenderType.entityCutoutNoCull(texture);
        } else {
            return glowing ? RenderType.outline(texture) : null;
        }
    }

    @Override
    public void render(AngelPorcelainFlyEntity entity, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
        if (!entity.isInvisible() && !entity.isStatueMode()) {
            renderBackPlatinumGoldHalo(entity, partialTicks, poseStack, buffer);
            if (entity.getAngelVariant() == AngelVariant.LIGHT_ORB) {
                renderHeldLightOrbGlow(entity, partialTicks, poseStack, buffer);
            }
        }
    }

    /**
     * 在天使背後（+Z 方向，位於雙翼後方）渲染 64 道細緻白金光輪。
     */
    private void renderBackPlatinumGoldHalo(AngelPorcelainFlyEntity entity, float partialTicks,
                                            PoseStack poseStack, MultiBufferSource buffer) {
        poseStack.pushPose();

        float bodyYaw = Mth.rotLerp(partialTicks, entity.yBodyRotO, entity.yBodyRot);
        float tilt = entity.getFlightTilt(partialTicks);
        float time = entity.tickCount + partialTicks;

        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));

        float hoverOffset = Mth.sin(time * 0.14F) * 0.028F;
        poseStack.translate(0.0F, 0.96F - hoverOffset, 0.42F);
        poseStack.mulPose(Axis.XP.rotation(-tilt));

        float choirBoost = entity.isInSacredChoir() ? 1.15F : 1.0F;
        float pulse = (0.90F + Mth.sin(time * 0.14F) * 0.10F) * choirBoost;
        VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucentEmissive(HALO_RAY_TEX));

        float stepDeg = 360.0F / RAY_COUNT;

        for (int i = 0; i < RAY_COUNT; i++) {
            poseStack.pushPose();
            float rayAngle = i * stepDeg + time * 0.85F;
            poseStack.mulPose(Axis.ZP.rotationDegrees(rayAngle));

            float baseLen;
            float tipWidth;
            int coreAlpha;
            if (i % 4 == 0) {
                baseLen = 0.96F;
                tipWidth = 0.044F;
                coreAlpha = 120;
            } else if (i % 2 == 0) {
                baseLen = 0.76F;
                tipWidth = 0.034F;
                coreAlpha = 95;
            } else {
                baseLen = 0.58F;
                tipWidth = 0.026F;
                coreAlpha = 72;
            }

            float length = baseLen * pulse;
            float baseWidth = tipWidth * 0.35F;
            float zOffset = (i % 2 == 0) ? 0.0F : 0.002F;

            Matrix4f mat = poseStack.last().pose();
            addGlowVertex(vc, mat, -baseWidth, 0.04F, zOffset, 0.0F, 0.0F, 255, 252, 238, coreAlpha);
            addGlowVertex(vc, mat,  baseWidth, 0.04F, zOffset, 1.0F, 0.0F, 255, 252, 238, coreAlpha);
            addGlowVertex(vc, mat,  tipWidth,  length, zOffset + 0.02F, 1.0F, 1.0F, 246, 208, 112, 0);
            addGlowVertex(vc, mat, -tipWidth,  length, zOffset + 0.02F, 0.0F, 1.0F, 246, 208, 112, 0);

            poseStack.popPose();
        }

        poseStack.popPose();
    }

    /**
     * 光球天使專屬：在掌心前方的聖潔光球周圍渲染柔和自發光白金光暈。
     */
    private void renderHeldLightOrbGlow(AngelPorcelainFlyEntity entity, float partialTicks,
                                        PoseStack poseStack, MultiBufferSource buffer) {
        poseStack.pushPose();

        float bodyYaw = Mth.rotLerp(partialTicks, entity.yBodyRotO, entity.yBodyRot);
        float tilt = entity.getFlightTilt(partialTicks);
        float time = entity.tickCount + partialTicks;

        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        float hoverOffset = Mth.sin(time * 0.14F) * 0.028F;
        poseStack.translate(0.0F, 0.70F - hoverOffset, -0.26F);
        poseStack.mulPose(Axis.XP.rotation(-tilt));

        float pulse = 0.88F + Mth.sin(time * 0.22F) * 0.12F;
        VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucentEmissive(HALO_RAY_TEX));

        int orbRays = 24;
        float stepDeg = 360.0F / orbRays;
        for (int i = 0; i < orbRays; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.ZP.rotationDegrees(i * stepDeg - time * 1.4F));
            float len = ((i % 2 == 0) ? 0.28F : 0.20F) * pulse;
            float w = 0.024F;
            Matrix4f mat = poseStack.last().pose();
            addGlowVertex(vc, mat, -w * 0.4F, 0.01F, 0.0F, 0.0F, 0.0F, 255, 253, 242, 130);
            addGlowVertex(vc, mat,  w * 0.4F, 0.01F, 0.0F, 1.0F, 0.0F, 255, 253, 242, 130);
            addGlowVertex(vc, mat,  w,        len,   0.0F, 1.0F, 1.0F, 250, 218, 128, 0);
            addGlowVertex(vc, mat, -w,        len,   0.0F, 0.0F, 1.0F, 250, 218, 128, 0);
            poseStack.popPose();
        }

        poseStack.popPose();
    }

    private static void addGlowVertex(VertexConsumer vc, Matrix4f mat,
                                      float x, float y, float z,
                                      float u, float v,
                                      int r, int g, int b, int a) {
        vc.addVertex(mat, x, y, z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(0.0F, 0.0F, 1.0F);
    }
}
