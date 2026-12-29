package com.iamababymod.compat;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Сохранение с реестрами, как в 1.21; самих реестров в 1.20.1 не нужно, поэтому вместо них null. */
public abstract class BoxBlockEntity extends RandomizableContainerBlockEntity {
    protected BoxBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void load(CompoundTag tag) {
        loadAdditional(tag, null);
    }

    @Override
    public void saveAdditional(CompoundTag tag) {
        saveAdditional(tag, null);
    }

    public void loadAdditional(CompoundTag tag, @Nullable HolderLookup.Provider registries) {
        super.load(tag);
    }

    public void saveAdditional(CompoundTag tag, @Nullable HolderLookup.Provider registries) {
        super.saveAdditional(tag);
    }

    @Override
    public CompoundTag getUpdateTag() {
        return getUpdateTag(null);
    }

    public CompoundTag getUpdateTag(@Nullable HolderLookup.Provider registries) {
        return super.getUpdateTag();
    }

    public CompoundTag saveWithoutMetadata(@Nullable HolderLookup.Provider registries) {
        return saveWithoutMetadata();
    }

    public CompoundTag saveCustomOnly(@Nullable HolderLookup.Provider registries) {
        return saveWithoutMetadata();
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet) {
        onDataPacket(net, packet, null);
    }

    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet, @Nullable HolderLookup.Provider registries) {
        super.onDataPacket(net, packet);
    }

    /** В 1.21 видимую область задаёт рисовальщик, в 1.20.1 — сам блок; берём с запасом на самые большие. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(getBlockPos()).inflate(2).expandTowards(0, 1.5, 0);
    }
}
