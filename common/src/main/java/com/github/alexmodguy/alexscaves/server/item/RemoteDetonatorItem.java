package com.github.alexmodguy.alexscaves.server.item;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.misc.ACAdvancementTriggerRegistry;
import com.github.alexmodguy.alexscaves.server.misc.ACTagRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import java.util.function.Consumer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import com.github.alexmodguy.alexscaves.platform.ChunkLoading;
import com.github.alexmodguy.alexscaves.platform.services.ChunkLoadController;
import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class RemoteDetonatorItem extends Item {

    public static final ChunkLoadController TICKET_CONTROLLER = ChunkLoading.createController(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "remote_detonator"), false);

    public RemoteDetonatorItem(Item.Properties properties) {
        super(properties.stacksTo(1));
    }

    public static boolean isActive(ItemStack itemStack) {
        CompoundTag compoundtag = itemStack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return compoundtag.contains("BombDimension") || compoundtag.contains("BombPos");
    }

    private static Optional<ResourceKey<Level>> getBombDimension(CompoundTag tag) {
        return Level.RESOURCE_KEY_CODEC.parse(NbtOps.INSTANCE, tag.get("BombDimension")).result();
    }

    @Nullable
    public static GlobalPos getBombPosition(CompoundTag tag) {
        boolean flag = tag.contains("BombPos");
        boolean flag1 = tag.contains("BombDimension");
        if (flag && flag1) {
            Optional<ResourceKey<Level>> optional = getBombDimension(tag);
            if (optional.isPresent()) {
                Optional<BlockPos> blockposOpt = tag.read("BombPos", BlockPos.CODEC);
                if (blockposOpt.isPresent()) {
                    return GlobalPos.of(optional.get(), blockposOpt.get());
                }
            }
        }

        return null;
    }

    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack itemstack = player.getItemInHand(hand);
        if (isActive(itemstack)) {
            CompoundTag tag = itemstack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            GlobalPos globalPos = getBombPosition(tag);
            if(globalPos != null && globalPos.dimension() != null && !level.isClientSide() && level instanceof ServerLevel serverLevel){
                ServerLevel dimensionLevel = serverLevel.getServer().getLevel(globalPos.dimension());
                if(dimensionLevel != null){
                    loadChunksAround(dimensionLevel, player.getUUID(), globalPos.pos(), true);
                    BlockState blockState = dimensionLevel.getBlockState(globalPos.pos());
                    if(blockState.is(ACTagRegistry.REMOTE_DETONATOR_ACTIVATES)){
                        if (blockState.getBlock() instanceof com.github.alexmodguy.alexscaves.server.block.NuclearBombBlock nbb) nbb.onCaughtFire(blockState, dimensionLevel, globalPos.pos(), Direction.UP, player);
                        if(player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(globalPos.pos())) > 1000){
                            ACAdvancementTriggerRegistry.REMOTE_DETONATION.get().triggerForEntity(player);
                        }
                        tag.remove("BombDimension");
                        tag.remove("BombPos");
                        itemstack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
                        level.setBlockAndUpdate(globalPos.pos(), Blocks.AIR.defaultBlockState());
                    }
                }
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }


    private static void loadChunksAround(ServerLevel serverLevel, UUID ticket, BlockPos center, boolean load){
        ChunkPos chunkPos = ChunkPos.containing(center);
        for(int i = -1; i <= 1; i++){
            for(int j = -1; j <= 1; j++){
                TICKET_CONTROLLER.forceChunk(serverLevel, center, chunkPos.x() + i, chunkPos.z() + j, load, true);
            }
        }
    }


    public void inventoryTick(ItemStack itemStack, net.minecraft.server.level.ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
        {
            if (isActive(itemStack)) {
                CompoundTag compoundtag = itemStack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                if (compoundtag.contains("BombTracked") && !compoundtag.getBooleanOr("BombTracked", false)) {
                    return;
                }
                Optional<ResourceKey<Level>> optional = getBombDimension(compoundtag);
                if (optional.isPresent() && optional.get() == level.dimension() && compoundtag.contains("BombPos")) {
                    Optional<BlockPos> blockposOpt = compoundtag.read("BombPos", BlockPos.CODEC);
                    if (blockposOpt.isEmpty()) return;
                    BlockPos blockpos = blockposOpt.get();
                    boolean flag = false;
                    if((entity.tickCount + entity.getId()) % 20 == 0){
                        if(level.isLoaded(blockpos) && !level.getBlockState(blockpos).is(ACTagRegistry.REMOTE_DETONATOR_ACTIVATES)){
                            flag = true;
                        }
                    }
                    if (!level.isInWorldBounds(blockpos) || flag) {
                        compoundtag.remove("BombPos");
                        compoundtag.remove("BombDimension");
                        itemStack.set(DataComponents.CUSTOM_DATA, CustomData.of(compoundtag));
                    }
                }
            }
        }
    }

    public InteractionResult useOn(UseOnContext context) {
        BlockPos blockpos = context.getClickedPos();
        Level level = context.getLevel();
        if (!level.getBlockState(blockpos).is(ACTagRegistry.REMOTE_DETONATOR_ACTIVATES)) {
            return super.useOn(context);
        } else {
            level.playSound((Player)null, blockpos, SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 1.0F, 1.0F);
            Player player = context.getPlayer();
            ItemStack itemstack = context.getItemInHand();
            boolean flag = !player.getAbilities().instabuild && itemstack.getCount() == 1;
            if (flag) {
                CompoundTag tag = itemstack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                this.addBombTags(level.dimension(), blockpos, tag);
                itemstack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            } else {
                ItemStack itemstack1 = new ItemStack(ACItemRegistry.REMOTE_DETONATOR.get(), 1);
                CompoundTag compoundtag = itemstack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                this.addBombTags(level.dimension(), blockpos, compoundtag);
                itemstack1.set(DataComponents.CUSTOM_DATA, CustomData.of(compoundtag));
                itemstack.shrink(1);
                if (!player.getInventory().add(itemstack1)) {
                    player.drop(itemstack1, false);
                }
            }

            return InteractionResult.SUCCESS;
        }
    }

    private void addBombTags(ResourceKey<Level> levelResourceKey, BlockPos blockPos, CompoundTag tag) {
        tag.store("BombPos", BlockPos.CODEC, blockPos);
        Level.RESOURCE_KEY_CODEC.encodeStart(NbtOps.INSTANCE, levelResourceKey).result().ifPresent((p_40731_) -> {
            tag.put("BombDimension", p_40731_);
        });
        tag.putBoolean("BombTracked", true);
    }


    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flagIn) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (tag.contains("BombPos")) {
            Optional<ResourceKey<Level>> optional = getBombDimension(tag);
            Optional<BlockPos> blockposOpt = tag.read("BombPos", BlockPos.CODEC);
            if (optional.isPresent() && blockposOpt.isPresent()) {
                BlockPos blockpos = blockposOpt.get();
                Component untranslated = Component.translatable("item.alexscaves.remote_detonator.desc", blockpos.getX(), blockpos.getY(), blockpos.getZ()).withStyle(ChatFormatting.GRAY);
                tooltip.accept(untranslated);
            }
        }
        super.appendHoverText(stack, context, display, tooltip, flagIn);
    }
}
