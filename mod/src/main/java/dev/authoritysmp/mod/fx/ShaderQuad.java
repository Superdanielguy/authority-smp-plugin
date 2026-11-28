package dev.authoritysmp.mod.fx;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;

/**
 * A camera-facing quad drawn entirely by one of our GLSL fragment shaders (the rift, the astral sky). The quad's
 * texture coordinates run 0..1 across it so the shader knows where it is on the quad; its colour carries a tint
 * (rgb) and one byte of data (alpha) for the shader. It lives until removed.
 */
public final class ShaderQuad extends SingleQuadParticle {
    static Layer RIFT, NEBULA, MISERY, MISERY_GLOW, EYE, WRAITH, TRIALSKY;

    static Layer layer(String name) {
        try {
            RenderPipeline pipe = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.PARTICLE_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath("authoritysmp", "pipeline/" + name))
                    .withFragmentShader(Identifier.fromNamespaceAndPath("authoritysmp", "core/" + name))
                    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                    .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
                    .build());
            return new Layer(true, Layer.TRANSLUCENT.textureAtlasLocation(), pipe);
        } catch (Throwable t) {
            System.out.println("[AuthoritySMP] shader " + name + " unavailable: " + t);
            return null;
        }
    }

    public static void init() {
        RIFT = layer("rift");
        NEBULA = layer("nebula");
        MISERY = layer("misery");
        MISERY_GLOW = layer("misery_glow");
        EYE = layer("eye");
        WRAITH = layer("wraith");
        TRIALSKY = layer("trialsky");
    }

    final Layer layer;

    ShaderQuad(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite, Layer layer) {
        super(level, x, y, z, 0, 0, 0, sprite);
        this.layer = layer;
        this.xd = this.yd = this.zd = 0;
        this.gravity = 0;
        this.friction = 1;
        this.hasPhysics = false;
        this.lifetime = Integer.MAX_VALUE;
    }

    /** a new quad (null if its shader isn't available) */
    static ShaderQuad spawn(Layer layer, double x, double y, double z) {
        Minecraft mc = Minecraft.getInstance();
        TextureAtlasSprite s = Sprites.get("glow");
        if (layer == null || mc.level == null || s == null) return null;
        ShaderQuad q = new ShaderQuad(mc.level, x, y, z, s, layer);
        mc.particleEngine.add(q);
        return q;
    }

    /** shader data: the tint and one byte (0..255) */
    ShaderQuad data(int rgb, int value) {
        setColor(((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f);
        setAlpha(Math.max(0, Math.min(255, value)) / 255f);
        return this;
    }

    ShaderQuad size(float half) { quadSize = half; return this; }

    /** moves it (smoothly between frames) */
    void moveTo(double x, double y, double z) {
        xo = this.x; yo = this.y; zo = this.z;
        setPos(x, y, z);
    }

    /** jumps without the in-between frame (for the sky, which must stay glued to the camera) */
    void jumpTo(double x, double y, double z) {
        setPos(x, y, z);
        xo = x; yo = y; zo = z;
    }

    @Override
    public void tick() {
        xo = x; yo = y; zo = z;
        age = 0;
    }

    @Override protected float getU0() { return 0f; }
    @Override protected float getU1() { return 1f; }
    @Override protected float getV0() { return 0f; }
    @Override protected float getV1() { return 1f; }

    @Override protected Layer getLayer() { return layer; }

    /** wraiths stand upright, turning only round their own axis (looking down at one doesn't lay it flat) */
    @Override public FacingCameraMode getFacingCameraMode() {
        return layer != null && layer == WRAITH ? FacingCameraMode.LOOKAT_Y : super.getFacingCameraMode();
    }

    @Override protected int getLightCoords(float partialTick) { return 0xF000F0; }
}
