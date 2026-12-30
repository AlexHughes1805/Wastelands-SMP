package oc.wastelands.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import oc.wastelands.WastelandsSMP;
import oc.wastelands.client.ClientPlayerStatuses;
import oc.wastelands.status.PlayerStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerListHud.class)
public class PlayerListStatusMixin
{
    @Inject(method = "getPlayerName", at = @At("RETURN"), cancellable = true)
    private void wastelands$reserveStatusSpace(PlayerListEntry entry, CallbackInfoReturnable<Text> result)
    {
        if (ClientPlayerStatuses.contains(entry.getProfile().id()))
        {
            result.setReturnValue(result.getReturnValue().copy().append("     "));
        }
    }

    @WrapOperation(
        method = "render",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/DrawContext;drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;III)V")
    )
    private void wastelands$renderStatus(DrawContext context, TextRenderer textRenderer, Text name, int x, int y,
        int color, Operation<Void> original, @Local PlayerListEntry entry)
    {
        original.call(context, textRenderer, name, x, y, color);

        if (!ClientPlayerStatuses.contains(entry.getProfile().id()))
        {
            return;
        }

        PlayerStatus status = ClientPlayerStatuses.get(entry.getProfile().id());
        int iconX = x + textRenderer.getWidth(name) - textRenderer.getWidth("     ") + 1;
        Identifier availability = WastelandsSMP.id("status/" + (status.availability() == 1 ? "dnd" : "available"));
        Identifier character = WastelandsSMP.id("status/" + (status.character() == 1 ? "in_character" : "ooc"));
        String streamingName = switch (status.streaming()) {
            case 1 -> "twitch";
            case 2 -> "youtube";
            default -> "off_air";
        };

        context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, availability, iconX, y, 4, 8);
        context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, character, iconX + 5, y, 4, 8);
        context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, WastelandsSMP.id("status/" + streamingName), iconX + 10, y, 4, 8);
    }
}