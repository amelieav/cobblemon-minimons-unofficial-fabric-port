package com.minimons;

import com.minimons.block.MinimonBlocks;
import com.minimons.block.entity.MinimonBlockEntities;
import com.minimons.item.MinimonItems;
import com.minimons.network.MinimonNetworking;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Minimons implements ModInitializer {
   public static final String MOD_ID = "cobblemon_minimons";
   public static final Logger LOGGER = LoggerFactory.getLogger("cobblemon_minimons");

   public void onInitialize() {
      LOGGER.debug("Initializing Minimons - Display your Pokemon!");
      MinimonItems.register();
      MinimonBlocks.register();
      MinimonBlockEntities.register();
      MinimonNetworking.registerPayloads();
      MinimonNetworking.registerServerReceivers();
      LOGGER.debug("Minimons initialized successfully!");
   }

   public static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath("cobblemon_minimons", path);
   }
}
