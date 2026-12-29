package com.dwinovo.chiikawa.client.anim.render;

import com.dwinovo.chiikawa.anim.baked.BakedModel;
import com.dwinovo.chiikawa.anim.pose.BasicMolangInputProvider;
import com.dwinovo.chiikawa.anim.pose.BoneInterceptor;
import com.dwinovo.chiikawa.anim.pose.HeadLookInterceptor;
import com.dwinovo.chiikawa.anim.pose.PoseComposer;
import com.dwinovo.chiikawa.client.anim.ModelLibrary;
import com.dwinovo.chiikawa.client.anim.render.layer.RenderLayer;
import com.dwinovo.chiikawa.client.anim.render.layer.RenderLayerContext;
import com.dwinovo.chiikawa.client.compat.patpat.PatPatCompat;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;

/**
 * A creature's Bedrock model in the world: where it faces and looks, its head turning after its gaze, and the Bedrock
 * entity transform it is drawn under. For every renderer of something alive with such a model; what each shows on it is
 * the renderer's own to say.
 */
public final class BedrockBody {
    /** The creatures are 0.6 blocks wide; this matches vanilla small-mob shadow sizing. */
    public static final float SHADOW_RADIUS = 0.4f;
    private static final float PIXEL_SCALE = 1.0f / 16.0f;
    /** The bone the head look-at turns, in every such model. */
    private static final String HEAD_BONE = "AllHead";

    private final ModelRenderer mesh = new ModelRenderer();
    private final Quaternionf rotBuf = new Quaternionf();
    /** Turns the controllers' snapshots into the pose the model is drawn from. */
    private final PoseComposer poseComposer = new PoseComposer();

    public BedrockBody() {
        // Default MoLang inputs.
        poseComposer.addInputProvider(new BasicMolangInputProvider());
        // Head look-at is the only universal procedural override — every creature
        // tracks what it looks at. Ear / tail sway used to live on
        // a hardcoded PHYSICS_SECONDARY interceptor; it was removed once
        // animator-authored ear/tail keyframes (in idle/walk/etc.) became the
        // single source of truth, so animation data isn't silently overwritten.
        poseComposer.addInterceptor(BoneInterceptor.Stage.LOOK_AT, new HeadLookInterceptor(HEAD_BONE));
    }

    /** @return where the texture of the model of this name is */
    public static Identifier textureOf(Identifier model) {
        return Identifier.fromNamespaceAndPath(model.getNamespace(), "textures/entities/" + model.getPath() + ".png");
    }

    /** Reads into the state how the creature stands, walks and looks this frame. */
    public static void read(Entity entity, ChiikawaRenderState state, float partialTick) {
        state.bodyRot = 0.0f;
        state.ageInTicks = entity.tickCount + partialTick;
        // Body rotation copied from LivingEntity — vanilla LivingEntityRenderState
        // owns this normally but EntityRenderer.extractRenderState does not.
        if (entity instanceof LivingEntity living) {
            float bodyRot = Mth.rotLerp(partialTick, living.yBodyRotO, living.yBodyRot);
            float headRot = Mth.rotLerp(partialTick, living.yHeadRotO, living.getYHeadRot());
            float pitch   = Mth.rotLerp(partialTick, living.xRotO, living.getXRot());
            state.bodyRot = bodyRot;
            state.yRot = headRot;
            state.xRot = pitch;
            state.scale = living.getScale();
            state.ageInTicks = living.tickCount + partialTick;
            state.pose.walkSpeed = living.walkAnimation.speed(partialTick);
            state.hasRedOverlay = living.hurtTime > 0 || living.deathTime > 0;
            state.deathTime = living.deathTime > 0 ? living.deathTime + partialTick : 0.0f;
            // Capture the head-look snapshot here so it survives the post-extract
            // bodyRot/yRot stomp performed by InventoryScreen.renderEntityInInventoryFollowsMouse.
            state.pose.netHeadYaw = Mth.wrapDegrees(headRot - bodyRot);
            state.pose.headPitch  = pitch;
        }
    }

    /**
     * Submits the state's model at the pose stack's origin, and then the layers over it. Nothing is submitted when the
     * model is not loaded.
     *
     * @return whether the model was there to submit
     */
    public boolean submit(ChiikawaRenderState state, List<RenderLayer> layers, PoseStack poseStack,
                          SubmitNodeCollector collector) {
        BakedModel model = ModelLibrary.get(state.modelKey);
        if (model == null) {
            return false;
        }

        float[] poseBuf = poseComposer.compose(model, state.pose);

        poseStack.pushPose();
        // Bedrock entity rendering — see ModelBaker for the X-mirror reasoning.
        rotBuf.identity().rotationY((float) Math.toRadians(180.0f - state.bodyRot));
        poseStack.last().rotate(rotBuf);
        // Where LivingEntityRenderer would let PatPat squash a patted mob and end its pat.
        PatPatCompat.squashIfPatted(state, poseStack);
        poseStack.scale(PIXEL_SCALE, PIXEL_SCALE, PIXEL_SCALE);

        RenderType type = RenderTypes.entityCutout(state.texture);
        int packedLight = state.lightCoords;
        int packedOverlay = LivingEntityRenderer.getOverlayCoords(state, 0.0f);
        boolean[] hiddenBones = state.hiddenBones;
        collector.submitCustomGeometry(poseStack, type, (drawPose, vc) -> {
            mesh.render(model, drawPose, vc, packedLight, packedOverlay, poseBuf, hiddenBones);
        });

        if (!layers.isEmpty()) {
            RenderLayerContext layerCtx = new RenderLayerContext(
                    model, poseBuf, state, poseStack, collector, packedLight, packedOverlay);
            for (RenderLayer layer : layers) {
                layer.submit(layerCtx);
            }
        }

        poseStack.popPose();
        return true;
    }
}
