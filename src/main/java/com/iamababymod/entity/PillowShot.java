package com.iamababymod.entity;

import com.iamababymod.MyMod;
import com.iamababymod.item.PillowItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** Летящая подушка. Игрок свою потом подберёт, а у няни они не кончаются. */
public class PillowShot extends ThrowableItemProjectile {
    public PillowShot(EntityType<? extends PillowShot> type, Level level) {
        super(type, level);
    }

    public PillowShot(Level level, LivingEntity thrower) {
        super(MyMod.PILLOW_SHOT.get(), thrower, level);
    }

    @Override
    protected Item getDefaultItem() {
        return MyMod.PILLOW.get();
    }

    @Override
    protected double getDefaultGravity() {
        return 0.045;
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (!(hit.getEntity() instanceof LivingEntity target) || !(level() instanceof ServerLevel)) {
            return;
        }
        PillowItem.bonk(target, position().subtract(getDeltaMovement()), 0.5);
        if (target instanceof NannyEntity nanny && getOwner() instanceof ServerPlayer player) {
            nanny.pillow().hit(player);
        } else if (target instanceof ServerPlayer player && getOwner() instanceof NannyEntity nanny) {
            nanny.pillow().landed(player);
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel level) {
            PillowItem.feathers(level, position(), 8);
            if (getOwner() instanceof ServerPlayer player && !player.getAbilities().instabuild) {
                ItemStack pillow = getItem().copy();
                if (player.isAlive() && player.level() == level && player.getInventory().getFreeSlot() >= 0 && distanceToSqr(player) < 900) {
                    com.iamababymod.diaper.DiaperLogic.give(player, pillow); // сама возвращается в руки: бой не ждёт
                } else {
                    spawnAtLocation(pillow);
                }
            }
            discard();
        }
    }
}
