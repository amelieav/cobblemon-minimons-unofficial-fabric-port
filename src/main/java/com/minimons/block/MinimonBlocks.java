package com.minimons.block;

import com.minimons.Minimons;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;

public class MinimonBlocks {
   public static final Block MINIMON_DISPLAY = registerBlock("minimon_display", MinimonDisplayBlock::displayCase);
   public static final Block DISPLAY = registerBlock("display", MinimonDisplayBlock::display);
   public static final Block DISPLAY_PEDESTAL = registerBlock("display_pedestal", MinimonDisplayBlock::pedestal);

   private static Block registerBlock(String name, Function<Properties, Block> factory) {
      ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Minimons.id(name));
      Properties props = Properties.of().mapColor(MapColor.STONE).strength(1.5F).sound(SoundType.STONE).noOcclusion().setId(key);
      return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(props));
   }

   public static void register() {
      Minimons.LOGGER.debug("Registering Minimons Blocks");
   }
}
