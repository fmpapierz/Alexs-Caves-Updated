package com.github.alexmodguy.alexscaves.server.block;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.particle.ACParticleRegistry;
import com.github.alexmodguy.alexscaves.server.block.fluid.ACFluidRegistry;
import com.github.alexmodguy.alexscaves.server.entity.living.RadgillEntity;
import com.github.alexmodguy.alexscaves.server.item.HazmatArmorItem;
import com.github.alexmodguy.alexscaves.server.message.WorldEventMessage;
import com.github.alexmodguy.alexscaves.server.misc.*;
import com.google.common.collect.Maps;
import net.minecraft.util.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.Map;

public class AcidBlock extends LiquidBlock {

    private static Map<Block, Block> CORRODES_INTERACTIONS;

    public AcidBlock(DeferredHolder<Fluid, FlowingFluid> flowingFluid, BlockBehaviour.Properties properties) {
        super(flowingFluid.get(), properties);
    }

    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource randomSource) {
        if (randomSource.nextInt(400) == 0) {
            level.playLocalSound((double) pos.getX() + 0.5D, (double) pos.getY() + 0.5D, (double) pos.getZ() + 0.5D, ACSoundRegistry.ACID_IDLE.get(), SoundSource.BLOCKS, 0.5F, randomSource.nextFloat() * 0.4F + 0.8F, false);
        }
        boolean top = level.getFluidState(pos.above()).isEmpty();
        if (randomSource.nextInt(top ? 10 : 40) == 0) {
            float height = top ? state.getFluidState().getHeight(level, pos) : randomSource.nextFloat();
            level.addParticle(ACParticleRegistry.ACID_BUBBLE.get(), pos.getX() + randomSource.nextFloat(), pos.getY() + height, pos.getZ() + randomSource.nextFloat(), (randomSource.nextFloat() - 0.5F) * 0.1F, 0.05F + randomSource.nextFloat() * 0.1F, (randomSource.nextFloat() - 0.5F) * 0.1F);
        }
    }

    public void entityInside(BlockState blockState, Level level, BlockPos pos, Entity entity) {
        if (!entity.getType().builtInRegistryHolder().is(ACTagRegistry.RESISTS_ACID) && getAcidHeight(level, entity) > 0.1) {
            boolean armor = false;
            boolean hurtSound = false;
            float dmgMultiplier = 1.0F;
            if (entity instanceof LivingEntity living) {
                for (EquipmentSlot slot : EquipmentSlot.values()) {
                    if (slot.isArmor()) {
                        ItemStack item = living.getItemBySlot(slot);
                        if (item != null && item.isDamageableItem() && !(item.getItem() instanceof HazmatArmorItem)) {
                            armor = true;
                            if (living.getRandom().nextFloat() < 0.05F && !(entity instanceof Player player && player.isCreative())) {
                                item.hurtAndBreak(1, living, slot);
                            }
                        }
                    }
                }
                dmgMultiplier = 1.0F - (HazmatArmorItem.getWornAmount(living) / 4F);
            }
            if (armor) {
                ACAdvancementTriggerRegistry.ENTER_ACID_WITH_ARMOR.get().triggerForEntity(entity);
            }
            if (level.getRandom().nextFloat() < dmgMultiplier) {
                float golemAddition = entity.getType().builtInRegistryHolder().is(ACTagRegistry.WEAK_TO_ACID) ? 10.0F : 0.0F;
                hurtSound = entity.hurtOrSimulate(ACDamageTypes.causeAcidDamage(level.registryAccess()), dmgMultiplier * (float) (armor ? 0.01D : 1.0D) + golemAddition);
            }
            if (hurtSound) {
                entity.playSound(ACSoundRegistry.ACID_BURN.get());
            }
        }
        // Movement sound implementation - plays sound based on entity movement speed
        if (entity instanceof LivingEntity living && !(entity instanceof RadgillEntity)) {
            Vec3 vec3 = entity.getDeltaMovement();
            float f1 = Math.min(1.0F, (float)vec3.length());
            if (f1 > 0.1F) {
                entity.playSound(ACSoundRegistry.ACID_SWIM.get(), f1, 1.0F + (level.getRandom().nextFloat() - level.getRandom().nextFloat()) * 0.4F);
            }
        }
    }

    public void onPlace(BlockState state, Level worldIn, BlockPos pos, BlockState state2, boolean isMoving) {
        super.onPlace(state, worldIn, pos, state2, isMoving);
        tickCorrosion(worldIn, pos);
    }

    public void neighborChanged(BlockState state, Level worldIn, BlockPos pos, Block blockIn, Orientation orientation, boolean isMoving) {
        super.neighborChanged(state, worldIn, pos, blockIn, orientation, isMoving);
        tickCorrosion(worldIn, pos);
    }

    public void tickCorrosion(Level worldIn, BlockPos pos) {
        initCorrosion();
        for (Direction direction : ACMath.HORIZONTAL_DIRECTIONS) {
            BlockPos offset = pos.relative(direction);
            BlockState state1 = worldIn.getBlockState(offset);
            if (CORRODES_INTERACTIONS.containsKey(state1.getBlock())) {
                AlexsCaves.sendMSGToAll(new WorldEventMessage(0, offset.getX(), offset.getY(), offset.getZ()));
                BlockState transform = CORRODES_INTERACTIONS.get(state1.getBlock()).defaultBlockState();
                for (Property prop : state1.getProperties()) {
                    transform = transform.hasProperty(prop) ? transform.setValue(prop, state1.getValue(prop)) : transform;
                }
                worldIn.setBlockAndUpdate(offset, transform);
                Vec3 vec3 = Vec3.atCenterOf(offset);
                Player player = worldIn.getNearestPlayer(vec3.x, vec3.y, vec3.z, 8, false);
                if (player != null) {
                    ACAdvancementTriggerRegistry.ACID_CREATE_RUST.get().triggerForEntity(player);
                }
            }
        }
    }

    // NeoForge 26.2 removed Entity#getFluidTypeHeight; replicate vanilla EntityFluidInteraction height
    // tracking but restricted to the acid fluid. Returns the height of acid above the entity's feet.
    private static double getAcidHeight(Level level, Entity entity) {
        AABB box = entity.getFluidInteractionBox();
        if (box == null) {
            return 0.0D;
        }
        Fluid acidSource = ACFluidRegistry.ACID_FLUID_SOURCE.get();
        Fluid acidFlowing = ACFluidRegistry.ACID_FLUID_FLOWING.get();
        double entityY = entity.getBoundingBox().minY;
        int x0 = Mth.floor(box.minX);
        int y0 = Mth.floor(box.minY);
        int z0 = Mth.floor(box.minZ);
        int x1 = Mth.ceil(box.maxX) - 1;
        int y1 = Mth.ceil(box.maxY) - 1;
        int z1 = Mth.ceil(box.maxZ) - 1;
        double height = 0.0D;
        BlockPos.MutableBlockPos mutablePos = new BlockPos.MutableBlockPos();
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    mutablePos.set(x, y, z);
                    var fluidState = level.getFluidState(mutablePos);
                    Fluid fluidType = fluidState.getType();
                    if (fluidType == acidSource || fluidType == acidFlowing) {
                        double fluidTop = mutablePos.getY() + fluidState.getHeight(level, mutablePos);
                        if (fluidTop >= box.minY) {
                            height = Math.max(fluidTop - entityY, height);
                        }
                    }
                }
            }
        }
        return height;
    }

    public static boolean doesBlockCorrode(BlockState state) {
        initCorrosion();
        return CORRODES_INTERACTIONS.containsKey(state.getBlock());
    }

    private static void initCorrosion() {
        if (CORRODES_INTERACTIONS != null) {
            return;
        }
        CORRODES_INTERACTIONS = Util.make(Maps.newHashMap(), (map) -> {
            // Weathering order: UNAFFECTED -> EXPOSED -> WEATHERED -> OXIDIZED.
            // 26.2 groups copper variants into WeatheringCopperCollection; pick the concrete
            // Block for each weather state via weathering().<state>().
            map.put(Blocks.COPPER_BLOCK.weathering().unaffected(), Blocks.COPPER_BLOCK.weathering().exposed());
            map.put(Blocks.COPPER_BLOCK.weathering().exposed(), Blocks.COPPER_BLOCK.weathering().weathered());
            map.put(Blocks.COPPER_BLOCK.weathering().weathered(), Blocks.COPPER_BLOCK.weathering().oxidized());
            map.put(Blocks.CUT_COPPER.weathering().unaffected(), Blocks.CUT_COPPER.weathering().exposed());
            map.put(Blocks.CUT_COPPER.weathering().exposed(), Blocks.CUT_COPPER.weathering().weathered());
            map.put(Blocks.CUT_COPPER.weathering().weathered(), Blocks.CUT_COPPER.weathering().oxidized());
            map.put(Blocks.CUT_COPPER_SLAB.weathering().unaffected(), Blocks.CUT_COPPER_SLAB.weathering().exposed());
            map.put(Blocks.CUT_COPPER_SLAB.weathering().exposed(), Blocks.CUT_COPPER_SLAB.weathering().weathered());
            map.put(Blocks.CUT_COPPER_SLAB.weathering().weathered(), Blocks.CUT_COPPER_SLAB.weathering().oxidized());
            map.put(Blocks.CUT_COPPER_STAIRS.weathering().unaffected(), Blocks.CUT_COPPER_STAIRS.weathering().exposed());
            map.put(Blocks.CUT_COPPER_STAIRS.weathering().exposed(), Blocks.CUT_COPPER_STAIRS.weathering().weathered());
            map.put(Blocks.CUT_COPPER_STAIRS.weathering().weathered(), Blocks.CUT_COPPER_STAIRS.weathering().oxidized());
            // Chiseled Copper
            map.put(Blocks.CHISELED_COPPER.weathering().unaffected(), Blocks.CHISELED_COPPER.weathering().exposed());
            map.put(Blocks.CHISELED_COPPER.weathering().exposed(), Blocks.CHISELED_COPPER.weathering().weathered());
            map.put(Blocks.CHISELED_COPPER.weathering().weathered(), Blocks.CHISELED_COPPER.weathering().oxidized());
            // Copper Grate
            map.put(Blocks.COPPER_GRATE.weathering().unaffected(), Blocks.COPPER_GRATE.weathering().exposed());
            map.put(Blocks.COPPER_GRATE.weathering().exposed(), Blocks.COPPER_GRATE.weathering().weathered());
            map.put(Blocks.COPPER_GRATE.weathering().weathered(), Blocks.COPPER_GRATE.weathering().oxidized());
            // Copper Bulb
            map.put(Blocks.COPPER_BULB.weathering().unaffected(), Blocks.COPPER_BULB.weathering().exposed());
            map.put(Blocks.COPPER_BULB.weathering().exposed(), Blocks.COPPER_BULB.weathering().weathered());
            map.put(Blocks.COPPER_BULB.weathering().weathered(), Blocks.COPPER_BULB.weathering().oxidized());
            // Copper Door
            map.put(Blocks.COPPER_DOOR.weathering().unaffected(), Blocks.COPPER_DOOR.weathering().exposed());
            map.put(Blocks.COPPER_DOOR.weathering().exposed(), Blocks.COPPER_DOOR.weathering().weathered());
            map.put(Blocks.COPPER_DOOR.weathering().weathered(), Blocks.COPPER_DOOR.weathering().oxidized());
            // Copper Trapdoor
            map.put(Blocks.COPPER_TRAPDOOR.weathering().unaffected(), Blocks.COPPER_TRAPDOOR.weathering().exposed());
            map.put(Blocks.COPPER_TRAPDOOR.weathering().exposed(), Blocks.COPPER_TRAPDOOR.weathering().weathered());
            map.put(Blocks.COPPER_TRAPDOOR.weathering().weathered(), Blocks.COPPER_TRAPDOOR.weathering().oxidized());
            map.put(ACBlockRegistry.SCRAP_METAL.get(), ACBlockRegistry.RUSTY_SCRAP_METAL.get());
            map.put(ACBlockRegistry.SCRAP_METAL_PLATE.get(), ACBlockRegistry.RUSTY_SCRAP_METAL_PLATE.get());
            map.put(ACBlockRegistry.METAL_BARREL.get(), ACBlockRegistry.RUSTY_BARREL.get());
            map.put(ACBlockRegistry.METAL_SCAFFOLDING.get(), ACBlockRegistry.RUSTY_SCAFFOLDING.get());
            map.put(ACBlockRegistry.METAL_REBAR.get(), ACBlockRegistry.RUSTY_REBAR.get());
        });
    }
}
