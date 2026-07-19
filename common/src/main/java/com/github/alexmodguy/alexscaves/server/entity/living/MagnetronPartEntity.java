package com.github.alexmodguy.alexscaves.server.entity.living;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.entity.util.MagnetronJoint;
import com.github.alexmodguy.alexscaves.server.message.MultipartEntityMessage;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import com.github.alexmodguy.alexscaves.server.entity.util.PartEntity;

public class MagnetronPartEntity extends PartEntity<MagnetronEntity> {

    private final MagnetronJoint joint;
    private BlockPos startPosition;
    private BlockState blockState;
    private EntityDimensions size;
    public boolean left;
    public float scale = 1;
    private final BlockState STONE = Blocks.STONE.defaultBlockState();

    public MagnetronPartEntity(MagnetronEntity parent, MagnetronJoint joint, boolean left) {
        super(parent);
        this.blocksBuilding = true;
        this.size = EntityDimensions.fixed(0.9F, 0.9F);
        this.joint = joint;
        this.left = left;
        this.refreshDimensions();
    }


    public EntityDimensions getDimensions(Pose pose) {
        return size;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    public MagnetronJoint getJoint() {
        return joint;
    }

    public boolean isLeft() {
        return left;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        MagnetronEntity parent = this.getParent();
        if (parent == null) {
            return InteractionResult.PASS;
        } else {
            this.playSound(SoundEvents.ITEM_BREAK.value());
            if (player.level().isClientSide()) {
                AlexsCaves.sendMSGToServer(new MultipartEntityMessage(parent.getId(), player.getId(), 0));
            }
            return parent.interact(player, hand, location);
        }
    }

    @Override
    public boolean save(ValueOutput tag) {
        return false;
    }

    @Override
    public boolean canBeCollidedWith(@javax.annotation.Nullable Entity other) {
        MagnetronEntity parent = this.getParent();
        return parent != null && parent.canBeCollidedWith(other);
    }


    @Override
    public boolean isPickable() {
        MagnetronEntity parent = this.getParent();
        return parent != null && parent.isPickable();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        MagnetronEntity parent = this.getParent();
        if (!this.isInvulnerableToBase(source) && parent != null) {
            Entity player = source.getEntity();
            if (player != null && player.level().isClientSide()) {
                AlexsCaves.sendMSGToServer(new MultipartEntityMessage(parent.getId(), player.getId(), 1));
            }
        }
        return false;
    }

    // 26.2: melee routes through the CLIENT hurt path (Player.attack -> target.hurtClient). Forward the hit to the
    // parent via the multipart packet here — hurtServer's isClientSide() guard is never true server-side.
    @Override
    public boolean hurtClient(DamageSource source) {
        MagnetronEntity parent = this.getParent();
        if (!this.isInvulnerableToBase(source) && parent != null) {
            Entity player = source.getEntity();
            if (player != null) {
                AlexsCaves.sendMSGToServer(new MultipartEntityMessage(parent.getId(), player.getId(), 1));
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean is(Entity entityIn) {
        return this == entityIn || this.getParent() == entityIn;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {

    }

    @Override
    protected void readAdditionalSaveData(ValueInput compound) {

    }

    @Override
    protected void addAdditionalSaveData(ValueOutput compound) {

    }


    public boolean shouldBeSaved() {
        return false;
    }

    public void positionMultipart(MagnetronEntity entity) {
        Vec3 targetPos = entity.position().add(this.joint.getTargetPosition(entity, left));
        Vec3 start = startPosition == null ? entity.position() : Vec3.atCenterOf(startPosition);
        Vec3 addToStart = targetPos.subtract(start);
        this.setPos(start.add(addToStart.scale(entity.getFormProgress(1.0F))));
    }

    public void setStartsAt(BlockPos pos) {
        startPosition = pos;
    }

    public BlockPos getStartPosition() {
        return startPosition;
    }

    public BlockState getBlockState() {
        return blockState;
    }
    public BlockState getVisualBlockState() {
        MagnetronEntity parent = this.getParent();
        return blockState == null && parent != null && parent.isAlive() ? STONE : blockState;
    }

    public void setBlockState(BlockState state) {
        blockState = state;
    }

    public double getLowPoint() {
        return this.getBoundingBox().minY;
    }
}
