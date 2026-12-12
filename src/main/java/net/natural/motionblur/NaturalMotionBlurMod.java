package net.natural.motionblur;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.IExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.network.NetworkConstants;

@Mod(NaturalMotionBlurMod.ID)
public class NaturalMotionBlurMod {
    public static final String ID = "naturalmotionblur";

    public NaturalMotionBlurMod() {
        // client-only mod: don't require it on the server / don't complain when joining vanilla servers
        ModLoadingContext.get().registerExtensionPoint(IExtensionPoint.DisplayTest.class,
                () -> new IExtensionPoint.DisplayTest(() -> NetworkConstants.IGNORESERVERONLY, (remote, isServer) -> true));

        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, MotionBlurConfig.SPEC);

        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientBootstrap::registerConfigScreen);
    }
}
