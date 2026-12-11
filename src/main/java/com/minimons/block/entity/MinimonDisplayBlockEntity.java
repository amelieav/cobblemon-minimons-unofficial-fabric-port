package com.minimons.block.entity;

import com.minimons.block.MinimonDisplayBlock;
import com.minimons.data.MinimonData;
import java.lang.reflect.Method;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

public class MinimonDisplayBlockEntity extends BlockEntity {
   private static final String DATA_KEY = "MinimonData";
   private static final String ROTATION_KEY = "Rotation";
   private static final String ANIMATION_TIME_KEY = "AnimationTime";
   private static final String ANIMATION_KEY = "Animation";
   private static final String AUTO_ROTATE_KEY = "AutoRotate";
   private static final String COLOR_KEY = "DisplayColor";
   private static final String OWNER_KEY = "OwnerUUID";
   private MinimonData minimonData;
   private float rotation = 0.0F;
   private float animationTime = 0.0F;
   private long animationSerial = 0L;
   private boolean shouldRotate = true;
   private PokemonAnimation currentAnimation = PokemonAnimation.STAND;
   private DyeColor displayColor = null;
   private UUID ownerUUID = null;
   private boolean hideBlock = false;
   private boolean autoRepeat = false;
   private int autoRepeatMs = 3500;

   public MinimonDisplayBlockEntity(BlockPos pos, BlockState state) {
      super(MinimonBlockEntities.MINIMON_DISPLAY, pos, state);
   }

   public void clientTick() {
      this.animationTime += 0.05F;
      if (this.animationTime > 1000.0F) {
         this.animationTime = 0.0F;
      }

      if (this.shouldRotate) {
         this.rotation += 0.5F;
         if (this.rotation >= 360.0F) {
            this.rotation = 0.0F;
         }
      }
   }

   public void rotate() {
      this.rotation += 45.0F;
      if (this.rotation >= 360.0F) {
         this.rotation -= 360.0F;
      }

      this.shouldRotate = false;
      this.setChanged();
      if (this.level != null && !this.level.isClientSide()) {
         this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
      }
   }

   public MinimonData getMinimonData() {
      return this.minimonData;
   }

   public void setMinimonData(MinimonData data) {
      MinimonData oldData = this.minimonData;
      this.minimonData = data;
      this.setChanged();
      if (this.level != null && this.level.isClientSide() && oldData != null && data == null) {
         this.clearRendererCache();
      }

      if (this.level != null && !this.level.isClientSide()) {
         this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
      }
   }

   public float getRotation() {
      return this.rotation;
   }

   public void setRotation(float rotation) {
      this.rotation = rotation;
      this.setChanged();
   }

   public float getAnimationTime() {
      return this.animationTime;
   }

   public PokemonAnimation getCurrentAnimation() {
      return this.currentAnimation;
   }

   public void setAnimation(PokemonAnimation animation) {
      this.currentAnimation = animation;
      this.animationSerial++;
      this.setChanged();
      if (this.level != null && !this.level.isClientSide()) {
         this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
      }
   }

   public long getAnimationSerial() {
      return this.animationSerial;
   }

   public void cycleAnimation() {
      this.setAnimation(this.currentAnimation.next());
   }

   public boolean isAutoRotating() {
      return this.shouldRotate;
   }

   public void setAutoRotate(boolean autoRotate) {
      this.shouldRotate = autoRotate;
      this.setChanged();
      if (this.level != null && !this.level.isClientSide()) {
         this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
      }
   }

   public float getScale() {
      return this.minimonData != null ? this.minimonData.getScale() : 0.15F;
   }

