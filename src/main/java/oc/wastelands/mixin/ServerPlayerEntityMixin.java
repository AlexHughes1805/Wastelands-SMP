package oc.wastelands.mixin;


import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.TeleportTarget;
import net.minecraft.world.GameMode;
import oc.wastelands.factions.FactionSpawns;
import oc.wastelands.factions.FactionStorage;
import oc.wastelands.lives.PlayerLivesState;


import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerEntity.class)
public class ServerPlayerEntityMixin
{
    @Inject(method = "changeGameMode", at = @At("HEAD"), cancellable = true)
    private void wastelands$restrictEliminatedGameMode(GameMode gameMode, CallbackInfoReturnable<Boolean> cir)
    {
        ServerPlayerEntity player = (ServerPlayerEntity)(Object)this;
        if (!PlayerLivesState.get(player.getEntityWorld().getServer()).canChangeGameMode(player.getUuid(), gameMode))
        {
            player.sendMessage(Text.literal("You have no lives left. An admin must reset your lives first."));
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "getRespawnTarget", at = @At("RETURN"), cancellable = true)
    private void wastelands$factionRespawn(boolean death, TeleportTarget.PostDimensionTransition transition,
        CallbackInfoReturnable<TeleportTarget> cir)
    {
        ServerPlayerEntity player = (ServerPlayerEntity)(Object)this;
        var server = player.getEntityWorld().getServer();
        var personalSpawn = player.getRespawn();
        TeleportTarget vanillaTarget = cir.getReturnValue();
        boolean dimensionAvailable = personalSpawn != null
            && server.getWorld(personalSpawn.respawnData().getDimension()) != null;
        if (!FactionSpawns.useFactionSpawn(death, personalSpawn != null,
            vanillaTarget.missingRespawnBlock(), dimensionAvailable))
        {
            return;
        }
        String faction = FactionStorage.get(server).factionGet(player.getUuid());
        TeleportTarget factionTarget = FactionSpawns.target(server, faction, vanillaTarget.missingRespawnBlock(), transition);
        if (factionTarget != null)
        {
            cir.setReturnValue(factionTarget);
        }
    }

    @Inject(method = "getPlayerListName", at = @At("HEAD"), cancellable = true)
    private void wastelands$playerListName(CallbackInfoReturnable<Text> cir)
    {
        ServerPlayerEntity player = (ServerPlayerEntity)(Object)this;
        String faction = FactionStorage.factionGet(player);

        Formatting formatting = Formatting.WHITE;
        if ("Zephyr".equalsIgnoreCase(faction))
        {
            formatting = Formatting.AQUA;
        }
        else if ("Terra".equalsIgnoreCase(faction))
        {
            formatting = Formatting.DARK_GREEN;
        }

        cir.setReturnValue(Text.literal(player.getName().getString()).formatted(formatting));
    }
}