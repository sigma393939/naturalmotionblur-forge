package net.natural.motionblur;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = NaturalMotionBlurMod.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientForgeEvents {
    private ClientForgeEvents() {}

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        MotionBlurRenderer.onRenderLevel(event);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        while (ClientModEvents.TOGGLE_KEY.consumeClick()) {
            boolean now = !MotionBlurConfig.ENABLED.get();
            MotionBlurConfig.ENABLED.set(now);
            MotionBlurConfig.save();
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                mc.player.displayClientMessage(Component.literal("Motion Blur: " + (now ? "ON" : "OFF")), true);
            }
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterClientCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(build("motionblur"));
        d.register(build("mb"));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> build(String name) {
        return Commands.literal(name)
                .executes(ctx -> openConfigScreen())
                .then(Commands.argument("strength", FloatArgumentType.floatArg())
                        .executes(ctx -> setStrength(FloatArgumentType.getFloat(ctx, "strength"))));
    }

    private static int openConfigScreen() {
        Minecraft mc = Minecraft.getInstance();
        mc.tell(() -> mc.setScreen(new MotionBlurConfigScreen(null)));
        return 1;
    }

    private static int setStrength(float strength) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return 0;
        if (strength < 0.0f || strength >= 1000.0f) {
            mc.player.displayClientMessage(Component.literal("\u00a7cInvalid motion blur strength! Value must be between 0 and 1000."), false);
            return 0;
        }
        MotionBlurConfig.STRENGTH.set((double) strength);
        MotionBlurConfig.save();
        mc.player.displayClientMessage(Component.literal("Motion blur strength set to " + strength), false);
        return 1;
    }
}
