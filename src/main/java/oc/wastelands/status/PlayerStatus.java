package oc.wastelands.status;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record PlayerStatus(int availability, int character, int streaming)
{
    public static final PlayerStatus DEFAULT = new PlayerStatus(0, 0, 0);

    public static final Codec<PlayerStatus> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.intRange(0, 1).fieldOf("availability").forGetter(PlayerStatus::availability),
        Codec.intRange(0, 1).fieldOf("character").forGetter(PlayerStatus::character),
        Codec.intRange(0, 2).fieldOf("streaming").forGetter(PlayerStatus::streaming)
    ).apply(instance, PlayerStatus::new));

    public boolean isValid()
    {
        return availability >= 0 && availability <= 1
            && character >= 0 && character <= 1
            && streaming >= 0 && streaming <= 2;
    }
}