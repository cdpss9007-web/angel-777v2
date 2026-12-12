package com.example.angelporcelainfly;

import com.example.angelporcelainfly.block.SacredLightCloudBlock;
import com.example.angelporcelainfly.block.entity.SacredLightCloudBlockEntity;
import com.example.angelporcelainfly.effect.SacredLightEffect;
import com.example.angelporcelainfly.entity.AngelPorcelainFlyEntity;
import com.example.angelporcelainfly.entity.AngelVariant;
import com.example.angelporcelainfly.item.AngelPorcelainFlyStatueItem;
import com.example.angelporcelainfly.item.AngelVariantSpawnEggItem;
import com.example.angelporcelainfly.item.SacredLightCloudItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(AngelPorcelainFlyMod.MOD_ID)
public class AngelPorcelainFlyMod {
    public static final String MOD_ID = "angelporcelainfly";

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, MOD_ID);
    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID);
    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(MOD_ID);
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    // 飛行白瓷天使實體（支援豎琴、號角、捲軸書本、光球四種聖物形態）
    public static final DeferredHolder<EntityType<?>, EntityType<AngelPorcelainFlyEntity>> ANGEL_PORCELAIN_FLY =
            ENTITY_TYPES.register("angel_porcelain_fly", () -> EntityType.Builder
                    .of(AngelPorcelainFlyEntity::new, MobCategory.CREATURE)
                    .sized(0.75F, 1.55F)
                    .clientTrackingRange(10)
                    .build("angel_porcelain_fly"));

    // 聖潔之光白雲朵方塊與方塊實體
    public static final DeferredBlock<SacredLightCloudBlock> SACRED_LIGHT_CLOUD =
            BLOCKS.register("sacred_light_cloud", () -> new SacredLightCloudBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.SNOW)
                            .strength(0.35F)
                            .sound(SoundType.WOOL)
                            .noCollission()
                            .noOcclusion()
                            .lightLevel(state -> 12)
                            .isViewBlocking((state, level, pos) -> false)
                            .isSuffocating((state, level, pos) -> false)
            ));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SacredLightCloudBlockEntity>> SACRED_LIGHT_CLOUD_BE =
            BLOCK_ENTITIES.register("sacred_light_cloud", () -> BlockEntityType.Builder
                    .of(SacredLightCloudBlockEntity::new, SACRED_LIGHT_CLOUD.get())
                    .build(null));

    public static final DeferredItem<Item> SACRED_LIGHT_CLOUD_ITEM =
            ITEMS.register("sacred_light_cloud", () -> new SacredLightCloudItem(
                    SACRED_LIGHT_CLOUD.get(), new Item.Properties()));

    // 四位天使雕像物品（豎琴 / 號角 / 捲軸書本 / 光球）
    public static final DeferredItem<Item> ANGEL_PORCELAIN_FLY_STATUE =
            ITEMS.register("angel_porcelain_fly_statue", () -> new AngelPorcelainFlyStatueItem(
                    AngelVariant.LYRE, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> ANGEL_PORCELAIN_HORN_STATUE =
            ITEMS.register("angel_porcelain_horn_statue", () -> new AngelPorcelainFlyStatueItem(
                    AngelVariant.HORN, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> ANGEL_PORCELAIN_SCROLL_STATUE =
            ITEMS.register("angel_porcelain_scroll_statue", () -> new AngelPorcelainFlyStatueItem(
                    AngelVariant.SCROLL_BOOK, new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> ANGEL_PORCELAIN_ORB_STATUE =
            ITEMS.register("angel_porcelain_orb_statue", () -> new AngelPorcelainFlyStatueItem(
                    AngelVariant.LIGHT_ORB, new Item.Properties().stacksTo(16)));

    // 四位天使生怪蛋
    public static final DeferredItem<Item> ANGEL_PORCELAIN_FLY_SPAWN_EGG =
            ITEMS.register("angel_porcelain_fly_spawn_egg", () -> new AngelVariantSpawnEggItem(
                    ANGEL_PORCELAIN_FLY, AngelVariant.LYRE, 0xFAF8F3, 0xE8C45A, new Item.Properties()));

    public static final DeferredItem<Item> ANGEL_PORCELAIN_HORN_SPAWN_EGG =
            ITEMS.register("angel_porcelain_horn_spawn_egg", () -> new AngelVariantSpawnEggItem(
                    ANGEL_PORCELAIN_FLY, AngelVariant.HORN, 0xFAF8F3, 0xF2B949, new Item.Properties()));

    public static final DeferredItem<Item> ANGEL_PORCELAIN_SCROLL_SPAWN_EGG =
            ITEMS.register("angel_porcelain_scroll_spawn_egg", () -> new AngelVariantSpawnEggItem(
                    ANGEL_PORCELAIN_FLY, AngelVariant.SCROLL_BOOK, 0xFAF8F3, 0xD9B36C, new Item.Properties()));

    public static final DeferredItem<Item> ANGEL_PORCELAIN_ORB_SPAWN_EGG =
            ITEMS.register("angel_porcelain_orb_spawn_egg", () -> new AngelVariantSpawnEggItem(
                    ANGEL_PORCELAIN_FLY, AngelVariant.LIGHT_ORB, 0xFFFDF5, 0xFFE382, new Item.Properties()));

    // 聖潔之光正面狀態效果
    public static final DeferredHolder<MobEffect, SacredLightEffect> SACRED_LIGHT_EFFECT =
            MOB_EFFECTS.register("sacred_light", SacredLightEffect::new);

    // 專屬創造模式物品欄
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ANGEL_FLY_TAB =
            CREATIVE_TABS.register("main", () -> CreativeModeTab.builder()
                    .title(Component.translatable("creativetab.angelporcelainfly.main"))
                    .icon(() -> new ItemStack(ANGEL_PORCELAIN_FLY_STATUE.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(SACRED_LIGHT_CLOUD_ITEM.get());
                        output.accept(ANGEL_PORCELAIN_FLY_STATUE.get());
                        output.accept(ANGEL_PORCELAIN_HORN_STATUE.get());
                        output.accept(ANGEL_PORCELAIN_SCROLL_STATUE.get());
                        output.accept(ANGEL_PORCELAIN_ORB_STATUE.get());
                        output.accept(ANGEL_PORCELAIN_FLY_SPAWN_EGG.get());
                        output.accept(ANGEL_PORCELAIN_HORN_SPAWN_EGG.get());
                        output.accept(ANGEL_PORCELAIN_SCROLL_SPAWN_EGG.get());
                        output.accept(ANGEL_PORCELAIN_ORB_SPAWN_EGG.get());
                    })
                    .build());

    public AngelPorcelainFlyMod(IEventBus modEventBus) {
        ENTITY_TYPES.register(modEventBus);
        BLOCKS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        ITEMS.register(modEventBus);
        MOB_EFFECTS.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);

        modEventBus.addListener(this::registerAttributes);
        modEventBus.addListener(this::addCreative);
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ANGEL_PORCELAIN_FLY.get(), AngelPorcelainFlyEntity.createAttributes().build());
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ANGEL_PORCELAIN_FLY_SPAWN_EGG);
            event.accept(ANGEL_PORCELAIN_HORN_SPAWN_EGG);
            event.accept(ANGEL_PORCELAIN_SCROLL_SPAWN_EGG);
            event.accept(ANGEL_PORCELAIN_ORB_SPAWN_EGG);
        } else if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(SACRED_LIGHT_CLOUD_ITEM);
        }
    }
}
