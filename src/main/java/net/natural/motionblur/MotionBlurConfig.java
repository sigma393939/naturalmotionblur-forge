package net.natural.motionblur;

import net.minecraftforge.common.ForgeConfigSpec;

public final class MotionBlurConfig {
    public enum BlurAlgorithm { BACKWARDS, CENTERED }

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue ENABLED;
    public static final ForgeConfigSpec.BooleanValue RENDER_F5;
    public static final ForgeConfigSpec.BooleanValue REFRESH_RATE_SCALING;
    public static final ForgeConfigSpec.BooleanValue DEPTH_BLUR;
    public static final ForgeConfigSpec.DoubleValue STRENGTH;
    public static final ForgeConfigSpec.EnumValue<BlurAlgorithm> ALGORITHM;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        ENABLED = b.comment("Toggle motion blur").define("enabled", true);
        RENDER_F5 = b.comment("Render the motion blur in third person (F5)").define("renderF5", true);
        REFRESH_RATE_SCALING = b.comment("Scale blur strength with FPS relative to the display refresh rate")
                .define("refreshRateScaling", true);
        DEPTH_BLUR = b.comment("Use depth information for movement blur (not compatible with Fabulous graphics)")
                .define("depthBlur", true);
        STRENGTH = b.comment("Blur intensity. 1.0 blurs frames ideally in correlation to the framerate.")
                .defineInRange("motionBlurStrength", 1.0D, 0.0D, 1000.0D);
        ALGORITHM = b.comment("BACKWARDS: better continuity, slight perceived input lag. CENTERED: more uniform, no perceived lag.")
                .defineEnum("blurAlgorithm", BlurAlgorithm.CENTERED);
        SPEC = b.build();
    }

    private MotionBlurConfig() {}

    public static void save() {
        SPEC.save();
    }
}
