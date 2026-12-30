package com.tfcr.expeditions;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.dries007.tfc.common.blocks.TFCBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/** The two block IDs retain the original water type across unloads and retirement.
 * IceBlock's vanilla/Cold Sweat melting and harvesting would lose that distinction. */
public final class SeasonalIce extends HalfTransparentBlock {
    private static final MapCodec<SeasonalIce> CODEC = RecordCodecBuilder.mapCodec(builder -> builder.group(
        SeasonalIce.<SeasonalIce>propertiesCodec(), Codec.BOOL.fieldOf("salt").forGetter(ice -> ice.salt)
    ).apply(builder, SeasonalIce::new));

    static final SeasonalIce FRESH = new SeasonalIce(iceProperties(), false);
    static final SeasonalIce SEA = new SeasonalIce(iceProperties(), true);
    final boolean salt;

    private static Properties iceProperties() {
        return Properties.ofFullCopy(Blocks.ICE).noLootTable().randomTicks().pushReaction(PushReaction.BLOCK);
    }

    private SeasonalIce(Properties properties, boolean salt) {
        super(properties);
        this.salt = salt;
    }

    @Override
    protected MapCodec<SeasonalIce> codec() { return CODEC; }

    @EventBusSubscriber(modid = Expeditions.ID, bus = EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        @SubscribeEvent
        public static void register(RegisterEvent event) {
            event.register(Registries.BLOCK, registry -> {
                registry.register(Expeditions.id("seasonal_ice"), FRESH);
                registry.register(Expeditions.id("seasonal_sea_ice"), SEA);
            });
        }

        private Registration() {}
    }

    BlockState water() {
        return salt ? TFCBlocks.SALT_WATER.get().defaultBlockState() : Blocks.WATER.defaultBlockState();
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        SeasonalFrost.thaw(level, pos);
    }

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player,
                                       boolean willHarvest, FluidState fluid) {
        return level.getBlockState(pos).is(this)
            && level.setBlock(pos, water(), level.isClientSide() ? UPDATE_ALL_IMMEDIATE : UPDATE_ALL);
    }

    @Override
    public void onBlockExploded(BlockState state, Level level, BlockPos pos, Explosion explosion) {
        if (level.getBlockState(pos).is(this)) level.setBlockAndUpdate(pos, water());
    }

    @Override
    public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        return entity instanceof Player;
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return ItemStack.EMPTY;
    }
}
