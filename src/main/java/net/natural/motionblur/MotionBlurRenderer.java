package net.natural.motionblur;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EffectInstance;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.slf4j.Logger;

/**
 * Runs the motion blur post pass at the end of world rendering using only vanilla classes
 * (EffectInstance + a fullscreen quad), so no Satin / external shader library is needed.
 */
public final class MotionBlurRenderer {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int SAMPLE_AMOUNT = 20;

    private static EffectInstance blurEffect;
    private static EffectInstance blitEffect;
    private static RenderTarget swapTarget;
    private static boolean failed = false;

    private static final Matrix4f prevModelView = new Matrix4f();
    private static final Matrix4f prevProjection = new Matrix4f();
    private static final Vector3f prevCameraPos = new Vector3f();
    private static boolean hasPrev = false;

    private static long lastNano = 0L;
    private static float currentFps = 60f;

    private MotionBlurRenderer() {}

    /** Called on resource reload / resize problems. */
    public static void reset() {
        if (blurEffect != null) { blurEffect.close(); blurEffect = null; }
        if (blitEffect != null) { blitEffect.close(); blitEffect = null; }
        if (swapTarget != null) { swapTarget.destroyBuffers(); swapTarget = null; }
        failed = false;
        hasPrev = false;
    }

    public static boolean shouldRender() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return false;
        if (!MotionBlurConfig.ENABLED.get()) return false;
        if (MotionBlurConfig.STRENGTH.get() <= 0.0D) return false;
        return MotionBlurConfig.RENDER_F5.get() || mc.options.getCameraType().isFirstPerson();
    }

    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;

        Matrix4f modelView = new Matrix4f(event.getPoseStack().last().pose());
        Matrix4f projection = new Matrix4f(event.getProjectionMatrix());
        Vec3 pos = event.getCamera().getPosition();
        Vector3f cameraPos = new Vector3f((float) pos.x, (float) pos.y, (float) pos.z);

        long now = System.nanoTime();
        if (lastNano != 0L) {
            float dt = (now - lastNano) / 1.0e9f;
            if (dt > 0f && dt < 1f) {
                float fps = 1f / dt;
                currentFps += (fps - currentFps) * 0.1f;
            }
        }
        lastNano = now;

        try {
            if (hasPrev && !failed && shouldRender()) {
                apply(modelView, projection, cameraPos);
            }
        } catch (Exception e) {
            LOGGER.error("Natural Motion Blur failed, disabling until next resource reload", e);
            failed = true;
        } finally {
            prevModelView.set(modelView);
            prevProjection.set(projection);
            prevCameraPos.set(cameraPos);
            hasPrev = true;
        }
    }

    private static void ensureResources(RenderTarget main) throws java.io.IOException {
        Minecraft mc = Minecraft.getInstance();
        if (blurEffect == null) blurEffect = new EffectInstance(mc.getResourceManager(), NaturalMotionBlurMod.ID + ":motion_blur");
        if (blitEffect == null) blitEffect = new EffectInstance(mc.getResourceManager(), "blit");
        if (swapTarget == null) {
            swapTarget = new TextureTarget(main.width, main.height, false, Minecraft.ON_OSX);
        } else if (swapTarget.width != main.width || swapTarget.height != main.height) {
            swapTarget.resize(main.width, main.height, Minecraft.ON_OSX);
        }
    }

    private static void apply(Matrix4f modelView, Matrix4f projection, Vector3f cameraPos) throws java.io.IOException {
        Minecraft mc = Minecraft.getInstance();
        RenderTarget main = mc.getMainRenderTarget();
        ensureResources(main);

        MonitorInfoProvider.updateDisplayInfo();
        float strength = MotionBlurConfig.STRENGTH.get().floatValue();
        float blend = strength;
        if (MotionBlurConfig.REFRESH_RATE_SCALING.get()) {
            blend = strength * (currentFps / (float) MonitorInfoProvider.getRefreshRate());
        }

        float w = main.width;
        float h = main.height;

        EffectInstance fx = blurEffect;
        fx.safeGetUniform("BlendFactor").set(blend);
        fx.safeGetUniform("view_res").set(w, h);
        fx.safeGetUniform("view_pixel_size").set(1.0f / w, 1.0f / h);
        fx.safeGetUniform("motionBlurSamples").set(SAMPLE_AMOUNT);
        fx.safeGetUniform("blurAlgorithm").set(MotionBlurConfig.ALGORITHM.get().ordinal());
        fx.safeGetUniform("useDepth").set(MotionBlurConfig.DEPTH_BLUR.get() ? 1 : 0);
        fx.safeGetUniform("mvInverse").set(new Matrix4f(modelView).invert());
        fx.safeGetUniform("projInverse").set(new Matrix4f(projection).invert());
        fx.safeGetUniform("prevModelView").set(prevModelView);
        fx.safeGetUniform("prevProjection").set(prevProjection);
        fx.safeGetUniform("cameraPos").set(cameraPos.x, cameraPos.y, cameraPos.z);
        fx.safeGetUniform("prevCameraPos").set(prevCameraPos.x, prevCameraPos.y, prevCameraPos.z);
        fx.setSampler("DiffuseDepthSampler", main::getDepthTextureId);

        blitEffect.safeGetUniform("ColorModulate").set(1.0f, 1.0f, 1.0f, 1.0f);

        Matrix4f ortho = new Matrix4f().setOrtho(0.0f, w, 0.0f, h, 0.1f, 1000.0f);

        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        main.setFilterMode(9729); // GL_LINEAR so offset samples are smooth

        runPass(blurEffect, main, swapTarget, ortho, true);
        runPass(blitEffect, swapTarget, main, ortho, false);

        main.setFilterMode(9728); // GL_NEAREST (vanilla default)
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        main.bindWrite(false);
    }

    private static void runPass(EffectInstance fx, RenderTarget in, RenderTarget out, Matrix4f ortho, boolean clearOut) {
        float w = out.width;
        float h = out.height;

        RenderSystem.viewport(0, 0, (int) w, (int) h);
        fx.setSampler("DiffuseSampler", in::getColorTextureId);
        fx.safeGetUniform("ProjMat").set(ortho);
        fx.safeGetUniform("InSize").set((float) in.width, (float) in.height);
        fx.safeGetUniform("OutSize").set(w, h);
        fx.apply();

        if (clearOut) out.clear(Minecraft.ON_OSX);
        out.bindWrite(false);

        RenderSystem.depthFunc(519);
        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        bb.vertex(0.0D, 0.0D, 500.0D).endVertex();
        bb.vertex(w, 0.0D, 500.0D).endVertex();
        bb.vertex(w, h, 500.0D).endVertex();
        bb.vertex(0.0D, h, 500.0D).endVertex();
        BufferUploader.draw(bb.end());
        RenderSystem.depthFunc(515);

        fx.clear();
        out.unbindWrite();
        in.unbindRead();
    }
}
