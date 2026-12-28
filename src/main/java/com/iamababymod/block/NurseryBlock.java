package com.iamababymod.block;

import com.iamababymod.MyMod;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Прыгунки и стульчик: садишься сам, красятся краской, у каждого свои подвижные части (client/NurseryRenderer). */
public abstract class NurseryBlock extends CozyBlock implements EntityBlock {
    protected NurseryBlock(Properties properties, VoxelShape shape) {
        super(properties, shape);
        registerDefaultState(defaultBlockState().setValue(Look.PROPERTY, Look.PINK));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(Look.PROPERTY);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return paint(stack, state, level, pos, player) ? ItemInteractionResult.sidedSuccess(level.isClientSide)
                : super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    /** Мазнуть краской. Возвращает false, если это не краска или цвет уже такой. */
    static boolean paint(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player) {
        Look look = stack.getItem() instanceof DyeItem dye ? Look.of(dye.getDyeColor()) : null;
        if (look == null || state.getValue(Look.PROPERTY) == look) {
            return false;
        }
        if (level instanceof ServerLevel server) {
            level.setBlock(pos, state.setValue(Look.PROPERTY, look), Block.UPDATE_ALL);
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1, 1);
            server.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 8, 0.4, 0.3, 0.4, 0);
        }
        return true;
    }

    @Override
    protected boolean isPathfindable(BlockState state, net.minecraft.world.level.pathfinder.PathComputationType type) {
        return false;
    }

    /** Поднос стульчика и движение прыгунков. */
    public static class Entity extends BlockEntity {
        public ItemStack tray = ItemStack.EMPTY;
        public int bites;
        /** Только клиент: насколько подпрыгнуло сиденье сейчас и тик назад, и как быстро крутятся игрушки. */
        public float height, heightOld, spin, spinOld;
        /** Качалка: скорость 0..3 и мелодия 0..3 (0 — выключено). */
        public int speed, tune;
        /** Только сервер: такт мелодии и сколько качается пустая. */
        public int time, idle;
        /** Только клиент: наклон сейчас и тик назад, размах, быстрота, фаза; лежит ли кто-нибудь. */
        public float angle, angleOld, power, rate, phase;
        public boolean lying;

        public Entity(BlockPos pos, BlockState state) {
            super(MyMod.NURSERY_ENTITY.get(), pos, state);
        }

        public void setTray(ItemStack stack) {
            tray = stack;
            bites = 0;
            changed();
        }

        public void changed() {
            setChanged();
            if (level != null) {
                level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            }
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.put("Tray", tray.saveOptional(registries));
            tag.putInt("Bites", bites);
            tag.putInt("Speed", speed);
            tag.putInt("Tune", tune);
            tag.putFloat("Angle", angle);
            tag.putFloat("Rate", rate);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            tray = ItemStack.parseOptional(registries, tag.getCompound("Tray"));
            bites = tag.getInt("Bites");
            speed = net.minecraft.util.Mth.clamp(tag.getInt("Speed"), 0, RockerBlock.SPEEDS);
            tune = net.minecraft.util.Mth.clamp(tag.getInt("Tune"), 0, RockerBlock.TUNE_COUNT);
            if (getBlockState().getBlock() instanceof CarouselBlock && Math.abs(tag.getFloat("Angle") - angle) > 12) {
                angle = angleOld = tag.getFloat("Angle");
                rate = tag.getFloat("Rate");
            }
        }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
            return saveWithoutMetadata(registries);
        }

        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }
    }
}
