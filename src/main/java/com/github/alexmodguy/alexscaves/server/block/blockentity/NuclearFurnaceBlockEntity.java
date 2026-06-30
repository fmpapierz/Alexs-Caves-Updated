package com.github.alexmodguy.alexscaves.server.block.blockentity;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.particle.ACParticleRegistry;
import com.github.alexmodguy.alexscaves.server.block.ACBlockRegistry;
import com.github.alexmodguy.alexscaves.server.block.NuclearFurnaceBlock;
import com.github.alexmodguy.alexscaves.server.entity.ACEntityRegistry;
import com.github.alexmodguy.alexscaves.server.entity.item.NuclearExplosionEntity;
import com.github.alexmodguy.alexscaves.server.entity.util.FallingBlockEntityAccessor;
import com.github.alexmodguy.alexscaves.server.inventory.NuclearFurnaceMenu;
import com.github.alexmodguy.alexscaves.server.misc.ACAdvancementTriggerRegistry;
import com.github.alexmodguy.alexscaves.server.misc.ACTagRegistry;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import com.github.alexmodguy.alexscaves.server.recipe.ACRecipeRegistry;
import com.google.common.collect.Lists;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

public class NuclearFurnaceBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {

    private static final float SPEED_REDUCTION = 0.2F;
    public static int MAX_BARRELING_TIME = 100;
    public static int MAX_WASTE = 1000;

    public int age;
    private int barrelTime = 0;
    private int currentWaste = 0;
    private int fissionTime = 0;
    private int cookTime = 0;
    private int maxCookTime = 0;

    private static final int[] SLOTS_FOR_UP = new int[]{0};
    private static final int[] SLOTS_FOR_DOWN = new int[]{3, 4};
    private static final int[] SLOTS_FOR_LEFT = new int[]{2};
    private static final int[] SLOTS_FOR_RIGHT = new int[]{1};


    protected NonNullList<ItemStack> items = NonNullList.withSize(5, ItemStack.EMPTY);
    @SuppressWarnings("unchecked")
    private final RecipeManager.CachedCheck<SingleRecipeInput, AbstractCookingRecipe> quickCheck = (RecipeManager.CachedCheck<SingleRecipeInput, AbstractCookingRecipe>) (RecipeManager.CachedCheck<?, ?>) RecipeManager.createCheck(getRecipeType());
    private final it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap<net.minecraft.resources.ResourceKey<net.minecraft.world.item.crafting.Recipe<?>>> recipesUsed = new it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap<>();

    private RecipeHolder<? extends AbstractCookingRecipe> currentRecipe;

    protected final ContainerData dataAccess = new ContainerData() {
        public int get(int type) {
            switch (type) {
                case 0:
                    return currentWaste;
                case 1:
                    return barrelTime;
                case 2:
                    return fissionTime;
                case 3:
                    return cookTime;
                case 4:
                    return maxCookTime;
            }
            return 0;
        }

        public void set(int type, int value) {
            switch (type) {
                case 0:
                    currentWaste = value;
                case 1:
                    barrelTime = value;
                case 2:
                    fissionTime = value;
                case 3:
                    cookTime = value;
                case 4:
                    maxCookTime = value;
            }
        }

        public int getCount() {
            return 5;
        }
    };
    private Player lastInteractedWithPlayer;

