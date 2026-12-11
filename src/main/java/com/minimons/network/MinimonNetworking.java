package com.minimons.network;

import com.minimons.Minimons;
import com.minimons.block.MinimonDisplayBlock;
import com.minimons.block.entity.MinimonDisplayBlockEntity;
import com.minimons.block.entity.PokemonAnimation;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

public class MinimonNetworking {
   public static final Identifier SET_ANIMATION_ID = Identifier.fromNamespaceAndPath("cobblemon_minimons", "set_animation");
   public static final Identifier SET_AUTO_ROTATE_ID = Identifier.fromNamespaceAndPath("cobblemon_minimons", "set_auto_rotate");
   public static final Identifier SET_SCALE_ID = Identifier.fromNamespaceAndPath("cobblemon_minimons", "set_scale");
   public static final Identifier CLEAR_COLOR_ID = Identifier.fromNamespaceAndPath("cobblemon_minimons", "clear_color");
   public static final Identifier SET_HIDE_BLOCK_ID = Identifier.fromNamespaceAndPath("cobblemon_minimons", "set_hide_block");
   public static final Identifier SET_AUTO_REPEAT_ID = Identifier.fromNamespaceAndPath("cobblemon_minimons", "set_auto_repeat");
   public static final Identifier SET_AUTO_REPEAT_MS_ID = Identifier.fromNamespaceAndPath("cobblemon_minimons", "set_auto_repeat_ms");
   public static final Identifier CLEAR_MODEL_ID = Identifier.fromNamespaceAndPath("cobblemon_minimons", "clear_model");

   public static void registerPayloads() {
      PayloadTypeRegistry.serverboundPlay().register(MinimonNetworking.SetAnimationPayload.TYPE, MinimonNetworking.SetAnimationPayload.CODEC);
      PayloadTypeRegistry.serverboundPlay().register(MinimonNetworking.SetAutoRotatePayload.TYPE, MinimonNetworking.SetAutoRotatePayload.CODEC);
      PayloadTypeRegistry.serverboundPlay().register(MinimonNetworking.SetScalePayload.TYPE, MinimonNetworking.SetScalePayload.CODEC);
      PayloadTypeRegistry.serverboundPlay().register(MinimonNetworking.ClearColorPayload.TYPE, MinimonNetworking.ClearColorPayload.CODEC);
      PayloadTypeRegistry.serverboundPlay().register(MinimonNetworking.SetHideBlockPayload.TYPE, MinimonNetworking.SetHideBlockPayload.CODEC);
      PayloadTypeRegistry.serverboundPlay().register(MinimonNetworking.SetAutoRepeatPayload.TYPE, MinimonNetworking.SetAutoRepeatPayload.CODEC);
      PayloadTypeRegistry.serverboundPlay().register(MinimonNetworking.SetAutoRepeatMsPayload.TYPE, MinimonNetworking.SetAutoRepeatMsPayload.CODEC);
      PayloadTypeRegistry.serverboundPlay().register(MinimonNetworking.ClearModelPayload.TYPE, MinimonNetworking.ClearModelPayload.CODEC);
   }

