package oc.wastelands.client;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import oc.wastelands.WastelandsSMP;
import oc.wastelands.status.PlayerStatus;

public class StatusScreen extends Screen
{
    private enum Status
    {
        AVAILABLE("Available", Formatting.GREEN, "available"),
        DO_NOT_DISTURB("Do not disturb", Formatting.RED, "dnd"),
        IN_CHARACTER("In character", Formatting.AQUA, "in_character"),
        OUT_OF_CHARACTER("Out of character", Formatting.GOLD, "ooc"),
        TWITCH("Streaming", Formatting.LIGHT_PURPLE, "twitch"),
        RECORDING("Recording", Formatting.RED, "youtube"),
        NEITHER("Not streaming/recording", Formatting.WHITE, "off_air");

        private final String label;
        private final Formatting color;
        private final Identifier sprite;

        Status(String label, Formatting color, String sprite)
        {
            this.label = label;
            this.color = color;
            this.sprite = WastelandsSMP.id("status/" + sprite);
        }

        private Text text()
        {
            return Text.literal(label).formatted(color);
        }
    }

    private Status availability = Status.AVAILABLE;
    private Status character = Status.OUT_OF_CHARACTER;
    private Status streaming = Status.NEITHER;

    public StatusScreen()
    {
        super(Text.literal("Player Status"));
    }

    @Override
    protected void init()
    {
        PlayerStatus saved = client != null && client.player != null
            ? ClientPlayerStatuses.get(client.player.getUuid()) : PlayerStatus.DEFAULT;
        availability = saved.availability() == 1 ? Status.DO_NOT_DISTURB : Status.AVAILABLE;
        character = saved.character() == 1 ? Status.IN_CHARACTER : Status.OUT_OF_CHARACTER;
        streaming = switch (saved.streaming()) {
            case 1 -> Status.TWITCH;
            case 2 -> Status.RECORDING;
            default -> Status.NEITHER;
        };

        int left = width / 2 - 100;
        int top = height / 2 - 55;

        ButtonWidget availabilityButton = addDrawableChild(ButtonWidget.builder(availability.text(), button -> {
            availability = availability == Status.AVAILABLE ? Status.DO_NOT_DISTURB : Status.AVAILABLE;
            button.setMessage(availability.text());
            saveStatus();
        }).dimensions(left, top, 200, 20).build());

        ButtonWidget characterButton = addDrawableChild(ButtonWidget.builder(character.text(), button -> {
            character = character == Status.IN_CHARACTER ? Status.OUT_OF_CHARACTER : Status.IN_CHARACTER;
            button.setMessage(character.text());
            saveStatus();
        }).dimensions(left, top + 32, 200, 20).build());

        ButtonWidget streamingButton = addDrawableChild(ButtonWidget.builder(streaming.text(), button -> {
            streaming = switch (streaming) {
                case NEITHER -> Status.TWITCH;
                case TWITCH -> Status.RECORDING;
                default -> Status.NEITHER;
            };
            button.setMessage(streaming.text());
            saveStatus();
        }).dimensions(left, top + 64, 200, 20).build());

        boolean canUpdate = ClientPlayerStatuses.canUpdate();
        availabilityButton.active = canUpdate;
        characterButton.active = canUpdate;
        streamingButton.active = canUpdate;

        ButtonWidget resetButton = addDrawableChild(ButtonWidget.builder(Text.literal("Reset"), button -> {
            ClientPlayerStatuses.setLocal(PlayerStatus.DEFAULT);
            refreshStatus();
        }).dimensions(left, top + 100, 98, 20).build());
        resetButton.active = canUpdate;

        addDrawableChild(ButtonWidget.builder(Text.literal("Close"), button -> close())
            .dimensions(left + 102, top + 100, 98, 20).build());
    }

    private void saveStatus()
    {
        ClientPlayerStatuses.setLocal(new PlayerStatus(
            availability == Status.DO_NOT_DISTURB ? 1 : 0,
            character == Status.IN_CHARACTER ? 1 : 0,
            streaming == Status.TWITCH ? 1 : streaming == Status.RECORDING ? 2 : 0
        ));
    }

    public void refreshStatus()
    {
        clearAndInit();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta)
    {
        super.render(context, mouseX, mouseY, delta);

        int left = width / 2 - 100;
        int top = height / 2 - 55;
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, top - 28, 0xFFFFFF);
        context.drawTextWithShadow(textRenderer, "Availability", left, top - 10, 0xFFFFFF);
        context.drawTextWithShadow(textRenderer, "Character", left, top + 22, 0xFFFFFF);
        context.drawTextWithShadow(textRenderer, "Streaming", left, top + 54, 0xFFFFFF);
        context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, availability.sprite, left + 8, top + 6, 4, 8);
        context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, character.sprite, left + 8, top + 38, 4, 8);
        context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, streaming.sprite, left + 8, top + 70, 4, 8);
        if (!ClientPlayerStatuses.canUpdate())
        {
            context.drawCenteredTextWithShadow(textRenderer, "Server does not support player status", width / 2, top + 125, 0xFF5555);
        }
    }

    @Override
    public boolean shouldPause()
    {
        return false;
    }
}