package com.minimons.client.network;

import com.minimons.block.entity.PokemonAnimation;
import com.minimons.network.MinimonNetworking;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.BlockPos;

@Environment(EnvType.CLIENT)
public class MinimonClientNetworking {
   public static void sendAnimationPacket(BlockPos pos, PokemonAnimation animation) {
      ClientPlayNetworking.send(new MinimonNetworking.SetAnimationPayload(pos, animation.name()));
   }

   public static void sendAutoRotatePacket(BlockPos pos, boolean autoRotate, float rotation) {
      ClientPlayNetworking.send(new MinimonNetworking.SetAutoRotatePayload(pos, autoRotate, rotation));
   }

   public static void sendScalePacket(BlockPos pos, float scale) {
      ClientPlayNetworking.send(new MinimonNetworking.SetScalePayload(pos, scale));
   }

   public static void sendClearColorPacket(BlockPos pos) {
      ClientPlayNetworking.send(new MinimonNetworking.ClearColorPayload(pos));
   }

   public static void sendHideBlockPacket(BlockPos pos, boolean hide) {
      ClientPlayNetworking.send(new MinimonNetworking.SetHideBlockPayload(pos, hide));
   }

   public static void sendAutoRepeatPacket(BlockPos pos, boolean repeat) {
      ClientPlayNetworking.send(new MinimonNetworking.SetAutoRepeatPayload(pos, repeat));
   }

   public static void sendAutoRepeatMsPacket(BlockPos pos, int ms) {
      ClientPlayNetworking.send(new MinimonNetworking.SetAutoRepeatMsPayload(pos, ms));
   }

   public static void sendClearModelPacket(BlockPos pos) {
      ClientPlayNetworking.send(new MinimonNetworking.ClearModelPayload(pos));
   }
}
