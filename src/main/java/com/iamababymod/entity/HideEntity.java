package com.iamababymod.entity;

import com.iamababymod.MyMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Местечко для пряток: игрок сидит внутри сундука, в листве или под одеялом, и его не видно. Shift — вылезти. */
public class HideEntity extends Entity {
    public HideEntity(EntityType<? extends HideEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static boolean fits(BlockState state) {
        return state.getBlock() instanceof ChestBlock || state.getBlock() instanceof BarrelBlock || state.getBlock() instanceof BedBlock || state.is(BlockTags.LEAVES);
    }

    public static boolean hide(ServerPlayer player, BlockPos pos) {
        if (player.isPassenger() || !fits(player.level().getBlockState(pos)) || !player.level().getEntitiesOfClass(HideEntity.class, new AABB(pos)).isEmpty()) {
            return false;
        }
        HideEntity spot = new HideEntity(MyMod.HIDE.get(), player.level());
        spot.setPos(Vec3.atBottomCenterOf(pos));
        player.level().addFreshEntity(spot);
        if (!player.startRiding(spot, true)) {
            spot.discard();
            return false;
        }
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && (!isVehicle() || !fits(level().getBlockState(blockPosition())))) {
            ejectPassengers();
            discard();
        }
    }

    /** Глаза чуть выше середины блока, а у бочки над крышкой: она глухая. */
    @Override
    protected void positionRider(Entity rider, MoveFunction move) {
        if (hasPassenger(rider)) {
            double eyes = level().getBlockState(blockPosition()).getBlock() instanceof BarrelBlock ? 1.1 : 0.8;
            move.accept(rider, getX(), getY() + eyes - rider.getEyeHeight(), getZ());
        }
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity rider) {
        for (int dy : new int[] {0, -1, 1, -2}) {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                Vec3 spot = DismountHelper.findSafeDismountLocation(rider.getType(), level(), blockPosition().relative(d).above(dy), false);
                if (spot != null) {
                    return spot;
                }
            }
        }
        return Vec3.atBottomCenterOf(blockPosition().above());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
