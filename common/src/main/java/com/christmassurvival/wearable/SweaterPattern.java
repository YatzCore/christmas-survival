package com.christmassurvival.wearable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Up to {@link #MAX_LAYERS} tinted stencil layers painted over an Ugly Sweater's dyed base. */
public record SweaterPattern(List<Layer> layers) {
    public static final int MAX_LAYERS = 3;
    public static final SweaterPattern EMPTY = new SweaterPattern(List.of());

    public record Layer(StencilPattern pattern, DyeColor color) {
        public static final Codec<Layer> CODEC = RecordCodecBuilder.create(i -> i.group(
                StencilPattern.CODEC.fieldOf("pattern").forGetter(Layer::pattern),
                DyeColor.CODEC.fieldOf("color").forGetter(Layer::color)
        ).apply(i, Layer::new));
        public static final StreamCodec<ByteBuf, Layer> STREAM_CODEC = StreamCodec.composite(
                StencilPattern.STREAM_CODEC, Layer::pattern,
                DyeColor.STREAM_CODEC, Layer::color,
                Layer::new);
    }

    public static final Codec<SweaterPattern> CODEC = Layer.CODEC.sizeLimitedListOf(MAX_LAYERS)
            .xmap(SweaterPattern::new, SweaterPattern::layers);
    public static final StreamCodec<ByteBuf, SweaterPattern> STREAM_CODEC = Layer.STREAM_CODEC
            .apply(ByteBufCodecs.list(MAX_LAYERS))
            .map(SweaterPattern::new, SweaterPattern::layers);

    public SweaterPattern {
        layers = List.copyOf(layers);
    }

    public boolean isFull() {
        return layers.size() >= MAX_LAYERS;
    }

    /** A copy with one more layer, or {@code null} when already full. */
    @Nullable
    public SweaterPattern withLayer(StencilPattern pattern, DyeColor color) {
        if (isFull()) return null;
        List<Layer> next = new ArrayList<>(layers);
        next.add(new Layer(pattern, color));
        return new SweaterPattern(next);
    }

    /** The pattern whose full-set bonus is active: all {@link #MAX_LAYERS} layers the same. */
    @Nullable
    public StencilPattern fullSetPattern() {
        if (layers.size() < MAX_LAYERS) return null;
        StencilPattern first = layers.get(0).pattern();
        for (Layer layer : layers) {
            if (layer.pattern() != first) return null;
        }
        return first;
    }

    public int layerCount() {
        return layers.size();
    }

    public void appendTooltip(List<Component> tooltip) {
        for (Layer layer : layers) {
            tooltip.add(Component.translatable("tooltip.christmassurvival.sweater_layer",
                    Component.translatable("color.minecraft." + layer.color().getName()),
                    Component.translatable(layer.pattern().translationKey())).withStyle(ChatFormatting.DARK_GREEN));
        }
        StencilPattern full = fullSetPattern();
        if (full != null) {
            tooltip.add(Component.translatable("tooltip.christmassurvival.stencil.bonus." + full.getSerializedName())
                    .withStyle(ChatFormatting.GREEN));
        }
    }
}
