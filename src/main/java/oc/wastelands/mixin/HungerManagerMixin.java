package oc.wastelands.mixin;

import net.minecraft.entity.player.HungerManager;
import oc.wastelands.species.HungerCapacity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(HungerManager.class)
public abstract class HungerManagerMixin implements HungerCapacity
{
    @Unique
    private int wastelands$maxFoodLevel = 20;

    @Override
    @Unique
    public void setMaxFoodLevel(int maxFoodLevel)
    {
        wastelands$maxFoodLevel = maxFoodLevel;
    }

    @Override
    @Unique
    public int getMaxFoodLevel()
    {
        return wastelands$maxFoodLevel;
    }

    @ModifyConstant(method = "addInternal", constant = @Constant(intValue = 20))
    private int wastelands$modifyFoodLimit(int vanillaLimit)
    {
        return wastelands$maxFoodLevel;
    }

    @ModifyConstant(method = "update", constant = @Constant(intValue = 20))
    private int wastelands$modifyFullFoodLimit(int vanillaLimit)
    {
        return wastelands$maxFoodLevel;
    }

    @ModifyConstant(method = "update", constant = @Constant(intValue = 18))
    private int wastelands$modifyRegenFoodThreshold(int vanillaThreshold)
    {
        return Math.max(0, wastelands$maxFoodLevel - 2);
    }

    @ModifyConstant(method = "isNotFull", constant = @Constant(intValue = 20))
    private int wastelands$modifyNotFullThreshold(int vanillaLimit)
    {
        return wastelands$maxFoodLevel;
    }
}