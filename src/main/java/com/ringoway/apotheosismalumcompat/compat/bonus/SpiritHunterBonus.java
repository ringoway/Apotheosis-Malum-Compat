package com.ringoway.apotheosismalumcompat.compat.bonus;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.sammy.malum.registry.common.MalumAttachmentTypes;
import dev.shadowsoffire.apotheosis.socket.gem.GemClass;
import dev.shadowsoffire.apotheosis.socket.gem.GemInstance;
import dev.shadowsoffire.apotheosis.socket.gem.GemView;
import dev.shadowsoffire.apotheosis.socket.gem.Purity;
import dev.shadowsoffire.apotheosis.socket.gem.bonus.GemBonus;
import dev.shadowsoffire.apothic_attributes.modifiers.StackAttributeModifiersEvent;
import dev.shadowsoffire.placebo.codec.PlaceboCodecs;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.neoforge.common.util.AttributeTooltipContext;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.function.Consumer;

public class SpiritHunterBonus extends GemBonus {

    public static final Codec<SpiritHunterBonus> CODEC = RecordCodecBuilder.create(inst -> inst
            .group(
                    gemClass(),
                    Codec.STRING.fieldOf("desc").forGetter(a -> a.descKey),
                    BuiltInRegistries.ATTRIBUTE.holderByNameCodec().fieldOf("attribute").forGetter(a -> a.attribute),
                    PlaceboCodecs.enumCodec(AttributeModifier.Operation.class).fieldOf("operation").forGetter(a -> a.operation),
                    Purity.mapCodec(Codec.DOUBLE).fieldOf("values").forGetter(a -> a.values))
            .apply(inst, SpiritHunterBonus::new));

    protected final String descKey;
    protected final Holder<Attribute> attribute;
    protected final AttributeModifier.Operation operation;
    protected final Map<Purity, Double> values;

    public SpiritHunterBonus(
            GemClass gemClass,
            String descKey,
            Holder<Attribute> attribute,
            AttributeModifier.Operation operation,
            Map<Purity, Double> values
    ) {
        super(gemClass);
        this.descKey = descKey;
        this.attribute = attribute;
        this.operation = operation;
        this.values = values;
    }

    @Override
    public void doPostAttack(GemInstance inst, LivingEntity user, @Nullable Entity target) {
        if (target instanceof LivingEntity livingTarget && !livingTarget.level().isClientSide()) {
            livingTarget.getData(MalumAttachmentTypes.LIVING_SOUL_INFO).setExposed();
        }
    }

    @Override
    public void addModifiers(GemInstance inst, StackAttributeModifiersEvent event) {
        event.addModifier(
                this.attribute,
                this.createModifier(inst),
                inst.category().getSlots()
        );
    }

    public AttributeModifier createModifier(GemView gem) {
        double value = this.values.get(gem.purity());
        return new AttributeModifier(makeUniqueId(gem), value, this.operation);
    }

    @Override
    public void skipModifierIds(GemInstance gem, Consumer<ResourceLocation> skip) {
        skip.accept(makeUniqueId(gem));
    }

    @Override
    public Component getSocketBonusTooltip(GemView gemView, AttributeTooltipContext ctx) {
        Component attrComp = this.attribute.value().toComponent(this.createModifier(gemView), ctx.flag());
        Component descComp = Component.translatable(this.descKey).withStyle(ChatFormatting.YELLOW);
        return attrComp.copy().append(Component.literal(". ")).append(descComp);
    }

    @Override
    public boolean supports(Purity purity) {
        return this.values.containsKey(purity);
    }

    @Override
    public Codec<? extends GemBonus> getCodec() {
        return CODEC;
    }
}