   public void setScale(float scale) {
      if (this.minimonData != null) {
         this.minimonData.setScale(scale);
         this.setChanged();
         if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
         }
      }
   }

   @Nullable
   public DyeColor getDisplayColor() {
      return this.displayColor;
   }

   public void setDisplayColor(@Nullable DyeColor color) {
      this.displayColor = color;
      this.setChanged();
      if (this.level != null && !this.level.isClientSide()) {
         this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
      }
   }

   public boolean isHideBlock() {
      return this.hideBlock;
   }

   public void setHideBlock(boolean hide) {
      this.hideBlock = hide;
      this.setChanged();
      if (this.level != null && !this.level.isClientSide()) {
         this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
      }
   }

   public boolean isAutoRepeat() {
      return this.autoRepeat;
   }

   public void setAutoRepeat(boolean repeat) {
      this.autoRepeat = repeat;
      this.setChanged();
      if (this.level != null && !this.level.isClientSide()) {
         this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
      }
   }

   public int getAutoRepeatMs() {
      return this.autoRepeatMs;
   }

   public void setAutoRepeatMs(int ms) {
      this.autoRepeatMs = ms;
      this.setChanged();
      if (this.level != null && !this.level.isClientSide()) {
         this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
      }
   }

   @Nullable
   public UUID getOwnerUUID() {
      return this.ownerUUID;
   }

   public void setOwnerUUID(@Nullable UUID uuid) {
      this.ownerUUID = uuid;
      this.setChanged();
      if (this.level != null && !this.level.isClientSide()) {
         this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
      }
   }

   public boolean isOwner(Player player) {
      return this.ownerUUID == null ? true : this.ownerUUID.equals(player.getUUID());
   }

   protected void saveAdditional(ValueOutput output) {
      super.saveAdditional(output);
      if (this.minimonData != null) {
         CompoundTag dataTag = new CompoundTag();
         this.minimonData.saveToTag(dataTag);
         output.store("MinimonData", CompoundTag.CODEC, dataTag);
      }

      output.putFloat("Rotation", this.rotation);
      output.putFloat("AnimationTime", this.animationTime);
      output.putString("Animation", this.currentAnimation.name());
      output.putLong("AnimationSerial", this.animationSerial);
      output.putBoolean("HideBlock", this.hideBlock);
      output.putBoolean("AutoRepeat", this.autoRepeat);
      output.putInt("AutoRepeatMs", this.autoRepeatMs);
      output.putBoolean("AutoRotate", this.shouldRotate);
      if (this.displayColor != null) {
         output.putString("DisplayColor", this.displayColor.getName());
      }

      if (this.ownerUUID != null) {
         output.store("OwnerUUID", UUIDUtil.CODEC, this.ownerUUID);
      }
   }

   protected void loadAdditional(ValueInput input) {
      super.loadAdditional(input);
      MinimonData oldData = this.minimonData;
      this.minimonData = input.read("MinimonData", CompoundTag.CODEC).map(MinimonData::fromTag).orElse(null);
      if (this.level != null && this.level.isClientSide() && oldData != null && this.minimonData == null) {
         this.clearRendererCache();
      }

      this.rotation = input.getFloatOr("Rotation", 0.0F);
      this.animationTime = input.getFloatOr("AnimationTime", 0.0F);
      input.getString("Animation").ifPresent(name -> this.currentAnimation = PokemonAnimation.fromName(name));
      this.shouldRotate = input.getBooleanOr("AutoRotate", this.shouldRotate);
      this.animationSerial = input.getLongOr("AnimationSerial", this.animationSerial);
      this.hideBlock = input.getBooleanOr("HideBlock", this.hideBlock);
      this.autoRepeat = input.getBooleanOr("AutoRepeat", this.autoRepeat);
      this.autoRepeatMs = input.getIntOr("AutoRepeatMs", this.autoRepeatMs);
      this.displayColor = input.getString("DisplayColor").map(name -> DyeColor.byName(name, null)).orElse(null);
      this.ownerUUID = input.read("OwnerUUID", UUIDUtil.CODEC).orElse(null);
   }

   public void preRemoveSideEffects(BlockPos pos, BlockState state) {
      super.preRemoveSideEffects(pos, state);
      if (this.level != null) {
         MinimonDisplayBlock.dropContents(state, this.level, pos, this);
      }
   }

   private void clearRendererCache() {
      try {
         Class<?> rendererClass = Class.forName("com.minimons.client.render.MinimonDisplayBlockEntityRenderer");
         Method clearMethod = rendererClass.getMethod("clearCacheForPosition", BlockPos.class);
         clearMethod.invoke(null, this.worldPosition);
      } catch (Exception var3) {
      }
   }

   @Nullable
   public Packet<ClientGamePacketListener> getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }

   public CompoundTag getUpdateTag(Provider registries) {
      return this.saveWithoutMetadata(registries);
   }
}
