package com.iamababymod.block;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperData;
import com.iamababymod.diaper.DiaperDesign;
import com.iamababymod.diaper.DiaperDesign.Pattern;
import javax.annotation.Nullable;
import com.iamababymod.item.DiaperPackItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Сколько подгузников в пачке и какого они цвета. */
public class DiaperPackBlockEntity extends BlockEntity {
    private int count = DiaperPackItem.DEFAULT_COUNT;
    private int color = DiaperData.WHITE;
    @Nullable
    private Pattern hero;

    public DiaperPackBlockEntity(BlockPos pos, BlockState state) {
        super(MyMod.PACK_BLOCK_ENTITY.get(), pos, state);
    }

    public int getCount() {
        return count;
    }

    public void setCount(int count) {
        this.count = count;
        setChanged();
        refreshLooks();
    }

    private void refreshLooks() {
        if (level != null && !level.isClientSide && getBlockState().getBlock() instanceof DiaperPackBlock) {
            BlockState state = DiaperPackBlock.looks(getBlockState(), count, DiaperDesign.pattern(color, hero));
            if (state != getBlockState()) {
                level.setBlock(worldPosition, state, Block.UPDATE_ALL);
            }
        }
    }

    /** Пачки из старых миров узнают свой рисунок при загрузке. */
    @Override
    public void onLoad() {
        super.onLoad();
        refreshLooks();
    }

    public int getColor() {
        return color;
    }

    @Nullable
    public Pattern getHero() {
        return hero;
    }

    // Предмет <-> блок

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        count = input.getOrDefault(MyMod.DIAPER_COUNT, DiaperPackItem.DEFAULT_COUNT);
        DyedItemColor dyed = input.get(DataComponents.DYED_COLOR);
        color = dyed == null ? DiaperData.WHITE : dyed.rgb() & 0xFFFFFF;
        hero = input.get(MyMod.DESIGN);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        builder.set(MyMod.DIAPER_COUNT, count);
        if (color != DiaperData.WHITE) {
            builder.set(DataComponents.DYED_COLOR, new DyedItemColor(color, true));
        }
        if (hero != null) {
            builder.set(MyMod.DESIGN, hero);
        }
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("count");
        tag.remove("color");
        tag.remove("design");
    }

    // Сохранение

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("count", count);
        tag.putInt("color", color);
        if (hero != null) {
            tag.putString("design", hero.getSerializedName());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        count = tag.contains("count") ? tag.getInt("count") : DiaperPackItem.DEFAULT_COUNT;
        color = tag.contains("color") ? tag.getInt("color") : DiaperData.WHITE;
        hero = Pattern.HEROES.stream().filter(h -> h.getSerializedName().equals(tag.getString("design"))).findFirst().orElse(null);
    }

    // Синхронизация цвета с клиентом

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet, HolderLookup.Provider registries) {
        super.onDataPacket(net, packet, registries);
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }
}