    public NuclearFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(ACBlockEntityRegistry.NUCLEAR_FURNACE.get(), pos, state);
    }

    public static void tick(Level level, BlockPos blockPos, BlockState state, NuclearFurnaceBlockEntity entity) {
        entity.age++;
        if (entity.getCriticality() >= 3) {
            Vec3 vec3 = entity.getExhaustPos();
            if (!level.isClientSide() && level.getRandom().nextFloat() < 0.2) {
                entity.spreadFire(level, 6);
            }
            level.addAlwaysVisibleParticle(level.getRandom().nextInt(3) == 0 ? ParticleTypes.LAVA : ACParticleRegistry.MUSHROOM_CLOUD_SMOKE.get(), true, vec3.x, vec3.y + 1, vec3.z, (level.getRandom().nextFloat() - 0.5F) * 0.2F, 0.1F + level.getRandom().nextFloat() * 0.2F, (level.getRandom().nextFloat() - 0.5F) * 0.2F);
        } else if (entity.getCriticality() == 2) {
            Vec3 vec3 = entity.getExhaustPos();
            if (!level.isClientSide() && level.getRandom().nextFloat() < 0.05) {
                entity.spreadFire(level, 2);
            }
            level.addAlwaysVisibleParticle(ParticleTypes.LARGE_SMOKE, true, vec3.x, vec3.y, vec3.z, (level.getRandom().nextFloat() - 0.5F) * 0.1F, level.getRandom().nextFloat() * 0.1F, (level.getRandom().nextFloat() - 0.5F) * 0.1F);
        } else if (entity.isUndergoingFission() && level.getRandom().nextFloat() < entity.getCriticality() * 0.35F + 0.15F) {
            Vec3 vec3 = entity.getExhaustPos();
            ParticleOptions particleOptions = ACParticleRegistry.HAZMAT_BREATHE.get();
            if (entity.getCriticality() == 1 && level.getRandom().nextFloat() < 0.1F) {
                particleOptions = ParticleTypes.LARGE_SMOKE;
            }
            level.addAlwaysVisibleParticle(particleOptions, true, vec3.x, vec3.y, vec3.z, (level.getRandom().nextFloat() - 0.5F) * 0.7F, level.getRandom().nextFloat() * 0.1F, (level.getRandom().nextFloat() - 0.5F) * 0.7F);
        }
        if (!level.isClientSide()) {
            boolean flag = false;
            ItemStack cookStack = entity.items.get(0);
            ItemStack rodStack = entity.items.get(1);
            ItemStack barrelStack = entity.items.get(2);
            if (!cookStack.isEmpty()) {
                if (entity.currentRecipe == null || !entity.currentRecipe.value().input().test(cookStack)) {
                    entity.currentRecipe = entity.getRecipeFor(cookStack).orElse(null);
                } else {
                    ItemStack cookResult = entity.currentRecipe.value().assemble(new SingleRecipeInput(cookStack));
                    entity.maxCookTime = Math.max((int) Math.ceil(entity.currentRecipe.value().cookingTime() * getSpeedReduction()), 5);
                    if (entity.canFitInResultSlot(cookResult, 3)) {
                        if (entity.fissionTime <= 0) {
                            if (!rodStack.isEmpty() && rodStack.is(ACTagRegistry.NUCLEAR_FURNACE_RODS)) {
                                entity.fissionTime = getMaxFissionTime();
                                rodStack.shrink(1);
                                entity.currentWaste += getWastePerBarrel();
                            }
                            entity.resetCookTime();
                        } else if (entity.cookTime < entity.maxCookTime) {
                            flag = true;
                            entity.cookTime++;
                        } else {
                            entity.setRecipeUsed(entity.currentRecipe);
                            entity.resetCookTime();
                            cookStack.shrink(1);
                            if (ItemStack.isSameItem(entity.items.get(3), cookResult)) {
                                entity.items.get(3).grow(cookResult.getCount());
                            } else {
                                entity.setItem(3, cookResult.copy());
                            }
                            flag = true;
                        }
                    } else {
                        entity.resetCookTime();
                    }
                }
            } else {
                entity.currentRecipe = null;
                entity.resetCookTime();
            }
            if (entity.fissionTime > 0) {
                entity.fissionTime--;
                flag = true;
            }
            if (entity.currentWaste >= getWastePerBarrel() && barrelStack.is(ACTagRegistry.NUCLEAR_FURNACE_BARRELS) && entity.canFitInResultSlot(new ItemStack(ACBlockRegistry.WASTE_DRUM.get()), 4)) {
                flag = true;
                if (entity.barrelTime < MAX_BARRELING_TIME) {
                    entity.barrelTime++;
                } else {
                    ItemStack wasteDrum = new ItemStack(ACBlockRegistry.WASTE_DRUM.get());
                    entity.barrelTime = 0;
                    barrelStack.shrink(1);
                    float prevCriticality = entity.getCriticality();
                    entity.currentWaste -= getWastePerBarrel();
                    if(prevCriticality == 3 && entity.getCriticality() <= 2 && entity.lastInteractedWithPlayer != null){
                        ACAdvancementTriggerRegistry.STOP_NUCLEAR_FURNACE_MELTDOWN.get().triggerForEntity(entity.lastInteractedWithPlayer);
                    }
                    if (ItemStack.isSameItem(entity.items.get(4), wasteDrum)) {
                        entity.items.get(4).grow(1);
                    } else {
                        entity.setItem(4, wasteDrum);
                    }
                }
            } else {
                entity.barrelTime = 0;
                flag = true;
            }
            if (flag) {
                entity.syncWithClient();
            }
            if (entity.currentWaste >= MAX_WASTE) {
                entity.destroyWhileCritical(true);
            }
        }else if(entity.isUndergoingFission() && !entity.isRemoved()){
            AlexsCaves.PROXY.playWorldSound(entity, (byte)7);
        }
    }

    public void setRemoved() {
        AlexsCaves.PROXY.clearSoundCacheFor(this);
        super.setRemoved();
    }

    public void destroyWhileCritical(boolean nuke) {
        int wasteBlocks = MAX_WASTE / getWastePerBarrel();
        this.currentWaste = 0;
        Vec3 vec3 = this.getExhaustPos();
        BlockState waste = ACBlockRegistry.UNREFINED_WASTE.get().defaultBlockState();
        for (int i = 0; i <= 1; i++) {
            for (int j = 0; j <= 1; j++) {
                for (int k = 0; k <= 1; k++) {
                    level.destroyBlock(this.getBlockPos().offset(i, j, k), false);
                }
            }
        }
        for (int i = 0; i < wasteBlocks; i++) {
            FallingBlockEntity fallingblockentity = net.minecraft.world.entity.EntityTypes.FALLING_BLOCK.create(level, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
            if (fallingblockentity instanceof FallingBlockEntityAccessor accessor) {
                accessor.setBlockState(waste);
            }
            fallingblockentity.setPos(vec3.add(level.getRandom().nextFloat() * 6 - 3, level.getRandom().nextFloat() * 3, level.getRandom().nextFloat() * 6 - 3));
            fallingblockentity.setDeltaMovement(fallingblockentity.position().subtract(vec3).normalize().scale(0.75F));
            level.addFreshEntity(fallingblockentity);
        }
        if (nuke) {
            NuclearExplosionEntity explosion = ACEntityRegistry.NUCLEAR_EXPLOSION.get().create(level, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
            explosion.setPos(vec3.add(0, -1.5F, 0));
            explosion.setSize(0.75F);
            level.addFreshEntity(explosion);
        } else {
            AreaEffectCloud areaeffectcloud = new AreaEffectCloud(level, vec3.x, vec3.y - 1F, vec3.z);
            areaeffectcloud.setCustomParticle(ACParticleRegistry.GAMMAROACH.get());
            areaeffectcloud.setPotionContents(new PotionContents(java.util.Optional.empty(), java.util.Optional.of(0X77D60E), java.util.List.of(), java.util.Optional.empty()));
            areaeffectcloud.addEffect(new MobEffectInstance(ACEffectRegistry.IRRADIATED, 9600, this.getCriticality()));
            areaeffectcloud.setRadius(8.0F);
            areaeffectcloud.setDuration(12000);
            areaeffectcloud.setWaitTime(3);
            areaeffectcloud.setRadiusPerTick(-areaeffectcloud.getRadius() / (float) areaeffectcloud.getDuration());
            level.addFreshEntity(areaeffectcloud);
        }
    }

    private void spreadFire(Level level, int range) {
        BlockPos.MutableBlockPos mutableBlockPos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 5; i++) {
            mutableBlockPos.set(this.getBlockPos().getX() + 1 + range - level.getRandom().nextInt(range * 2), this.getBlockPos().getY() + 1 + range - level.getRandom().nextInt(range * 2), this.getBlockPos().getZ() + 1 + range - level.getRandom().nextInt(range * 2));
            if (level.isEmptyBlock(mutableBlockPos)) {
                level.setBlockAndUpdate(mutableBlockPos, BaseFireBlock.getState(level, mutableBlockPos));
                break;
            }
        }
    }

    private void resetCookTime() {
        int prev = cookTime;
        cookTime = 0;
        if (prev != cookTime) {
            syncWithClient();
        }
    }

    private void syncWithClient() {
        this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 2);
    }

    private static int getWastePerBarrel() {
        return MAX_WASTE / 10;
    }

    private boolean canFitInResultSlot(ItemStack putIn, int resultSlot) {
        ItemStack currentlyInThere = items.get(resultSlot);
        if (currentlyInThere.isEmpty()) {
            return true;
        } else if (!ItemStack.isSameItem(currentlyInThere, putIn)) {
            return false;
        } else if (currentlyInThere.getCount() + putIn.getCount() <= currentlyInThere.getMaxStackSize() && currentlyInThere.getCount() + putIn.getCount() <= currentlyInThere.getMaxStackSize()) {
            return true;
        } else {
            return currentlyInThere.getCount() + putIn.getCount() <= putIn.getMaxStackSize();
        }
    }

    public Vec3 getExhaustPos() {
        return new Vec3(this.getBlockPos().getX() + 1F, this.getBlockPos().getY() + 1F, this.getBlockPos().getZ() + 1F);
    }


    public int[] getSlotsForFace(Direction direction) {
        if (direction == Direction.DOWN) {
            return SLOTS_FOR_DOWN;
        } else {
            if (this.getBlockState().getBlock() == ACBlockRegistry.NUCLEAR_FURNACE.get()) {
                Direction facing = this.getBlockState().getValue(NuclearFurnaceBlock.FACING);
                if (direction == facing.getClockWise()) {
                    return SLOTS_FOR_LEFT;
                }else if(direction == facing.getCounterClockWise()){
                    return SLOTS_FOR_RIGHT;
                }
            }
            return SLOTS_FOR_UP;
        }
    }

    public void onPlayerUse(Player player){
        this.lastInteractedWithPlayer = player;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction direction) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) {
        return true;
    }

    @OnlyIn(Dist.CLIENT)
    public AABB getRenderBoundingBox() {
        BlockPos pos = this.getBlockPos();
        return new AABB(pos.getX() - 1, pos.getY() - 1, pos.getZ() - 1, pos.getX() + 2, pos.getY() + 2, pos.getZ() + 2);
    }

    private static final com.mojang.serialization.Codec<java.util.Map<net.minecraft.resources.ResourceKey<net.minecraft.world.item.crafting.Recipe<?>>, Integer>> RECIPES_USED_CODEC =
            com.mojang.serialization.Codec.unboundedMap(net.minecraft.world.item.crafting.Recipe.KEY_CODEC, com.mojang.serialization.Codec.INT);

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.items.clear();
        ContainerHelper.loadAllItems(input, this.items);
        currentWaste = input.getIntOr("Waste", 0);
        cookTime = input.getIntOr("CookTime", 0);
        maxCookTime = input.getIntOr("MaxCookTime", 0);
        fissionTime = input.getIntOr("FissionTime", 0);
        barrelTime = input.getIntOr("BarrelTime", 0);
        this.recipesUsed.clear();
        this.recipesUsed.putAll(input.read("RecipesUsed", RECIPES_USED_CODEC).orElse(java.util.Map.of()));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, this.items, true);
        output.putInt("Waste", currentWaste);
        output.putInt("CookTime", cookTime);
        output.putInt("MaxCookTime", maxCookTime);
        output.putInt("FissionTime", fissionTime);
        output.putInt("BarrelTime", barrelTime);
        output.store("RecipesUsed", RECIPES_USED_CODEC, this.recipesUsed);
    }

    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Override
    public void handleUpdateTag(ValueInput input) {
        this.loadAdditional(input);
    }

    public int getContainerSize() {
        return this.items.size();
    }

    public boolean isEmpty() {
        for (ItemStack itemstack : this.items) {
            if (!itemstack.isEmpty()) {
                return false;
            }
        }

        return true;
    }

    public ItemStack getItem(int slot) {
        return this.items.get(slot);
    }

    public ItemStack removeItem(int slot, int count) {
        return ContainerHelper.removeItem(this.items, slot, count);
    }

    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(this.items, slot);
    }

    public void setItem(int slot, ItemStack itemStack) {
        ItemStack itemstack = this.items.get(slot);
        boolean flag = !itemStack.isEmpty() && ItemStack.isSameItemSameComponents(itemstack, itemStack);
        this.items.set(slot, itemStack);
        if (itemStack.getCount() > this.getMaxStackSize()) {
            itemStack.setCount(this.getMaxStackSize());
        }

        if (slot == 0 && !flag) {
            this.setChanged();
        }
    }

    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    public boolean canPlaceItem(int slot, ItemStack stack) {
        return (slot != 0 || getRecipeFor(stack).isPresent()) && slot != 3 && slot != 4;
    }

    private Optional<RecipeHolder<AbstractCookingRecipe>> getRecipeFor(ItemStack itemStack) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return Optional.empty();
        }
        return this.quickCheck.getRecipeFor(new SingleRecipeInput(itemStack), serverLevel);
    }

    public void clearContent() {
        this.items.clear();
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return this.items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    public boolean isUndergoingFission() {
        return fissionTime > 0;
    }

    public int getCriticality() {
        float f = getWasteScale();
        if (f >= 0.8F) {
            return 3;
        } else if (f >= 0.6F) {
            return 2;
        } else if (f >= 0.35F) {
            return 1;
        }
        return 0;
    }

    public float getWasteScale() {
        return currentWaste / (float) MAX_WASTE;
    }

    protected Component getDefaultName() {
        return Component.translatable("block.alexscaves.nuclear_furnace");
    }


    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new NuclearFurnaceMenu(id, inventory, this, this.dataAccess);
    }

    public WorldlyContainer getContainerFor(BlockPos offsetPos) {
        return this;
    }

    public void setRecipeUsed(@javax.annotation.Nullable RecipeHolder<?> recipeHolder) {
        if (recipeHolder != null) {
            net.minecraft.resources.ResourceKey<net.minecraft.world.item.crafting.Recipe<?>> resourcelocation = recipeHolder.id();
            this.recipesUsed.addTo(resourcelocation, 1);
        }

    }

    public void awardUsedRecipesAndPopExperience(ServerPlayer serverPlayer) {
        List<RecipeHolder<?>> list = this.getRecipesToAwardAndPopExperience(serverPlayer.level(), serverPlayer.position());
        serverPlayer.awardRecipes(list);

        for(RecipeHolder<?> recipeHolder : list) {
            if (recipeHolder != null) {
                serverPlayer.triggerRecipeCrafted(recipeHolder, this.items);
            }
        }

        this.recipesUsed.clear();
    }

    public List<RecipeHolder<?>> getRecipesToAwardAndPopExperience(ServerLevel serverLevel, Vec3 vec3) {
        List<RecipeHolder<?>> list = Lists.newArrayList();

        for(it.unimi.dsi.fastutil.objects.Reference2IntMap.Entry<net.minecraft.resources.ResourceKey<net.minecraft.world.item.crafting.Recipe<?>>> entry : this.recipesUsed.reference2IntEntrySet()) {
            serverLevel.recipeAccess().byKey(entry.getKey()).ifPresent((p_155023_) -> {
                list.add(p_155023_);
                createExperience(serverLevel, vec3, entry.getIntValue(), ((AbstractCookingRecipe)p_155023_.value()).experience());
            });
        }

        return list;
    }

    private static void createExperience(ServerLevel serverLevel, Vec3 vec3, int i1, float scale) {
        int i = Mth.floor((float)i1 * scale);
        float f = Mth.frac((float)i1 * scale);
        if (f != 0.0F && Math.random() < (double)f) {
            ++i;
        }
        ExperienceOrb.award(serverLevel, vec3, i);
    }

    public static RecipeType<? extends AbstractCookingRecipe> getRecipeType(){
        if (AlexsCaves.COMMON_CONFIG.nuclearFurnaceCustomType.get()) {
            return ACRecipeRegistry.NUCLEAR_FURNACE_TYPE.get();
        }
        return AlexsCaves.COMMON_CONFIG.nuclearFurnaceBlastingOnly.get() ? RecipeType.BLASTING : RecipeType.SMELTING;
    }

    public static float getSpeedReduction(){
        if (AlexsCaves.COMMON_CONFIG.nuclearFurnaceCustomType.get()) {
            return SPEED_REDUCTION;
        }
        return AlexsCaves.COMMON_CONFIG.nuclearFurnaceBlastingOnly.get() ? SPEED_REDUCTION : SPEED_REDUCTION * 0.5F;
    }

    public static int getMaxFissionTime() {
        return (int) Math.ceil(100 * 64 * getSpeedReduction());
    }

}
