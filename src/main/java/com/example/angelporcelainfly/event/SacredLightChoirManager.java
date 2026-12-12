package com.example.angelporcelainfly.event;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import com.example.angelporcelainfly.entity.AngelPorcelainFlyEntity;
import com.example.angelporcelainfly.entity.AngelVariant;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 聖潔之光共鳴協調器：
 * 當 4 位（或以上）白瓷天使聚集在 77 格範圍內時，
 * 範圍 77 格內的玩家與友善生物自動接收「聖潔之光」正面狀態。
 */
@EventBusSubscriber(modid = AngelPorcelainFlyMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public class SacredLightChoirManager {

    public static final double CHOIR_RADIUS = 77.0D;
    private static final double CHOIR_RADIUS_SQR = CHOIR_RADIUS * CHOIR_RADIUS;

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 20 != 0) {
            return;
        }

        for (ServerLevel level : event.getServer().getAllLevels()) {
            processLevelChoirs(level);
        }
    }

    private static void processLevelChoirs(ServerLevel level) {
        List<AngelPorcelainFlyEntity> angels = new ArrayList<>();
        for (var entity : level.getAllEntities()) {
            if (entity instanceof AngelPorcelainFlyEntity angel && angel.isAlive()) {
                angels.add(angel);
            }
        }

        if (angels.size() < 4) {
            for (AngelPorcelainFlyEntity angel : angels) {
                angel.setInSacredChoir(false);
            }
            return;
        }

        Map<LivingEntity, Integer> blessedTargets = new HashMap<>();

        for (int i = 0; i < angels.size(); i++) {
            AngelPorcelainFlyEntity centerAngel = angels.get(i);
            List<AngelPorcelainFlyEntity> nearbyAngels = new ArrayList<>();
            Set<AngelVariant> distinctVariants = EnumSet.noneOf(AngelVariant.class);

            for (int j = 0; j < angels.size(); j++) {
                AngelPorcelainFlyEntity other = angels.get(j);
                if (centerAngel.distanceToSqr(other) <= CHOIR_RADIUS_SQR) {
                    nearbyAngels.add(other);
                    distinctVariants.add(other.getAngelVariant());
                }
            }

            boolean choirActive = nearbyAngels.size() >= 4;
            centerAngel.setInSacredChoir(choirActive);

            if (choirActive) {
                // 若四種聖物天使（豎琴、號角、捲軸書本、光球）齊聚，提升為聖潔之光 II
                int amplifier = (distinctVariants.size() >= 4) ? 1 : 0;

                AABB searchBox = centerAngel.getBoundingBox().inflate(CHOIR_RADIUS);
                List<LivingEntity> candidates = level.getEntitiesOfClass(
                        LivingEntity.class,
                        searchBox,
                        target -> target.isAlive()
                                && !(target instanceof AngelPorcelainFlyEntity)
                                && isPlayerOrFriendly(target)
                                && centerAngel.distanceToSqr(target) <= CHOIR_RADIUS_SQR
                );

                for (LivingEntity target : candidates) {
                    blessedTargets.merge(target, amplifier, Math::max);
                }
            }
        }

        for (Map.Entry<LivingEntity, Integer> entry : blessedTargets.entrySet()) {
            LivingEntity target = entry.getKey();
            int amplifier = entry.getValue();
            target.addEffect(new MobEffectInstance(
                    AngelPorcelainFlyMod.SACRED_LIGHT_EFFECT,
                    100, // 5 秒持續並每秒刷新，確保離開範圍後自然消退
                    amplifier,
                    true,
                    true,
                    true
            ));
        }
    }

    private static boolean isPlayerOrFriendly(LivingEntity entity) {
        if (entity instanceof Player player) {
            return !player.isSpectator();
        }
        if (entity instanceof Mob mob) {
            return !(mob instanceof Enemy);
        }
        return false;
    }
}
