package com.minimons.item;

import com.minimons.Minimons;
import com.minimons.block.MinimonDisplayBlock;
import com.minimons.block.entity.MinimonDisplayBlockEntity;
import com.minimons.data.MinimonData;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.function.Consumer;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class MinimonItem extends Item {
   private final Block displayBlock;

   public MinimonItem(Properties properties, Block displayBlock) {
      super(properties);
      this.displayBlock = displayBlock;
   }

   public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity entity, InteractionHand hand) {
      String entityClassName = entity.getClass().getName();
      if (entityClassName.contains("PokemonEntity")) {
         if (!player.level().isClientSide()) {
            MinimonData existingData = MinimonData.fromStack(stack);
            if (existingData != null && existingData.isValid()) {
               player.sendOverlayMessage(Component.literal("§cThis Minimon already contains a Pokemon! Place it first."));
               return InteractionResult.FAIL;
            }

            if (!this.isOwnedByPlayer(entity, player)) {
               player.sendOverlayMessage(Component.literal("§cYou can only create Minimons of your own Pokemon!"));
               return InteractionResult.FAIL;
            }

            MinimonData data = this.extractPokemonData(entity);
            Minimons.LOGGER.debug("Extracted data: {}", data != null ? "speciesId=" + data.getSpeciesId() : "null");
            if (data != null && data.isValid()) {
               ItemStack newStack = stack.copy();
               data.saveToStack(newStack);
               player.setItemInHand(hand, newStack);
               String pokemonName = this.formatSpeciesName(data.getSpeciesId());
               String message = data.isShiny() ? "§6Captured " + pokemonName + "'s Minimon!" : "§aCaptured " + pokemonName + "'s Minimon!";
               player.sendOverlayMessage(Component.literal(message));
               Minimons.LOGGER
                  .debug(
                     "Player {} captured {} (shiny: {}, form: {})",
                     new Object[]{player.getName().getString(), data.getSpeciesId(), data.isShiny(), data.getFormName()}
                  );
               return InteractionResult.SUCCESS;
            }

            Minimons.LOGGER.warn("Failed to extract Pokemon data or data is invalid");
            player.sendOverlayMessage(Component.literal("§cFailed to capture Pokemon data!"));
         }

         return player.level().isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
      } else {
         return InteractionResult.PASS;
      }
   }

   public InteractionResult useOn(UseOnContext context) {
      Level level = context.getLevel();
      BlockPos clickedPos = context.getClickedPos();
      BlockPos placePos = clickedPos.relative(context.getClickedFace());
      if (!level.isClientSide()) {
         ItemStack stack = context.getItemInHand();
         MinimonData data = MinimonData.fromStack(stack);
         if (data != null && data.isValid()) {
            BlockState existingState = level.getBlockState(placePos);
            if (existingState.isAir() || existingState.canBeReplaced()) {
               BlockState stateToPlace = this.displayBlock.defaultBlockState();
               if (context.getPlayer() != null && stateToPlace.hasProperty(MinimonDisplayBlock.FACING)) {
                  stateToPlace = (BlockState)stateToPlace.setValue(MinimonDisplayBlock.FACING, context.getPlayer().getDirection().getOpposite());
               }

               CustomData customData = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
               int savedColorValue = 0;
               if (customData != null) {
                  CompoundTag tag = customData.copyTag();
                  if (tag.contains("DisplayColor")) {
                     savedColorValue = tag.getIntOr("DisplayColor", 0);
                     if (stateToPlace.hasProperty(MinimonDisplayBlock.COLOR)) {
                        stateToPlace = (BlockState)stateToPlace.setValue(MinimonDisplayBlock.COLOR, savedColorValue);
                     }
                  }
               }

               level.setBlock(placePos, stateToPlace, 3);
               if (level.getBlockEntity(placePos) instanceof MinimonDisplayBlockEntity blockEntity) {
                  blockEntity.setMinimonData(data);
                  if (context.getPlayer() != null) {
                     blockEntity.setOwnerUUID(context.getPlayer().getUUID());
                  }

                  if (savedColorValue > 0 && savedColorValue <= 16) {
                     DyeColor dyeColor = DyeColor.byId(savedColorValue - 1);
                     blockEntity.setDisplayColor(dyeColor);
                  }
               }

               if (context.getPlayer() != null && !context.getPlayer().getAbilities().instabuild) {
                  stack.shrink(1);
               }

               return InteractionResult.SUCCESS;
            }
         } else if (context.getPlayer() != null) {
            context.getPlayer().sendOverlayMessage(Component.literal("§7Right-click on a Pokemon to capture it first!"));
         }
      }

      return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
   }

   private boolean isOwnedByPlayer(LivingEntity entity, Player player) {
      try {
         Method getPokemon = entity.getClass().getMethod("getPokemon");
         Object pokemon = getPokemon.invoke(entity);
         if (pokemon == null) {
            return false;
         }

         UUID ownerUUID = null;

         try {
            Object uuid = pokemon.getClass().getMethod("getOwnerUUID").invoke(pokemon);
            if (uuid instanceof UUID u) {
               ownerUUID = u;
            }
         } catch (NoSuchMethodException var6) {
            try {
               Object uuid = pokemon.getClass().getMethod("getOwnerId").invoke(pokemon);
               if (uuid instanceof UUID u) {
                  ownerUUID = u;
               }
            } catch (NoSuchMethodException var5) {
               Minimons.LOGGER.debug("Could not find owner method on Pokemon class");
            }
         }

         if (ownerUUID == null) {
            Minimons.LOGGER.debug("Pokemon has no owner (wild Pokemon)");
            return false;
         }

         boolean isOwner = ownerUUID.equals(player.getUUID());
         Minimons.LOGGER.debug("Pokemon owner check: ownerUUID={}, playerUUID={}, isOwner={}", new Object[]{ownerUUID, player.getUUID(), isOwner});
         return isOwner;
      } catch (Exception var7) {
         Minimons.LOGGER.debug("Error checking Pokemon ownership: {}", var7.getMessage());
         return false;
      }
   }

   private MinimonData extractPokemonData(LivingEntity entity) {
      try {
         Method getPokemon = entity.getClass().getMethod("getPokemon");
         Object pokemon = getPokemon.invoke(entity);
         if (pokemon == null) {
            return null;
         } else {
            MinimonData data = new MinimonData();
            Method getSpecies = pokemon.getClass().getMethod("getSpecies");
            Object species = getSpecies.invoke(pokemon);
            if (species != null) {
               Method getResourceIdentifier = species.getClass().getMethod("getResourceIdentifier");
               Object resourceId = getResourceIdentifier.invoke(species);
               if (resourceId != null) {
                  data.setSpeciesId(resourceId.toString());
               }
            }

            Method getShiny = pokemon.getClass().getMethod("getShiny");
            Object shiny = getShiny.invoke(pokemon);
            if (shiny instanceof Boolean) {
               data.setShiny((Boolean)shiny);
            }

            try {
               Method getForm = pokemon.getClass().getMethod("getForm");
               Object form = getForm.invoke(pokemon);
               if (form != null) {
                  Method getName = form.getClass().getMethod("getName");
                  Object formName = getName.invoke(form);
                  if (formName != null) {
                     data.setFormName(formName.toString());
                     Minimons.LOGGER.debug("Captured form: {}", formName);
                  }
               }
            } catch (Exception var15) {
               Minimons.LOGGER.debug("Could not get form: {}", var15.getMessage());
            }

            try {
               Method getAspects = pokemon.getClass().getMethod("getAspects");
               if (getAspects.invoke(pokemon) instanceof Set<?> rawAspects) {
                  Set<String> aspectSet = new HashSet<>();
                  for (Object o : rawAspects) {
                     aspectSet.add(String.valueOf(o));
                  }

                  data.setAspects(new HashSet<>(aspectSet));
                  if (!aspectSet.isEmpty()) {
                     Minimons.LOGGER.debug("Captured aspects: {}", aspectSet);
                  }
               }
            } catch (Exception var14) {
            }

            try {
               Method getGender = pokemon.getClass().getMethod("getGender");
               Object gender = getGender.invoke(pokemon);
               if (gender != null) {
                  data.setGender(gender.toString().toLowerCase());
               }
            } catch (Exception var13) {
            }

            return data;
         }
      } catch (Exception var16) {
         Minimons.LOGGER.error("Failed to extract Pokemon data: {}", var16.getMessage());
         return null;
      }
   }

   public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
      MinimonData data = MinimonData.fromStack(stack);
      if (data != null && data.isValid()) {
         tooltip.accept(Component.literal("§7Species: §f" + this.formatSpeciesName(data.getSpeciesId())));
         if (data.isShiny()) {
            tooltip.accept(Component.literal("§6✦ Shiny!"));
         }

         if (data.getFormName() != null && !data.getFormName().isEmpty() && !data.getFormName().equals("normal")) {
            tooltip.accept(Component.literal("§7Form: §f" + this.formatFormName(data.getFormName())));
         }

         tooltip.accept(Component.literal(""));
         tooltip.accept(Component.literal("§aRight-click block to place"));
      } else {
         tooltip.accept(Component.literal("§7Right-click on a Pokemon"));
         tooltip.accept(Component.literal("§7to capture its appearance!"));
      }

      super.appendHoverText(stack, context, display, tooltip, flag);
   }

   public Component getName(ItemStack stack) {
      MinimonData data = MinimonData.fromStack(stack);
      if (data != null && data.isValid()) {
         String name = this.formatSpeciesName(data.getSpeciesId());
         return data.isShiny() ? Component.literal("§6Shiny " + name + " Minimon") : Component.literal(name + " Minimon");
      } else {
         return super.getName(stack);
      }
   }

   private String formatSpeciesName(String speciesId) {
      if (speciesId == null) {
         return "Unknown";
      } else {
         String name = speciesId.contains(":") ? speciesId.split(":")[1] : speciesId;
         return name.substring(0, 1).toUpperCase() + name.substring(1).toLowerCase();
      }
   }

   private String formatFormName(String formName) {
      return formName == null ? "" : formName.substring(0, 1).toUpperCase() + formName.substring(1).toLowerCase().replace("_", " ");
   }
}
