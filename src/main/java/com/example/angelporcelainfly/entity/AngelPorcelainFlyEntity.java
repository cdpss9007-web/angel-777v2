package com.example.angelporcelainfly.entity;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import com.example.angelporcelainfly.block.entity.SacredLightCloudBlockEntity;
import com.example.angelporcelainfly.item.SacredLightCloudItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.util.AirAndWaterRandomPos;
import net.minecraft.world.entity.ai.util.HoverRandomPos;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.EnumSet;
import java.util.Optional;

public class AngelPorcelainFlyEntity extends PathfinderMob implements FlyingAnimal {

    public static final double CLOUD_MAX_DISTANCE = 16.0D;
    public static final double CLOUD_WANDER_RADIUS = 13.0D;
    public static final int SPARE_CLOUD_SEARCH_RADIUS = 48;

    private static final EntityDataAccessor<Boolean> STATUE_MODE =
            SynchedEntityData.defineId(AngelPorcelainFlyEntity.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Integer> ANGEL_VARIANT =
            SynchedEntityData.defineId(AngelPorcelainFlyEntity.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Optional<BlockPos>> BOUND_CLOUD_POS =
            SynchedEntityData.defineId(AngelPorcelainFlyEntity.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);

    private static final EntityDataAccessor<Boolean> IN_SACRED_CHOIR =
            SynchedEntityData.defineId(AngelPorcelainFlyEntity.class, EntityDataSerializers.BOOLEAN);

    private static final DustColorTransitionOptions BACK_HALO_PARTICLE =
            new DustColorTransitionOptions(
                    new Vector3f(1.00F, 0.98F, 0.92F),
                    new Vector3f(0.95F, 0.80F, 0.38F),
                    0.95F
            );

    private static final DustColorTransitionOptions FLOATING_MOTE_PARTICLE =
            new DustColorTransitionOptions(
                    new Vector3f(1.00F, 0.98F, 0.94F),
                    new Vector3f(0.92F, 0.74F, 0.34F),
                    0.68F
            );

    private float flightTilt = 0.0F;
    private float prevFlightTilt = 0.0F;
    private float wingFlapPhase = 0.0F;
    private float prevWingFlapPhase = 0.0F;
    private int cloudSearchCooldown = 0;

    public AngelPorcelainFlyEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.setNoGravity(true);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0D)
                .add(Attributes.FLYING_SPEED, 0.45D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6D)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATUE_MODE, false);
        builder.define(ANGEL_VARIANT, AngelVariant.LYRE.getId());
        builder.define(BOUND_CLOUD_POS, Optional.empty());
        builder.define(IN_SACRED_CHOIR, false);
    }

    public boolean isStatueMode() {
        return this.entityData.get(STATUE_MODE);
    }

    public void setStatueMode(boolean statueMode) {
        this.entityData.set(STATUE_MODE, statueMode);
        this.setNoAi(statueMode);
        if (statueMode) {
            this.setDeltaMovement(Vec3.ZERO);
            this.flightTilt = 0.0F;
            this.prevFlightTilt = 0.0F;
        } else {
            this.setNoGravity(true);
        }
    }

    public AngelVariant getAngelVariant() {
        return AngelVariant.byId(this.entityData.get(ANGEL_VARIANT));
    }

    public void setAngelVariant(AngelVariant variant) {
        this.entityData.set(ANGEL_VARIANT, variant.getId());
    }

    public boolean isInSacredChoir() {
        return this.entityData.get(IN_SACRED_CHOIR);
    }

    public void setInSacredChoir(boolean inChoir) {
        this.entityData.set(IN_SACRED_CHOIR, inChoir);
    }

    public boolean hasBoundCloud() {
        return this.entityData.get(BOUND_CLOUD_POS).isPresent();
    }

    @Nullable
    public BlockPos getBoundCloudPos() {
        return this.entityData.get(BOUND_CLOUD_POS).orElse(null);
    }

    public void bindToCloud(BlockPos pos) {
        this.entityData.set(BOUND_CLOUD_POS, Optional.of(pos.immutable()));
    }

    public void clearBoundCloud() {
        this.entityData.set(BOUND_CLOUD_POS, Optional.empty());
    }

    /**
     * 當綁定的聖潔之光白雲朵被破壞或消失時呼叫：
     * 自動解除綁定，並立即搜尋周圍多餘的空閒白雲朵進行重新綁定。
     */
    public void onBoundCloudRemoved(@Nullable BlockPos removedPos) {
        this.clearBoundCloud();
        if (!this.level().isClientSide) {
            this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.75F, 0.75F);
            this.searchAndBindSpareCloud(removedPos);
        }
    }

    public boolean searchAndBindSpareCloud() {
        return searchAndBindSpareCloud(null);
    }

    public boolean searchAndBindSpareCloud(@Nullable BlockPos excludedPos) {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return false;
        }
        if (this.hasBoundCloud()) {
            return true;
        }

        BlockPos origin = this.blockPosition();
        BlockPos bestPos = null;
        double bestDistSqr = Double.MAX_VALUE;
        Vec3 myPos = this.position();

        // 掃描周圍 48 格內的方塊實體，尋找未被其他天使佔用的「多餘聖潔之光白雲朵」
        int r = SPARE_CLOUD_SEARCH_RADIUS;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -24; dy <= 24; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    if (excludedPos != null && cursor.equals(excludedPos)) {
                        continue;
                    }
                    if (!serverLevel.isLoaded(cursor)) {
                        continue;
                    }
                    if (!serverLevel.getBlockState(cursor).is(AngelPorcelainFlyMod.SACRED_LIGHT_CLOUD.get())) {
                        continue;
                    }
                    if (serverLevel.getBlockEntity(cursor) instanceof SacredLightCloudBlockEntity cloudBE) {
                        if (!cloudBE.hasBoundAngel()) {
                            double distSqr = myPos.distanceToSqr(Vec3.atCenterOf(cursor));
                            if (distSqr < bestDistSqr) {
                                bestDistSqr = distSqr;
                                bestPos = cursor.immutable();
                            }
                        }
                    }
                }
            }
        }

        if (bestPos != null && serverLevel.getBlockEntity(bestPos) instanceof SacredLightCloudBlockEntity targetCloud) {
            targetCloud.setBoundAngelUuid(this.getUUID());
            this.bindToCloud(bestPos);
            this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.85F, 1.25F);
            SacredLightCloudBlockEntity.spawnBindLinkParticles(
                    serverLevel,
                    Vec3.atCenterOf(bestPos),
                    this.position().add(0.0D, 0.9D, 0.0D)
            );
            return true;
        }

        return false;
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new CloudTetheredFlyingGoal(this, 1.0D));
        this.goalSelector.addGoal(2, new FreeAngelFlyingGoal(this, 1.0D));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return super.mobInteract(player, hand);
        }

        ItemStack held = player.getItemInHand(hand);
        // 手持聖潔之光白雲朵右鍵天使，可為未綁定的天使搜尋或放置/提示
        if (held.getItem() instanceof SacredLightCloudItem) {
            if (!this.level().isClientSide && !this.hasBoundCloud()) {
                if (this.searchAndBindSpareCloud()) {
                    return InteractionResult.SUCCESS;
                }
            }
        }

        if (player.isShiftKeyDown()) {
            if (!this.level().isClientSide) {
                boolean next = !this.isStatueMode();
                this.setStatueMode(next);
                this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, next ? 0.85F : 1.2F);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void tick() {
        super.tick();
        this.prevFlightTilt = this.flightTilt;
        this.prevWingFlapPhase = this.wingFlapPhase;

        if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
            this.tickCloudTether(serverLevel);
        }

        if (this.isStatueMode()) {
            this.flightTilt = 0.0F;
            return;
        }

        Vec3 delta = this.getDeltaMovement();
        double horizontalSpeed = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        float targetTilt = (float) Mth.clamp(horizontalSpeed * 2.2D, 0.0D, 0.32D);
        if (this.isFlying()) {
            targetTilt = Math.max(targetTilt, 0.10F);
        }
        this.flightTilt = Mth.lerp(0.15F, this.flightTilt, targetTilt);

        float speedFactor = Mth.clamp(this.flightTilt / 0.30F, 0.0F, 1.0F);
        float flapSpeed = Mth.lerp(speedFactor, 0.24F, 0.46F);
        this.wingFlapPhase += flapSpeed;

        if (this.level().isClientSide) {
            this.spawnFloatingPlatinumParticles(horizontalSpeed);
        }
    }

    private void tickCloudTether(ServerLevel serverLevel) {
        BlockPos cloudPos = this.getBoundCloudPos();
        if (cloudPos != null) {
            if (serverLevel.isLoaded(cloudPos)) {
                boolean cloudExists = serverLevel.getBlockState(cloudPos).is(AngelPorcelainFlyMod.SACRED_LIGHT_CLOUD.get());
                if (!cloudExists) {
                    // 白雲朵已消失 -> 自動解除綁定並立即搜尋多餘的雲朵綁定
                    this.onBoundCloudRemoved(cloudPos);
                    return;
                }
                if (serverLevel.getBlockEntity(cloudPos) instanceof SacredLightCloudBlockEntity cloudBE) {
                    if (!cloudBE.hasBoundAngel()) {
                        cloudBE.setBoundAngelUuid(this.getUUID());
                    } else if (!this.getUUID().equals(cloudBE.getBoundAngelUuid())) {
                        // 若該雲朵已綁定其他天使，解除並另尋空閒雲朵
                        this.clearBoundCloud();
                        this.searchAndBindSpareCloud(cloudPos);
                        return;
                    }
                }
            }

            // 嚴格限制天使不可離開綁定的白雲朵 16 格外
            Vec3 cloudCenter = Vec3.atCenterOf(cloudPos);
            Vec3 offset = this.position().subtract(cloudCenter);
            double dist = offset.length();

            if (dist > 14.0D && !this.isStatueMode()) {
                this.getNavigation().moveTo(cloudCenter.x, cloudCenter.y + 1.2D, cloudCenter.z, 1.15D);
            }

            if (dist > CLOUD_MAX_DISTANCE) {
                Vec3 dir = offset.normalize();
                Vec3 clampedPos = cloudCenter.add(dir.scale(CLOUD_MAX_DISTANCE - 0.15D));
                this.setPos(clampedPos.x, clampedPos.y, clampedPos.z);

                Vec3 inwardVel = dir.scale(-0.18D);
                this.setDeltaMovement(inwardVel);
                this.getNavigation().stop();
            }
        } else {
            // 未綁定白雲朵時，定期自動搜尋周圍多餘的空閒白雲朵綁定
            if (++this.cloudSearchCooldown >= 25) {
                this.cloudSearchCooldown = 0;
                this.searchAndBindSpareCloud();
            }
        }
    }

    private void spawnFloatingPlatinumParticles(double horizontalSpeed) {
        float yawRad = this.yBodyRot * Mth.DEG_TO_RAD;
        double backX = Math.sin(yawRad);
        double backZ = -Math.cos(yawRad);
        double rightX = Math.cos(yawRad);
        double rightZ = Math.sin(yawRad);

        // 1. 背後白金光核心粒子
        if (this.tickCount % 2 == 0 || horizontalSpeed > 0.05D) {
            double px = this.getX() + backX * 0.30D + (this.random.nextDouble() - 0.5D) * 0.32D;
            double py = this.getY() + 0.92D + (this.random.nextDouble() - 0.5D) * 0.34D;
            double pz = this.getZ() + backZ * 0.30D + (this.random.nextDouble() - 0.5D) * 0.32D;

            this.level().addParticle(
                    BACK_HALO_PARTICLE,
                    px, py, pz,
                    backX * 0.025D,
                    0.010D,
                    backZ * 0.025D
            );
        }

        // 2. 周身無重力漂浮光塵
        if (this.tickCount % 2 == 0) {
            double angle = this.random.nextDouble() * Math.PI * 2.0D;
            double radius = 0.45D + this.random.nextDouble() * 0.80D;
            double px = this.getX() + Math.cos(angle) * radius;
            double py = this.getY() + 0.35D + this.random.nextDouble() * 1.40D;
            double pz = this.getZ() + Math.sin(angle) * radius;

            double driftX = -Math.sin(angle) * 0.008D + (this.random.nextDouble() - 0.5D) * 0.005D;
            double driftY = 0.012D + this.random.nextDouble() * 0.012D;
            double driftZ = Math.cos(angle) * 0.008D + (this.random.nextDouble() - 0.5D) * 0.005D;

            this.level().addParticle(FLOATING_MOTE_PARTICLE, px, py, pz, driftX, driftY, driftZ);
        }

        // 3. 光球天使專屬掌心星芒微光 + 聖潔共鳴音符點綴
        if (this.getAngelVariant() == AngelVariant.LIGHT_ORB && this.tickCount % 4 == 0) {
            double frontX = -backX * 0.34D;
            double frontZ = -backZ * 0.34D;
            this.level().addParticle(
                    ParticleTypes.END_ROD,
                    this.getX() + frontX + (this.random.nextDouble() - 0.5D) * 0.14D,
                    this.getY() + 0.72D + (this.random.nextDouble() - 0.5D) * 0.14D,
                    this.getZ() + frontZ + (this.random.nextDouble() - 0.5D) * 0.14D,
                    0.0D, 0.014D, 0.0D
            );
        } else if (this.tickCount % 8 == 0) {
            double angle = this.random.nextDouble() * Math.PI * 2.0D;
            double radius = 0.50D + this.random.nextDouble() * 0.70D;
            double px = this.getX() + Math.cos(angle) * radius;
            double py = this.getY() + 0.55D + this.random.nextDouble() * 1.15D;
            double pz = this.getZ() + Math.sin(angle) * radius;

            this.level().addParticle(
                    ParticleTypes.END_ROD,
                    px, py, pz,
                    (this.random.nextDouble() - 0.5D) * 0.006D,
                    0.015D,
                    (this.random.nextDouble() - 0.5D) * 0.006D
            );
        }

        // 4. 振翅翼尖微光
        float prevSin = Mth.sin(this.prevWingFlapPhase);
        float currSin = Mth.sin(this.wingFlapPhase);
        if (prevSin < 0.0F && currSin >= 0.0F) {
            for (int side : new int[]{-1, 1}) {
                double span = 0.68D * side;
                double wx = this.getX() + backX * 0.24D + rightX * span;
                double wy = this.getY() + 1.05D;
                double wz = this.getZ() + backZ * 0.24D + rightZ * span;

                this.level().addParticle(
                        FLOATING_MOTE_PARTICLE,
                        wx, wy, wz,
                        rightX * side * 0.016D,
                        -0.005D,
                        rightZ * side * 0.016D
                );
            }
        }
    }

    public float getFlightTilt(float partialTick) {
        if (this.isStatueMode()) {
            return 0.0F;
        }
        return Mth.lerp(partialTick, this.prevFlightTilt, this.flightTilt);
    }

    @Override
    public boolean isFlying() {
        return !this.isStatueMode() && !this.onGround();
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("StatueMode", this.isStatueMode());
        tag.putInt("AngelVariant", this.getAngelVariant().getId());
        BlockPos cloudPos = this.getBoundCloudPos();
        if (cloudPos != null) {
            tag.putInt("BoundCloudX", cloudPos.getX());
            tag.putInt("BoundCloudY", cloudPos.getY());
            tag.putInt("BoundCloudZ", cloudPos.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("StatueMode")) {
            this.setStatueMode(tag.getBoolean("StatueMode"));
        }
        if (tag.contains("AngelVariant")) {
            this.setAngelVariant(AngelVariant.byId(tag.getInt("AngelVariant")));
        }
        if (tag.contains("BoundCloudX") && tag.contains("BoundCloudY") && tag.contains("BoundCloudZ")) {
            this.bindToCloud(new BlockPos(
                    tag.getInt("BoundCloudX"),
                    tag.getInt("BoundCloudY"),
                    tag.getInt("BoundCloudZ")
            ));
        } else {
            this.clearBoundCloud();
        }
    }

    /**
     * 綁定聖潔之光白雲朵時的專屬飛行 AI：只在白雲朵半徑 13 格內優雅盤旋，絕不亂飛亂跑。
     */
    private static class CloudTetheredFlyingGoal extends Goal {
        private final AngelPorcelainFlyEntity angel;
        private final double speedModifier;

        public CloudTetheredFlyingGoal(AngelPorcelainFlyEntity angel, double speedModifier) {
            this.angel = angel;
            this.speedModifier = speedModifier;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return !this.angel.isStatueMode()
                    && this.angel.hasBoundCloud()
                    && this.angel.getNavigation().isDone()
                    && this.angel.getRandom().nextInt(12) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return !this.angel.isStatueMode()
                    && this.angel.hasBoundCloud()
                    && this.angel.getNavigation().isInProgress();
        }

        @Override
        public void start() {
            BlockPos cloudPos = this.angel.getBoundCloudPos();
            if (cloudPos == null) {
                return;
            }
            Vec3 center = Vec3.atCenterOf(cloudPos);
            double angle = this.angel.getRandom().nextDouble() * Math.PI * 2.0D;
            double radius = 1.5D + this.angel.getRandom().nextDouble() * (CLOUD_WANDER_RADIUS - 1.5D);
            double dy = (this.angel.getRandom().nextDouble() - 0.35D) * 5.0D;

            double tx = center.x + Math.cos(angle) * radius;
            double ty = Mth.clamp(center.y + 1.0D + dy, this.angel.level().getMinBuildHeight() + 2, this.angel.level().getMaxBuildHeight() - 4);
            double tz = center.z + Math.sin(angle) * radius;

            this.angel.getNavigation().moveTo(tx, ty, tz, this.speedModifier);
        }
    }

    /**
     * 未綁定白雲朵時的自由飛行 AI。
     */
    private static class FreeAngelFlyingGoal extends WaterAvoidingRandomFlyingGoal {
        private final AngelPorcelainFlyEntity angel;

        public FreeAngelFlyingGoal(AngelPorcelainFlyEntity angel, double speedModifier) {
            super(angel, speedModifier);
            this.angel = angel;
        }

        @Override
        public boolean canUse() {
            return !this.angel.isStatueMode() && !this.angel.hasBoundCloud() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return !this.angel.isStatueMode() && !this.angel.hasBoundCloud() && super.canContinueToUse();
        }

        @Nullable
        @Override
        protected Vec3 getPosition() {
            Vec3 view = this.angel.getViewVector(0.0F);
            Vec3 hover = HoverRandomPos.getPos(this.angel, 8, 5, view.x, view.z, (float) (Math.PI / 2.0D), 3, 1);
            return hover != null ? hover : AirAndWaterRandomPos.getPos(this.angel, 8, 4, -2, view.x, view.z, (float) (Math.PI / 2.0D));
        }
    }
}
