package com.iamababymod.block;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.Phrases;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Манеж: соседние блоки срастаются в один, бортики остаются только по краям. Внутри мягко, монстры не перелезут. */
public class PlaypenBlock extends Block {
    public static final BooleanProperty BALLS = BooleanProperty.create("balls");
    private static final int MAX = 100;
    private static final VoxelShape FLOOR = box(0, 0, 0, 16, 1, 16);
    /** По четырём битам «есть бортик»: очертание и преграда (выше, чтобы не перепрыгнуть). */
    private static final VoxelShape[] OUTLINE = shapes(16), SOLID = shapes(24);

    public PlaypenBlock(Properties properties) {
        super(properties);
        BlockState state = stateDefinition.any().setValue(Look.PROPERTY, Look.PINK).setValue(BALLS, false);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            state = state.setValue(side(d), false);
        }
        registerDefaultState(state);
    }

    private static VoxelShape[] shapes(int height) {
        VoxelShape[] walls = {box(0, 0, 14, 16, height, 16), box(0, 0, 0, 2, height, 16), box(0, 0, 0, 16, height, 2), box(14, 0, 0, 16, height, 16)}; // юг, запад, север, восток
        VoxelShape[] out = new VoxelShape[16];
        for (int bits = 0; bits < 16; bits++) {
            out[bits] = FLOOR;
            for (int i = 0; i < 4; i++) {
                if ((bits >> i & 1) != 0) {
                    out[bits] = Shapes.or(out[bits], walls[i]);
                }
            }
        }
        return out;
    }

    /** true — с этой стороны манеж продолжается, бортика нет. */
    public static BooleanProperty side(Direction d) {
        return PipeBlock.PROPERTY_BY_DIRECTION.get(d);
    }

    private static int walls(BlockState state) {
        int bits = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            bits |= state.getValue(side(d)) ? 0 : 1 << d.get2DDataValue();
        }
        return bits;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(Look.PROPERTY, BALLS, PipeBlock.NORTH, PipeBlock.EAST, PipeBlock.SOUTH, PipeBlock.WEST);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockState next = context.getLevel().getBlockState(context.getClickedPos().relative(d));
            if (next.is(this)) { // новый кусочек подхватывает расцветку соседа
                state = state.setValue(side(d), true).setValue(Look.PROPERTY, next.getValue(Look.PROPERTY));
            }
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState next, LevelAccessor level, BlockPos pos, BlockPos nextPos) {
        return direction.getAxis().isHorizontal() ? state.setValue(side(direction), next.is(this)) : state;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OUTLINE[walls(state)];
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SOLID[walls(state)];
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    public PathType getBlockPathType(BlockState state, BlockGetter level, BlockPos pos, @Nullable Mob mob) {
        return PathType.FENCE;
    }

    /** Падать сюда не больно. */
    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float distance) {
        entity.causeFallDamage(distance, 0, level.damageSources().fall());
        if (!level.isClientSide && distance > 1) {
            level.playSound(null, pos, state.getValue(BALLS) ? MyMod.SOUND_BALLS.get() : SoundEvents.WOOL_FALL, SoundSource.BLOCKS, 0.8F, 1);
        }
    }

    /** Весь манеж, которому принадлежит этот блок. */
    public static Set<BlockPos> whole(Level level, BlockPos start) {
        Set<BlockPos> found = new HashSet<>(Set.of(start));
        Deque<BlockPos> queue = new ArrayDeque<>(found);
        while (!queue.isEmpty() && found.size() < MAX) {
            BlockPos pos = queue.poll();
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos next = pos.relative(d);
                if (level.getBlockState(next).getBlock() instanceof PlaypenBlock && found.add(next)) {
                    queue.add(next);
                }
            }
        }
        return found;
    }

    /** Краска красит весь манеж, шерсть превращается в цветные шарики. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack paint = stack.copyWithCount(1);
        if (NurseryBlock.paint(stack, state, level, pos, player)) {
            Look look = Look.of(((net.minecraft.world.item.DyeItem) paint.getItem()).getDyeColor());
            if (!level.isClientSide) {
                whole(level, pos).forEach(p -> level.setBlock(p, level.getBlockState(p).setValue(Look.PROPERTY, look), Block.UPDATE_ALL));
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stack.is(ItemTags.WOOL) && !state.getValue(BALLS)) {
            if (!level.isClientSide) {
                stack.consume(1, player);
                whole(level, pos).forEach(p -> level.setBlock(p, level.getBlockState(p).setValue(BALLS, true), Block.UPDATE_ALL));
                level.playSound(null, pos, MyMod.SOUND_BALLS.get(), SoundSource.BLOCKS, 1, 1);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    /** ПКМ по бортику — перелезть: снаружи внутрь, изнутри наружу. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isPassenger()) {
            return InteractionResult.PASS;
        }
        boolean inside = level.getBlockState(player.blockPosition()).is(this);
        Direction over = inside ? wallAt(state, pos, hit.getLocation()) : null;
        if (inside && over == null) {
            return InteractionResult.PASS; // щёлкнул по полу
        }
        if (player instanceof ServerPlayer server) {
            climb(server, inside ? pos.relative(over) : pos, inside);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Nullable
    private static Direction wallAt(BlockState state, BlockPos pos, Vec3 hit) {
        Vec3 at = hit.subtract(Vec3.atBottomCenterOf(pos));
        if (at.y < 0.1) {
            return null;
        }
        Direction best = null;
        double far = 0.3;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            double reach = at.x * d.getStepX() + at.z * d.getStepZ();
            if (!state.getValue(side(d)) && reach > far) {
                best = d;
                far = reach;
            }
        }
        return best;
    }

    public static boolean climb(ServerPlayer player, BlockPos to, boolean out) {
        for (int dy : new int[] {0, 1, -1}) {
            Vec3 spot = Vec3.atBottomCenterOf(to.above(dy)).add(0, 0.07, 0);
            if (player.level().noCollision(player, player.getDimensions(player.getPose()).makeBoundingBox(spot))
                    && (dy < 1 || !player.level().noCollision(player, player.getDimensions(player.getPose()).makeBoundingBox(spot.add(0, -0.3, 0))))) {
                player.teleportTo(spot.x, spot.y, spot.z);
                player.fallDistance = 0;
                DiaperLogic.play(player, MyMod.SOUND_FUSS.get(), 0.6F, 1.2F);
                DiaperLogic.say(player, Phrases.random(out ? "pen_out" : "pen_in", player.getRandom()));
                return true;
            }
        }
        DiaperLogic.say(player, Phrases.random("pen_blocked", player.getRandom()));
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
