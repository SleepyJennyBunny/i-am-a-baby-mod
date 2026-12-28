package com.iamababymod.entity;

import com.iamababymod.MyMod;
import com.iamababymod.block.CozyBlock;
import com.iamababymod.diaper.Phrases;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Оживший мишка в ночном колпаке. Всю ночь обходит кроватку и отгоняет чудовищ подушкой, а на рассвете снова игрушка. */
public class TeddyEntity extends PathfinderMob {
    public static final int RADIUS = 14;
    @Nullable
    private UUID owner;
    private BlockPos post = BlockPos.ZERO;
    @Nullable
    private BlockPos seat;
    private static final EntityDataAccessor<Boolean> LEAVING = SynchedEntityData.defineId(TeddyEntity.class, EntityDataSerializers.BOOLEAN);
    private int leaving, nextWord;

    public TeddyEntity(EntityType<? extends TeddyEntity> type, Level level) {
        super(type, level);
        ((GroundPathNavigation) getNavigation()).setCanOpenDoors(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.34).add(Attributes.ATTACK_DAMAGE, 9)
                .add(Attributes.ATTACK_KNOCKBACK, 1.1).add(Attributes.FOLLOW_RANGE, 20).add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.STEP_HEIGHT, 1);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.6, 0.02F));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 6));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Creeper.class, 5, true, false, this::scares));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Monster.class, 5, true, false, this::scares));
    }

    /** Чудовищ с именем и боссов оставляет няне. */
    private boolean scares(LivingEntity mob) {
        return mob instanceof Enemy && !mob.hasCustomName() && mob.getMaxHealth() <= 100 && mob.blockPosition().closerThan(post, RADIUS);
    }

    public void guard(ServerPlayer player, BlockPos post, @Nullable BlockPos seat) {
        owner = player.getUUID();
        this.post = post;
        this.seat = seat;
        restrictTo(post, 5);
    }

    @Nullable
    public BlockPos seat() {
        return seat;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) level();
        Player player = owner == null ? null : level.getPlayerByUUID(owner);
        if (leaving > 0) {
            getNavigation().stop();
            if (--leaving == 0) {
                goHome();
            }
            return;
        }
        if (tickCount % 10 == 0) {
            boolean lost = seat != null && !(level.getBlockState(seat).is(MyMod.TEDDY) && level.getBlockState(seat).getValue(CozyBlock.Teddy.AWAY));
            boolean up = seat == null && player != null && !player.isSleeping() && getTarget() == null && tickCount > 100; // хозяин встал, пора обратно в обнимку
            if (level.isDay() || player == null || !player.isAlive() || player.distanceToSqr(post.getCenter()) > 48 * 48 || lost || up) {
                leaving = 24;
                entityData.set(LEAVING, true);
                setTarget(null);
                return;
            }
            for (Monster monster : level.getEntitiesOfClass(Monster.class, getBoundingBox().inflate(RADIUS), m -> m.getTarget() == player && scares(m))) {
                monster.setTarget(this); // «Эй! Сюда смотри»
            }
        }
        for (Creeper creeper : level.getEntitiesOfClass(Creeper.class, getBoundingBox().inflate(6), c -> !c.hasCustomName())) {
            creeper.setSwellDir(-1); // при мишке шипеть неприлично
        }
        if (getTarget() != null && !scares(getTarget())) {
            setTarget(null);
        }
        if (getTarget() == null && !blockPosition().closerThan(post, 6) && getNavigation().isDone()) {
            getNavigation().moveTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5, 0.9);
        }
    }

    /** Помахал лапой и снова стал игрушкой. */
    private void goHome() {
        ServerLevel level = (ServerLevel) level();
        level.sendParticles(ParticleTypes.HEART, getX(), getY() + 1, getZ(), 4, 0.3, 0.2, 0.3, 0.02);
        level.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.5, getZ(), 10, 0.2, 0.3, 0.2, 0.01);
        playSound(MyMod.SOUND_TEDDY.get(), 0.7F, 1.2F);
        if (seat != null) {
            sitBack(level, seat);
        }
        discard();
    }

    public static void sitBack(ServerLevel level, BlockPos seat) {
        BlockState state = level.getBlockState(seat);
        if (state.is(MyMod.TEDDY) && state.getValue(CozyBlock.Teddy.AWAY)) {
            level.setBlock(seat, state.setValue(CozyBlock.Teddy.AWAY, false), Block.UPDATE_ALL);
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        swing(InteractionHand.MAIN_HAND);
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            playSound(MyMod.SOUND_BONK.get(), 0.9F, 1.15F);
            ((ServerLevel) level()).sendParticles(ParticleTypes.CLOUD, target.getX(), target.getY() + target.getBbHeight() * 0.8, target.getZ(), 6, 0.25, 0.2, 0.25, 0.03);
        }
        return hit;
    }

    /** Плюш не боится ни стрел, ни взрывов. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (!level().isClientSide && source.getEntity() != null && random.nextInt(3) == 0) {
            playSound(MyMod.SOUND_TEDDY.get(), 0.6F, 1.3F);
        }
        return false;
    }

    @Override
    protected InteractionResult mobInteract(Player who, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && who instanceof ServerPlayer player && tickCount >= nextWord) {
            nextWord = tickCount + 20;
            playSound(MyMod.SOUND_TEDDY.get(), 0.8F, 1);
            ((ServerLevel) level()).sendParticles(ParticleTypes.HEART, getX(), getY() + 1.2, getZ(), 2, 0.2, 0.1, 0.2, 0.02);
            player.sendSystemMessage(Component.translatable("nanny.iamababymod.say", getDisplayName(), Phrases.random("teddy_says", random)));
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LEAVING, false);
    }

    public boolean isLeaving() {
        return entityData.get(LEAVING);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WOOL_BREAK;
    }
}
