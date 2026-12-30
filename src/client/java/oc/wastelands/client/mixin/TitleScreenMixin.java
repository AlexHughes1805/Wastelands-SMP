package oc.wastelands.client.mixin;

import java.util.List;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.SplashTextRenderer;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;
import oc.wastelands.WastelandsSMP;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen
{
    @Unique
    private static final Identifier WORMHOLE_LOGO = WastelandsSMP.id("textures/gui/wormhole_logo.png");
    @Unique
    private boolean wastelands$showLogo;
    @Unique
    private int wastelands$logoCenterX;
    @Unique
    private int wastelands$logoBottomY;

    @Shadow
    private boolean doBackgroundFade;
    @Shadow
    private long backgroundFadeStart;
    @Shadow
    private SplashTextRenderer splashText;

    protected TitleScreenMixin(Text title)
    {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void wastelands$replaceSingleplayer(CallbackInfo ci)
    {
        splashText = null;
        wastelands$showLogo = false;
        for (var element : List.copyOf(children()))
        {
            if (element instanceof ButtonWidget button)
            {
                if (button.getMessage().equals(Text.translatable("menu.singleplayer"))
                    || button.getMessage().equals(Text.translatable("menu.playdemo")))
                {
                    wastelands$logoCenterX = button.getX() + button.getWidth() / 2;
                    wastelands$logoBottomY = button.getY() + button.getHeight();
                    wastelands$showLogo = true;
                    remove(button);
                }
                else if (button.getMessage().equals(Text.translatable("menu.resetdemo")))
                {
                    remove(button);
                }
            }
        }

        if (wastelands$showLogo)
        {
            int bottom = 0;
            for (var element : children())
            {
                if (element instanceof ButtonWidget button && button.getY() >= wastelands$logoBottomY + 4)
                {
                    bottom = Math.max(bottom, button.getY() + button.getHeight());
                }
            }
            int desiredHeight = (Math.min(300, width) * 1000 + 2892) / 2893;
            int needed = Math.max(0, desiredHeight - (wastelands$logoBottomY - 78));
            int shift = Math.min(Math.min(32, needed), Math.max(0, height - 14 - bottom));
            for (var element : children())
            {
                if (element instanceof ButtonWidget button && button.getY() >= wastelands$logoBottomY + 4)
                {
                    button.setY(button.getY() + shift);
                }
            }
            wastelands$logoBottomY += shift;
        }
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void wastelands$renderLogo(DrawContext context, int mouseX, int mouseY, float deltaTicks, CallbackInfo ci)
    {
        if (!wastelands$showLogo)
        {
            return;
        }
        int maxHeight = wastelands$logoBottomY - 78;
        int logoWidth = Math.min(Math.min(300, width), maxHeight * 2893 / 1000);
        if (logoWidth <= 0)
        {
            return;
        }
        int logoHeight = Math.max(1, logoWidth * 1000 / 2893);
        float alpha = 1.0F;
        if (doBackgroundFade)
        {
            float progress = MathHelper.clamp((Util.getMeasuringTimeMs() - backgroundFadeStart) / 2000.0F, 0.0F, 1.0F);
            alpha = MathHelper.clampedMap(progress, 0.5F, 1.0F, 0.0F, 1.0F);
        }
        context.drawTexture(RenderPipelines.GUI_TEXTURED, WORMHOLE_LOGO,
            wastelands$logoCenterX - logoWidth / 2, wastelands$logoBottomY - logoHeight,
            0, 0, logoWidth, logoHeight, 2893, 1000, 2893, 1000, ColorHelper.getWhite(alpha));
    }
}
