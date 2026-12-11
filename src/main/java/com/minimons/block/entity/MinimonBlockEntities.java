package com.minimons.block.entity;

import com.minimons.Minimons;
import com.minimons.block.MinimonBlocks;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public class MinimonBlockEntities {
   public static final BlockEntityType<MinimonDisplayBlockEntity> MINIMON_DISPLAY = Registry.register(
      BuiltInRegistries.BLOCK_ENTITY_TYPE,
      Minimons.id("minimon_display"),
      FabricBlockEntityTypeBuilder.create(MinimonDisplayBlockEntity::new, MinimonBlocks.MINIMON_DISPLAY, MinimonBlocks.DISPLAY, MinimonBlocks.DISPLAY_PEDESTAL)
         .build()
   );

   public static void register() {
      Minimons.LOGGER.debug("Registering Minimons Block Entities");
   }
}
