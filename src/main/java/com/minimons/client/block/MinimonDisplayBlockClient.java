package com.minimons.client.block;

import com.minimons.block.entity.MinimonDisplayBlockEntity;
import com.minimons.data.MinimonData;
import com.minimons.network.MinimonNetworking;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;

@Environment(EnvType.CLIENT)
public class MinimonDisplayBlockClient {
   public static boolean handleShiftRightClick(BlockEntity be, BlockPos pos, Player player) {
      if (be instanceof MinimonDisplayBlockEntity displayBlock) {
         MinimonData data = displayBlock.getMinimonData();
         if (data != null && data.isValid()) {
            if (!displayBlock.isOwner(player)) {
               return true;
            }

            boolean newRotateState = !displayBlock.isAutoRotating();
            float currentRotation = displayBlock.getRotation();
            ClientPlayNetworking.send(new MinimonNetworking.SetAutoRotatePayload(pos, newRotateState, currentRotation));
            String message = newRotateState ? "§aAuto-rotate enabled" : "§cAuto-rotate disabled";
            player.sendOverlayMessage(Component.literal(message));
            return true;
         }
      }

      return false;
   }
}