   public static void registerServerReceivers() {
      ServerPlayNetworking.registerGlobalReceiver(MinimonNetworking.SetAnimationPayload.TYPE, (payload, context) -> {
         ServerPlayer player = context.player();
         BlockPos pos = payload.pos();
         String animationName = payload.animationName();
         context.server().execute(() -> {
            if (!(player.distanceToSqr((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5) > 64.0)) {
               if (player.level().getBlockEntity(pos) instanceof MinimonDisplayBlockEntity displayBlock) {
                  PokemonAnimation animation = PokemonAnimation.fromName(animationName);
                  displayBlock.setAnimation(animation);
                  Minimons.LOGGER.debug("Set animation to {} for display at {}", animationName, pos);
               }
            }
         });
      });
      ServerPlayNetworking.registerGlobalReceiver(MinimonNetworking.SetAutoRotatePayload.TYPE, (payload, context) -> {
         ServerPlayer player = context.player();
         BlockPos pos = payload.pos();
         boolean autoRotate = payload.autoRotate();
         float rotation = payload.rotation();
         context.server().execute(() -> {
            if (!(player.distanceToSqr((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5) > 64.0)) {
               if (player.level().getBlockEntity(pos) instanceof MinimonDisplayBlockEntity displayBlock) {
                  if (!autoRotate) {
                     displayBlock.setRotation(rotation);
                  }

                  displayBlock.setAutoRotate(autoRotate);
                  Minimons.LOGGER.debug("Set auto-rotate to {} (rotation: {}) for display at {}", new Object[]{autoRotate, rotation, pos});
               }
            }
         });
      });
      ServerPlayNetworking.registerGlobalReceiver(MinimonNetworking.SetScalePayload.TYPE, (payload, context) -> {
         ServerPlayer player = context.player();
         BlockPos pos = payload.pos();
         float scale = payload.scale();
         context.server().execute(() -> {
            if (!(player.distanceToSqr((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5) > 64.0)) {
               if (player.level().getBlockEntity(pos) instanceof MinimonDisplayBlockEntity displayBlock) {
                  float clampedScale = Math.max(0.05F, Math.min(2.0F, scale));
                  displayBlock.setScale(clampedScale);
                  Minimons.LOGGER.debug("Set scale to {} for display at {}", clampedScale, pos);
               }
            }
         });
      });
      ServerPlayNetworking.registerGlobalReceiver(MinimonNetworking.ClearColorPayload.TYPE, (payload, context) -> {
         ServerPlayer player = context.player();
         BlockPos pos = payload.pos();
         context.server().execute(() -> {
            if (!(player.distanceToSqr((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5) > 64.0)) {
               if (player.level().getBlockEntity(pos) instanceof MinimonDisplayBlockEntity displayBlock) {
                  displayBlock.setDisplayColor(null);
                  BlockState state = player.level().getBlockState(pos);
                  if (state.hasProperty(MinimonDisplayBlock.COLOR)) {
                     player.level().setBlock(pos, (BlockState)state.setValue(MinimonDisplayBlock.COLOR, 0), 3);
                  }

                  Minimons.LOGGER.debug("Cleared color for display at {}", pos);
               }
            }
         });
      });
      ServerPlayNetworking.registerGlobalReceiver(MinimonNetworking.SetHideBlockPayload.TYPE, (payload, context) -> {
         ServerPlayer player = context.player();
         BlockPos pos = payload.pos();
         boolean hide = payload.hide();
         context.server().execute(() -> {
            if (!(player.distanceToSqr((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5) > 64.0)) {
               if (player.level().getBlockEntity(pos) instanceof MinimonDisplayBlockEntity displayBlock) {
                  if (!displayBlock.isOwner(player)) {
                     return;
                  }

                  displayBlock.setHideBlock(hide);
                  BlockState state = player.level().getBlockState(pos);
                  if (state.hasProperty(MinimonDisplayBlock.HIDDEN)) {
                     player.level().setBlock(pos, (BlockState)state.setValue(MinimonDisplayBlock.HIDDEN, hide), 3);
                  }

                  Minimons.LOGGER.debug("Set hide-block={} for display at {}", hide, pos);
               }
            }
         });
      });
      ServerPlayNetworking.registerGlobalReceiver(MinimonNetworking.SetAutoRepeatPayload.TYPE, (payload, context) -> {
         ServerPlayer player = context.player();
         BlockPos pos = payload.pos();
         boolean repeat = payload.repeat();
         context.server().execute(() -> {
            if (!(player.distanceToSqr((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5) > 64.0)) {
               if (player.level().getBlockEntity(pos) instanceof MinimonDisplayBlockEntity displayBlock) {
                  if (!displayBlock.isOwner(player)) {
                     return;
                  }

                  displayBlock.setAutoRepeat(repeat);
                  Minimons.LOGGER.debug("Set auto-repeat={} for display at {}", repeat, pos);
               }
            }
         });
      });
      ServerPlayNetworking.registerGlobalReceiver(MinimonNetworking.SetAutoRepeatMsPayload.TYPE, (payload, context) -> {
         ServerPlayer player = context.player();
         BlockPos pos = payload.pos();
         int ms = payload.ms();
         context.server().execute(() -> {
            if (!(player.distanceToSqr((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5) > 64.0)) {
               if (player.level().getBlockEntity(pos) instanceof MinimonDisplayBlockEntity displayBlock) {
                  if (!displayBlock.isOwner(player)) {
                     return;
                  }

                  int clamped = Math.max(100, Math.min(20000, ms));
                  displayBlock.setAutoRepeatMs(clamped);
                  Minimons.LOGGER.debug("Set auto-repeat-ms={} for display at {}", clamped, pos);
               }
            }
         });
      });
      ServerPlayNetworking.registerGlobalReceiver(MinimonNetworking.ClearModelPayload.TYPE, (payload, context) -> {
         ServerPlayer player = context.player();
         BlockPos pos = payload.pos();
         context.server().execute(() -> {
            if (!(player.distanceToSqr((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5) > 64.0)) {
               if (player.level().getBlockEntity(pos) instanceof MinimonDisplayBlockEntity displayBlock) {
                  if (!displayBlock.isOwner(player)) {
                     return;
                  }

                  displayBlock.setMinimonData(null);
                  Minimons.LOGGER.debug("Cleared model for display at {}", pos);
               }
            }
         });
      });
   }

   public static record ClearColorPayload(BlockPos pos) implements CustomPacketPayload {
      public static final Type<MinimonNetworking.ClearColorPayload> TYPE = new Type(MinimonNetworking.CLEAR_COLOR_ID);
      public static final StreamCodec<FriendlyByteBuf, MinimonNetworking.ClearColorPayload> CODEC = StreamCodec.of(
         (buf, payload) -> buf.writeBlockPos(payload.pos), buf -> new MinimonNetworking.ClearColorPayload(buf.readBlockPos())
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public static record ClearModelPayload(BlockPos pos) implements CustomPacketPayload {
      public static final Type<MinimonNetworking.ClearModelPayload> TYPE = new Type(MinimonNetworking.CLEAR_MODEL_ID);
      public static final StreamCodec<FriendlyByteBuf, MinimonNetworking.ClearModelPayload> CODEC = StreamCodec.of(
         (buf, payload) -> buf.writeBlockPos(payload.pos), buf -> new MinimonNetworking.ClearModelPayload(buf.readBlockPos())
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public static record SetAnimationPayload(BlockPos pos, String animationName) implements CustomPacketPayload {
      public static final Type<MinimonNetworking.SetAnimationPayload> TYPE = new Type(MinimonNetworking.SET_ANIMATION_ID);
      public static final StreamCodec<FriendlyByteBuf, MinimonNetworking.SetAnimationPayload> CODEC = StreamCodec.of((buf, payload) -> {
         buf.writeBlockPos(payload.pos);
         buf.writeUtf(payload.animationName);
      }, buf -> new MinimonNetworking.SetAnimationPayload(buf.readBlockPos(), buf.readUtf()));

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public static record SetAutoRepeatMsPayload(BlockPos pos, int ms) implements CustomPacketPayload {
      public static final Type<MinimonNetworking.SetAutoRepeatMsPayload> TYPE = new Type(MinimonNetworking.SET_AUTO_REPEAT_MS_ID);
      public static final StreamCodec<FriendlyByteBuf, MinimonNetworking.SetAutoRepeatMsPayload> CODEC = StreamCodec.of((buf, payload) -> {
         buf.writeBlockPos(payload.pos);
         buf.writeInt(payload.ms);
      }, buf -> new MinimonNetworking.SetAutoRepeatMsPayload(buf.readBlockPos(), buf.readInt()));

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public static record SetAutoRepeatPayload(BlockPos pos, boolean repeat) implements CustomPacketPayload {
      public static final Type<MinimonNetworking.SetAutoRepeatPayload> TYPE = new Type(MinimonNetworking.SET_AUTO_REPEAT_ID);
      public static final StreamCodec<FriendlyByteBuf, MinimonNetworking.SetAutoRepeatPayload> CODEC = StreamCodec.of((buf, payload) -> {
         buf.writeBlockPos(payload.pos);
         buf.writeBoolean(payload.repeat);
      }, buf -> new MinimonNetworking.SetAutoRepeatPayload(buf.readBlockPos(), buf.readBoolean()));

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public static record SetAutoRotatePayload(BlockPos pos, boolean autoRotate, float rotation) implements CustomPacketPayload {
      public static final Type<MinimonNetworking.SetAutoRotatePayload> TYPE = new Type(MinimonNetworking.SET_AUTO_ROTATE_ID);
      public static final StreamCodec<FriendlyByteBuf, MinimonNetworking.SetAutoRotatePayload> CODEC = StreamCodec.of((buf, payload) -> {
         buf.writeBlockPos(payload.pos);
         buf.writeBoolean(payload.autoRotate);
         buf.writeFloat(payload.rotation);
      }, buf -> new MinimonNetworking.SetAutoRotatePayload(buf.readBlockPos(), buf.readBoolean(), buf.readFloat()));

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public static record SetHideBlockPayload(BlockPos pos, boolean hide) implements CustomPacketPayload {
      public static final Type<MinimonNetworking.SetHideBlockPayload> TYPE = new Type(MinimonNetworking.SET_HIDE_BLOCK_ID);
      public static final StreamCodec<FriendlyByteBuf, MinimonNetworking.SetHideBlockPayload> CODEC = StreamCodec.of((buf, payload) -> {
         buf.writeBlockPos(payload.pos);
         buf.writeBoolean(payload.hide);
      }, buf -> new MinimonNetworking.SetHideBlockPayload(buf.readBlockPos(), buf.readBoolean()));

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public static record SetScalePayload(BlockPos pos, float scale) implements CustomPacketPayload {
      public static final Type<MinimonNetworking.SetScalePayload> TYPE = new Type(MinimonNetworking.SET_SCALE_ID);
      public static final StreamCodec<FriendlyByteBuf, MinimonNetworking.SetScalePayload> CODEC = StreamCodec.of((buf, payload) -> {
         buf.writeBlockPos(payload.pos);
         buf.writeFloat(payload.scale);
      }, buf -> new MinimonNetworking.SetScalePayload(buf.readBlockPos(), buf.readFloat()));

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }
}
