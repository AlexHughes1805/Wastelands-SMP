package oc.wastelands.mixin;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import oc.wastelands.augments.Augment;
import oc.wastelands.augments.AugmentStorage;
import oc.wastelands.species.Species;
import oc.wastelands.species.SpeciesRegistry;
import oc.wastelands.species.SpeciesStorage;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(PlayerEntity.class)
public class PlayerEntityMixin
{

    @ModifyVariable(method = "addExhaustion", at = @At("HEAD"), argsOnly = true)
    private float wastelands$modifyExhaustion(float exhaustionAmount)
    {
        PlayerEntity self = (PlayerEntity)(Object)this;

        if (!(self instanceof ServerPlayerEntity player))
        {
            return exhaustionAmount;
        }

        Species species = SpeciesStorage.getSpeciesObj(player);
        Augment augment = AugmentStorage.getAugmentObj(player);

        if (species == SpeciesRegistry.get("skybourne"))
        {
            exhaustionAmount *= 1.2F;
        }

        if (species.slowHunger || augment.slowHunger)
        {
            exhaustionAmount *= 0.5F;
        }

        return exhaustionAmount;
    }
}

