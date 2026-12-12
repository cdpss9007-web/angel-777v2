package com.example.angelporcelainfly.effect;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.ArrayList;
import java.util.List;

/**
 * 聖潔之光（Sacred Light）：
 * 當 4 位白瓷天使聚集在 77 格內時，周圍 77 格內的玩家與友善生物自動獲得的正面祝福光環。
 */
public class SacredLightEffect extends MobEffect {

    public SacredLightEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xF7E39C);
        this.addAttributeModifier(
                Attributes.MOVEMENT_SPEED,
                ResourceLocation.fromNamespaceAndPath(AngelPorcelainFlyMod.MOD_ID, "sacred_light_speed"),
                0.20D,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
        );
        this.addAttributeModifier(
                Attributes.ARMOR,
                ResourceLocation.fromNamespaceAndPath(AngelPorcelainFlyMod.MOD_ID, "sacred_light_armor"),
                4.0D,
                AttributeModifier.Operation.ADD_VALUE
        );
        this.addAttributeModifier(
                Attributes.ATTACK_DAMAGE,
                ResourceLocation.fromNamespaceAndPath(AngelPorcelainFlyMod.MOD_ID, "sacred_light_damage"),
                2.0D,
                AttributeModifier.Operation.ADD_VALUE
        );
        this.addAttributeModifier(
                Attributes.LUCK,
                ResourceLocation.fromNamespaceAndPath(AngelPorcelainFlyMod.MOD_ID, "sacred_light_luck"),
                0.5D,
                AttributeModifier.Operation.ADD_VALUE
        );
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 40 == 0;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (!entity.level().isClientSide) {
            if (entity.getHealth() < entity.getMaxHealth()) {
                entity.heal(1.0F + (amplifier * 0.5F));
            }
            // 溫和淨化負面異常狀態
            List<MobEffectInstance> toRemove = new ArrayList<>();
            for (MobEffectInstance inst : entity.getActiveEffects()) {
                if (!inst.getEffect().value().isBeneficial()
                        && inst.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                    toRemove.add(inst);
                }
            }
            for (MobEffectInstance harmful : toRemove) {
                entity.removeEffect(harmful.getEffect());
            }
        }
        return true;
    }
}
