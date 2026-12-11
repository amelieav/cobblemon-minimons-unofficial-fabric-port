package com.minimons.item;

import com.minimons.Minimons;
import com.minimons.block.MinimonBlocks;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.block.Block;

public class MinimonItems {
   private static final ResourceKey<CreativeModeTab> TOOLS_TAB = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("tools_and_utilities"));
   public static final Item MINIMON_DISPLAY_CASE = registerItem("minimon_display_case", MinimonBlocks.MINIMON_DISPLAY);
   public static final Item DISPLAY = registerItem("display", MinimonBlocks.DISPLAY);
   public static final Item DISPLAY_PEDESTAL = registerItem("display_pedestal", MinimonBlocks.DISPLAY_PEDESTAL);

   private static Item registerItem(String name, Block block) {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Minimons.id(name));
      Properties props = new Properties().stacksTo(1).setId(key);
      return Registry.register(BuiltInRegistries.ITEM, key, new MinimonItem(props, block));
   }

   public static void register() {
      Minimons.LOGGER.debug("Registering Minimons Items");
      CreativeModeTabEvents.modifyOutputEvent(TOOLS_TAB).register(entries -> {
         entries.accept(MINIMON_DISPLAY_CASE);
         entries.accept(DISPLAY);
         entries.accept(DISPLAY_PEDESTAL);
      });
   }
}
