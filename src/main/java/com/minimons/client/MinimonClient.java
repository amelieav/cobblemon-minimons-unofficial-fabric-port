package com.minimons.client;

import com.minimons.Minimons;
import com.minimons.block.MinimonBlocks;
import com.minimons.block.MinimonDisplayBlock;
import com.minimons.block.entity.MinimonBlockEntities;
import com.minimons.block.entity.MinimonDisplayBlockEntity;
import com.minimons.client.block.MinimonDisplayBlockClient;
import com.minimons.client.render.MinimonDisplayBlockEntityRenderer;
import com.minimons.client.screen.MinimonDisplayScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

@Environment(EnvType.CLIENT)
public class MinimonClient implements ClientModInitializer {
   public void onInitializeClient() {
      Minimons.LOGGER.debug("Initializing Minimons Client");
      BlockEntityRendererRegistry.register(MinimonBlockEntities.MINIMON_DISPLAY, MinimonDisplayBlockEntityRenderer::new);
      UseBlockCallback.EVENT
         .register(
            (player, world, hand, hitResult) -> {
               if (world.isClientSide() && hand == InteractionHand.MAIN_HAND) {
                  BlockEntity be = world.getBlockEntity(hitResult.getBlockPos());
                  if (be instanceof MinimonDisplayBlockEntity displayBlock && displayBlock.getMinimonData() != null && displayBlock.getMinimonData().isValid()) {
                     if (!displayBlock.isOwner(player)) {
                        return InteractionResult.PASS;
                     }

                     ItemStack heldItem = player.getMainHandItem();
                     if (player.isShiftKeyDown()
                        && heldItem.isEmpty()
                        && MinimonDisplayBlockClient.handleShiftRightClick(be, hitResult.getBlockPos(), player)) {
                        return InteractionResult.SUCCESS;
                     }

                     if (!player.isShiftKeyDown()) {
                        boolean var10000;
                        label32: {
                           if (heldItem.get(DataComponents.DYE) != null
                              && world.getBlockState(hitResult.getBlockPos()).getBlock() instanceof MinimonDisplayBlock displayBlock2
                              && displayBlock2.isDyeable()) {
                              var10000 = true;
                              break label32;
                           }

                           var10000 = false;
                        }

                        boolean isDyeOnDyeable = var10000;
                        if (!isDyeOnDyeable) {
                           Minecraft.getInstance().setScreenAndShow(new MinimonDisplayScreen(displayBlock));
                           return InteractionResult.SUCCESS;
                        }
                     }
                  }
               }

               return InteractionResult.PASS;
            }
         );
      Minimons.LOGGER.debug("Minimons Client initialized!");
   }
}
