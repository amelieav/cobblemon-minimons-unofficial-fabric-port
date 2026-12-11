package com.minimons.client.render;

import com.minimons.Minimons;
import com.minimons.block.MinimonBlocks;
import com.minimons.block.MinimonDisplayBlock;
import com.minimons.block.entity.MinimonDisplayBlockEntity;
import com.minimons.block.entity.PokemonAnimation;
import com.minimons.data.MinimonData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.lang.reflect.AccessibleObject;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

@Environment(EnvType.CLIENT)
public class MinimonDisplayBlockEntityRenderer implements BlockEntityRenderer<MinimonDisplayBlockEntity, MinimonDisplayBlockEntityRenderer.State> {
   private static final Map<String, Object> entityCache = new HashMap<>();
   private static Class<?> pokemonEntityClass = null;
   private static Class<?> pokemonClass = null;
   private static Class<?> speciesClass = null;
   private static Object pokemonSpeciesRegistry = null;
   private static boolean reflectionInitialized = false;
   private static boolean reflectionFailed = false;
   private static Method setEnablePoseTypeRecalculationMethod = null;
   private static boolean poseMethodCached = false;
   private static final double MAX_RENDER_DISTANCE_SQ = 2304.0;
   private static final long NAMED_ANIMATION_REPEAT_MS = 1500L;
   private static final float HIDE_BLOCK_Y_OFFSET = -0.2F;
   private final Map<BlockPos, Integer> lastGameTickMap = new HashMap<>();
   private static boolean shadowDisabled = false;
   private final EntityRenderDispatcher entityRenderDispatcher;
   private static final float FIT_SIZE = 0.6F;
   private static int nextFakeId = 0;
   private static long lastLogTime = 0L;
   private static final Map<String, Long> failedUntil = new HashMap<>();
   private static boolean hasLoggedAnimationMethods = false;
   private final Map<BlockPos, String> lastAnimationMap = new HashMap<>();
   private final Map<BlockPos, Long> lastAnimationSerialMap = new HashMap<>();
   private final Map<BlockPos, Boolean> entityBattleStateMap = new HashMap<>();
   private final Map<BlockPos, Long> lastNamedTriggerMap = new HashMap<>();

   public MinimonDisplayBlockEntityRenderer(Context context) {
      this.entityRenderDispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
      if (!reflectionInitialized && !reflectionFailed) {
         initializeReflection();
      }
   }

   private static void initializeReflection() {
      reflectionInitialized = true;

      try {
         pokemonEntityClass = Class.forName("com.cobblemon.mod.common.entity.pokemon.PokemonEntity");
         pokemonClass = Class.forName("com.cobblemon.mod.common.pokemon.Pokemon");
         speciesClass = Class.forName("com.cobblemon.mod.common.pokemon.Species");
         Class<?> pokemonSpeciesClass = Class.forName("com.cobblemon.mod.common.api.pokemon.PokemonSpecies");
         Field instanceField = pokemonSpeciesClass.getField("INSTANCE");
         pokemonSpeciesRegistry = instanceField.get(null);
         Minimons.LOGGER.debug("Minimons renderer reflection initialized successfully");
      } catch (Exception var2) {
         reflectionFailed = true;
         Minimons.LOGGER.error("Failed to initialize Cobblemon reflection: {}", var2.getMessage());
      }
   }

   public State createRenderState() {
      return new State();
   }

   public void extractRenderState(
      MinimonDisplayBlockEntity blockEntity, State state, float partialTick, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay crumbling
   ) {
      BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTick, cameraPos, crumbling);
      state.entityState = null;
      MinimonData data = blockEntity.getMinimonData();
      if (data != null && data.isValid()) {
         if (!reflectionFailed && pokemonEntityClass != null) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
               BlockPos pos = blockEntity.getBlockPos();
               double distSq = mc.player.distanceToSqr((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5);
               if (distSq > 2304.0) {
                  return;
               }
            }

            try {
               this.prepareState(blockEntity, data, partialTick, state);
            } catch (Throwable var12) {
               long nowLog = System.currentTimeMillis();
               if (nowLog - lastLogTime > 5000L) {
                  lastLogTime = nowLog;
                  Minimons.LOGGER.warn("Failed to render Minimon", var12);
               }
            }
         }
      }
   }

   public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
      if (state.entityState != null) {
         poseStack.pushPose();
         poseStack.translate(0.5, (double)state.yOffset, 0.5);
         poseStack.rotateDegrees(Axis.YP, 180.0F - state.rotation + state.facingRotation);
         poseStack.scale(state.scale, state.scale, state.scale);
         this.entityRenderDispatcher.submit(state.entityState, camera, 0.0, 0.0, 0.0, poseStack, collector);
         poseStack.popPose();
      }
   }

   public static class State extends BlockEntityRenderState {
      public EntityRenderState entityState;
      public float yOffset;
      public float facingRotation;
      public float rotation;
      public float scale;
   }

   private void prepareState(MinimonDisplayBlockEntity blockEntity, MinimonData data, float partialTick, State state) throws Exception {
      Level level = blockEntity.getLevel();
      if (level != null) {
         BlockPos pos = blockEntity.getBlockPos();
         String aspectsStr = data.getAspects() != null ? String.join(",", data.getAspects()) : "";
         String cacheKey = pos.toShortString()
            + "_"
            + data.getSpeciesId()
            + "_"
            + data.isShiny()
            + "_"
            + data.getFormName()
            + "_"
            + data.getGender()
            + "_"
            + aspectsStr;
         Entity pokemonEntity = (Entity)entityCache.get(cacheKey);
         String currentAnimName = blockEntity.getCurrentAnimation().getAnimationName();
         if (pokemonEntity == null) {
            long nowMs = System.currentTimeMillis();
            Long retryAt = failedUntil.get(cacheKey);
            if (retryAt != null && nowMs < retryAt) {
               return;
            }

            pokemonEntity = this.createPokemonEntity(level, data, blockEntity.getCurrentAnimation());
            if (pokemonEntity == null) {
               failedUntil.put(cacheKey, nowMs + 5000L);
               Minimons.LOGGER.warn("Failed to create Pokemon entity for: {} (retrying in 5s)", cacheKey);
               return;
            }

            failedUntil.remove(cacheKey);

            entityCache.put(cacheKey, pokemonEntity);
            this.lastAnimationMap.put(pos, currentAnimName);
            Minimons.LOGGER
               .debug(
                  "Created Pokemon entity for display at {}: {} (shiny={}, form={}, aspects=[{}])",
                  new Object[]{pos.toShortString(), data.getSpeciesId(), data.isShiny(), data.getFormName(), aspectsStr}
               );
         } else {
            String lastAnim = this.lastAnimationMap.get(pos);
            Long lastSerial = this.lastAnimationSerialMap.get(pos);
            long currentSerial = 0L;

            try {
               currentSerial = blockEntity.getAnimationSerial();
            } catch (Exception var23) {
            }

            boolean serialChanged = lastSerial == null || lastSerial != currentSerial;
            if (lastAnim == null || !lastAnim.equals(currentAnimName) || serialChanged) {
               PokemonAnimation currentAnimation = blockEntity.getCurrentAnimation();
               Boolean wasBattling = this.entityBattleStateMap.get(pos);
               boolean needsClearBattle = wasBattling != null && wasBattling && !currentAnimation.isBattleAnimation();
               if (needsClearBattle) {
                  this.setBattleState(pokemonEntity, false);
               }

               this.updateEntityPose(pokemonEntity, currentAnimation);
               this.lastAnimationMap.put(pos, currentAnimName);
               this.lastAnimationSerialMap.put(pos, currentSerial);
               this.entityBattleStateMap.put(pos, currentAnimation.isBattleAnimation());
            }
         }

         try {
            int currentGameTick = (int)(level.getGameTime() % 2147483647L);
            Integer lastGameTick = this.lastGameTickMap.get(pos);
            if (lastGameTick == null || currentGameTick != lastGameTick) {
               double savedX = pokemonEntity.getX();
               double savedY = pokemonEntity.getY();
               double savedZ = pokemonEntity.getZ();
               this.disablePoseRecalculation(pokemonEntity);
               pokemonEntity.tick();
               pokemonEntity.tickCount++;
               pokemonEntity.setPos(savedX, savedY, savedZ);
               this.lastGameTickMap.put(pos, currentGameTick);
            }
         } catch (Exception var25) {
         }

         try {
            PokemonAnimation currentAnimation = blockEntity.getCurrentAnimation();
            if (blockEntity.isAutoRepeat() && currentAnimation != null && currentAnimation.isNamedAnimation()) {
               long now = System.currentTimeMillis();
               Long last = this.lastNamedTriggerMap.get(pos);
               long interval = 1500L;

               try {
                  int ms = blockEntity.getAutoRepeatMs();
                  if (ms > 0) {
                     interval = (long)ms;
                  }
               } catch (Exception var22) {
               }

               if (last == null || now - last >= interval) {
                  try {
                     this.triggerNamedAnimation(pokemonEntity, currentAnimation.getPoseTypeName());
                     this.lastNamedTriggerMap.put(pos, now);
                  } catch (Exception var21) {
                  }
               }
            }
         } catch (Exception var24) {
         }

         float yOffset = 0.2F;
         Block block = blockEntity.getBlockState().getBlock();
         if (block == MinimonBlocks.DISPLAY_PEDESTAL) {
            yOffset = 1.0F;
         } else if (block == MinimonBlocks.DISPLAY) {
            yOffset = 0.125F;
         }

         if (blockEntity.isHideBlock()) {
            yOffset += -0.2F;
         }

         Direction facing = blockEntity.getBlockState().getValue(MinimonDisplayBlock.FACING);
         float facingRotation = switch (facing) {
            case NORTH -> 0.0F;
            case SOUTH -> 180.0F;
            case WEST -> 90.0F;
            case EAST -> -90.0F;
            default -> 0.0F;
         };
         state.yOffset = yOffset;
         state.facingRotation = facingRotation;
         state.rotation = blockEntity.getRotation();
         // Normalise by hitbox so every Pokemon fills ~FIT_SIZE blocks; slider (default 0.15) stays a relative multiplier.
         float natural = Math.max(Math.max(pokemonEntity.getBbHeight(), pokemonEntity.getBbWidth()), 0.1F);
         state.scale = data.getScale() / 0.15F * FIT_SIZE / natural;
         // Cobblemon bakes light from the entity position; sample the air above the block, not world origin
         pokemonEntity.snapTo(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
         EntityRenderState entityState = this.entityRenderDispatcher.extractEntity(pokemonEntity, partialTick);
         entityState.shadowRadius = 0.0F;
         entityState.shadowPieces.clear();
         entityState.nameTag = null;
         state.entityState = entityState;
      }
   }

   public static void resetShadowState() {
   }

   private Entity createPokemonEntity(Level level, MinimonData data, PokemonAnimation animation) {
        try {
            Object pokemon;
            block70: {
                Identifier speciesLoc;
                String speciesId = data.getSpeciesId();
                if (speciesId.contains(":")) {
                    String[] parts = speciesId.split(":");
                    speciesLoc = Identifier.fromNamespaceAndPath((String)parts[0], (String)parts[1]);
                } else {
                    speciesLoc = Identifier.fromNamespaceAndPath((String)"cobblemon", (String)speciesId);
                }
                Method getByIdentifier = pokemonSpeciesRegistry.getClass().getMethod("getByIdentifier", Identifier.class);
                Object species = getByIdentifier.invoke(pokemonSpeciesRegistry, speciesLoc);
                if (species == null) {
                    Minimons.LOGGER.warn("Species not found: {}", (Object)speciesId);
                    return null;
                }
                Constructor<?> pokemonConstructor = pokemonClass.getConstructor(new Class[0]);
                pokemon = pokemonConstructor.newInstance(new Object[0]);
                Method setSpecies = pokemonClass.getMethod("setSpecies", speciesClass);
                setSpecies.invoke(pokemon, species);
                String formName = data.getFormName();
                if (formName != null && !formName.isEmpty()) {
                    try {
                        Method getForm = species.getClass().getMethod("getForm", String.class);
                        Object form = getForm.invoke(species, formName);
                        if (form == null) break block70;
                        Class<?> formClass = form.getClass();
                        for (Method method : pokemonClass.getMethods()) {
                            if (!method.getName().equals("setForm") || method.getParameterCount() != 1 || !method.getParameterTypes()[0].isAssignableFrom(formClass)) continue;
                            method.invoke(pokemon, form);
                            Minimons.LOGGER.debug("Applied form: {}", (Object)formName);
                            break;
                        }
                    }
                    catch (NoSuchMethodException e) {
                        try {
                            Method getForms = species.getClass().getMethod("getForms", new Class[0]);
                            Object forms = getForms.invoke(species, new Object[0]);
                            if (!(forms instanceof Iterable)) break block70;
                            for (Object form : (Iterable)forms) {
                                Method getFormName = form.getClass().getMethod("getName", new Class[0]);
                                String string = getFormName.invoke(form, new Object[0]).toString();
                                if (!string.equalsIgnoreCase(formName)) continue;
                                for (Method m : pokemonClass.getMethods()) {
                                    if (!m.getName().equals("setForm") || m.getParameterCount() != 1 || !m.getParameterTypes()[0].isAssignableFrom(form.getClass())) continue;
                                    m.invoke(pokemon, form);
                                    Minimons.LOGGER.debug("Applied form (via iteration): {}", (Object)formName);
                                }
                            }
                        }
                        catch (Exception e2) {
                            Minimons.LOGGER.warn("Could not set form {}: {}", (Object)formName, (Object)e2.getMessage());
                        }
                    }
                }
            }
            try {
                Method setShiny = pokemonClass.getMethod("setShiny", Boolean.TYPE);
                setShiny.invoke(pokemon, data.isShiny());
            }
            catch (Exception e) {
                Minimons.LOGGER.warn("Could not set shiny: {}", (Object)e.getMessage());
            }
            String gender = data.getGender();
            if (gender != null && !gender.isEmpty() && !gender.equals("genderless")) {
                try {
                    Class<?> genderClass = Class.forName("com.cobblemon.mod.common.api.pokemon.Gender");
                    Object genderValue = null;
                    Object[] objArray = genderClass.getEnumConstants();
                    int form = objArray.length;
                    for (int getFormName = 0; getFormName < form; ++getFormName) {
                        Object obj = objArray[getFormName];
                        if (!obj.toString().equalsIgnoreCase(gender)) continue;
                        genderValue = obj;
                        break;
                    }
                    if (genderValue != null) {
                        Method method = pokemonClass.getMethod("setGender", genderClass);
                        method.invoke(pokemon, genderValue);
                    }
                }
                catch (Exception e) {
                    Minimons.LOGGER.warn("Could not set gender: {}", (Object)e.getMessage());
                }
            }
            try {
                Set<String> aspects = data.getAspects();
                if (aspects != null && !aspects.isEmpty()) {
                    try {
                        Method setForcedAspects = pokemonClass.getMethod("setForcedAspects", Set.class);
                        setForcedAspects.invoke(pokemon, aspects);
                        Minimons.LOGGER.debug("Set forced aspects on Pokemon before entity: {}", aspects);
                    }
                    catch (NoSuchMethodException e) {
                        Method method = pokemonClass.getMethod("setAspects", Set.class);
                        method.invoke(pokemon, aspects);
                    }
                }
                try {
                    Method updateAspects = pokemonClass.getMethod("updateAspects", new Class[0]);
                    updateAspects.invoke(pokemon, new Object[0]);
                }
                catch (NoSuchMethodException updateAspects) {}
            }
            catch (Exception e) {
                Minimons.LOGGER.warn("Could not set aspects: {}", (Object)e.getMessage());
            }
            Object entity = null;
            Object pokemonEntityType = null;
            try {
                Class<?> clazz = Class.forName("com.cobblemon.mod.common.CobblemonEntities");
                Field pokemonTypeField = clazz.getField("POKEMON");
                pokemonEntityType = pokemonTypeField.get(null);
            }
            catch (Exception exception) {
                Minimons.LOGGER.warn("Failed to get POKEMON entity type: {}", (Object)exception.getMessage());
                return null;
            }
            if (pokemonEntityType != null) {
                try {
                    for (Constructor<?> constructor : pokemonEntityClass.getConstructors()) {
                        Class<?>[] params = constructor.getParameterTypes();
                        if (params.length != 3 || !params[0].isAssignableFrom(level.getClass()) || !params[1].isAssignableFrom(pokemon.getClass())) continue;
                        entity = (Entity)constructor.newInstance(level, pokemon, pokemonEntityType);
                        ((Entity)entity).setId(-1 - (nextFakeId++ & 0xFFFFFF));
                        break;
                    }
                }
                catch (Exception exception) {
                    Minimons.LOGGER.warn("Failed to create PokemonEntity: {}", (Object)exception.getMessage());
                }
            }
            if (entity != null) {
                try {
                    block74: {
                        block73: {
                            Set<String> aspects;
                            Method method = entity.getClass().getMethod("getPokemon", new Class[0]);
                            Object entityPokemon = method.invoke(entity, new Object[0]);
                            if (entityPokemon != null) {
                                block72: {
                                    Set<String> aspects2 = data.getAspects();
                                    if (aspects2 != null && !aspects2.isEmpty()) {
                                        try {
                                            Method method2 = entityPokemon.getClass().getMethod("setForcedAspects", Set.class);
                                            method2.invoke(entityPokemon, aspects2);
                                            Minimons.LOGGER.debug("Set forced aspects on Pokemon: {}", aspects2);
                                        }
                                        catch (NoSuchMethodException noSuchMethodException) {
                                            try {
                                                Method setAspects = entityPokemon.getClass().getMethod("setAspects", Set.class);
                                                setAspects.invoke(entityPokemon, aspects2);
                                            }
                                            catch (Exception setAspects) {
                                                // empty catch block
                                            }
                                        }
                                    }
                                    try {
                                        Method method3 = entityPokemon.getClass().getMethod("setShiny", Boolean.TYPE);
                                        method3.invoke(entityPokemon, data.isShiny());
                                    }
                                    catch (Exception exception) {
                                        // empty catch block
                                    }
                                    String string = data.getFormName();
                                    if (!(string == null || string.isEmpty() || string.equalsIgnoreCase("normal") || string.equalsIgnoreCase("standard"))) {
                                        try {
                                            Method getForm;
                                            Object form;
                                            Method getSpeciesMethod = entityPokemon.getClass().getMethod("getSpecies", new Class[0]);
                                            Object entitySpecies = getSpeciesMethod.invoke(entityPokemon, new Object[0]);
                                            if (entitySpecies == null || (form = (getForm = entitySpecies.getClass().getMethod("getForm", String.class)).invoke(entitySpecies, string)) == null) break block72;
                                            for (Method m : entityPokemon.getClass().getMethods()) {
                                                if (!m.getName().equals("setForm") || m.getParameterCount() != 1) continue;
                                                m.invoke(entityPokemon, form);
                                                break;
                                            }
                                        }
                                        catch (Exception getSpeciesMethod) {
                                            // empty catch block
                                        }
                                    }
                                }
                                try {
                                    Method updateAspects = entityPokemon.getClass().getMethod("updateAspects", new Class[0]);
                                    updateAspects.invoke(entityPokemon, new Object[0]);
                                    Minimons.LOGGER.debug("Called updateAspects on Pokemon");
                                }
                                catch (NoSuchMethodException updateAspects) {
                                    // empty catch block
                                }
                                try {
                                    Method getAspects = entityPokemon.getClass().getMethod("getAspects", new Class[0]);
                                    Object finalAspects = getAspects.invoke(entityPokemon, new Object[0]);
                                    Minimons.LOGGER.debug("Final Pokemon aspects: {}", finalAspects);
                                }
                                catch (Exception getAspects) {
                                    // empty catch block
                                }
                            }
                            if ((aspects = data.getAspects()) != null && !aspects.isEmpty()) {
                                try {
                                    Class<?> clazz = Class.forName("com.cobblemon.mod.common.entity.pokemon.PokemonEntity$Companion");
                                    Field companionInstance = entity.getClass().getField("Companion");
                                    Object companion = companionInstance.get(null);
                                    Method getAspectsAccessor = clazz.getMethod("getASPECTS", new Class[0]);
                                    Object aspectsAccessor = getAspectsAccessor.invoke(companion, new Object[0]);
                                    if (aspectsAccessor == null) break block73;
                                    Object entityData = null;
                                    block50: for (Class<?> currentClass = entity.getClass(); currentClass != null && entityData == null; currentClass = currentClass.getSuperclass()) {
                                        Field[] fieldArray = currentClass.getDeclaredFields();
                                        int m = fieldArray.length;
                                        for (int i = 0; i < m; ++i) {
                                            Field f = fieldArray[i];
                                            String typeName = f.getType().getName();
                                            if (!typeName.contains("SynchedEntityData") && !typeName.contains("class_2945")) continue;
                                            f.setAccessible(true);
                                            entityData = f.get(entity);
                                            continue block50;
                                        }
                                    }
                                    if (entityData == null) break block73;
                                    for (Method m : entityData.getClass().getMethods()) {
                                        Class<?> param0Type;
                                        if (m.getParameterCount() != 2 || !(param0Type = m.getParameterTypes()[0]).isAssignableFrom(aspectsAccessor.getClass())) continue;
                                        m.invoke(entityData, aspectsAccessor, aspects);
                                        Minimons.LOGGER.debug("Set entity aspects via synced data: {}", aspects);
                                        break;
                                    }
                                }
                                catch (Exception exception) {
                                    Minimons.LOGGER.warn("Could not set entity aspects via synced data: {}", (Object)exception.getMessage());
                                }
                            }
                        }
                        try {
                            Class<?> clazz = Class.forName("com.cobblemon.mod.common.entity.PoseType");
                            Object poseType = null;
                            String poseTypeName = animation.getPoseTypeName();
                            for (Object enumConst : clazz.getEnumConstants()) {
                                if (!enumConst.toString().equalsIgnoreCase(poseTypeName)) continue;
                                poseType = enumConst;
                                break;
                            }
                            if (poseType == null) break block74;
                            try {
                                Method setEnablePoseTypeRecalculation = entity.getClass().getMethod("setEnablePoseTypeRecalculation", Boolean.TYPE);
                                setEnablePoseTypeRecalculation.invoke(entity, false);
                                Minimons.LOGGER.debug("Disabled pose type recalculation");
                            }
                            catch (Exception e) {
                                Minimons.LOGGER.warn("Could not disable pose recalculation: {}", (Object)e.getMessage());
                            }
                            try {
                                Class<?> companionClass = Class.forName("com.cobblemon.mod.common.entity.pokemon.PokemonEntity$Companion");
                                Field companionInstance = entity.getClass().getField("Companion");
                                Object companion = companionInstance.get(null);
                                Method getPoseTypeAccessor = companionClass.getMethod("getPOSE_TYPE", new Class[0]);
                                Object poseTypeAccessor = getPoseTypeAccessor.invoke(companion, new Object[0]);
                                if (poseTypeAccessor == null) break block74;
                                Object entityData = null;
                                block54: for (Class<?> currentClass = entity.getClass(); currentClass != null && entityData == null; currentClass = currentClass.getSuperclass()) {
                                    for (AccessibleObject accessibleObject : currentClass.getDeclaredFields()) {
                                        String typeName = ((Field)accessibleObject).getType().getName();
                                        if (!typeName.contains("SynchedEntityData") && !typeName.contains("class_2945")) continue;
                                        ((Field)accessibleObject).setAccessible(true);
                                        entityData = ((Field)accessibleObject).get(entity);
                                        continue block54;
                                    }
                                }
                                if (entityData == null) break block74;
                                for (AccessibleObject accessibleObject : entityData.getClass().getMethods()) {
                                    Class<?> param0Type;
                                    if (((Method)accessibleObject).getParameterCount() != 2 || !(param0Type = ((Method)accessibleObject).getParameterTypes()[0]).isAssignableFrom(poseTypeAccessor.getClass())) continue;
                                    ((Method)accessibleObject).invoke(entityData, poseTypeAccessor, poseType);
                                    Minimons.LOGGER.debug("Set pose type via synced data: {}", (Object)poseTypeName);
                                    break;
                                }
                            }
                            catch (Exception e) {
                                Minimons.LOGGER.warn("Could not set pose via EntityDataAccessor: {}", (Object)e.getMessage());
                            }
                        }
                        catch (Exception exception) {
                            Minimons.LOGGER.warn("Could not set animation pose: {}", (Object)exception.getMessage());
                        }
                    }
                    try {
                        Method method = entity.getClass().getMethod("refreshDimensions", new Class[0]);
                        method.invoke(entity, new Object[0]);
                    }
                    catch (Exception exception) {}
                }
                catch (Exception exception) {
                    Minimons.LOGGER.warn("Error updating entity aspects: {}", (Object)exception.getMessage());
                }
            }
            return (Entity)entity;
        }
        catch (Exception e) {
            Minimons.LOGGER.error("Failed to create Pokemon entity", e);
            return null;
        }
    }

   private void updateEntityPose(Entity entity, PokemonAnimation animation) {
      try {
         switch (animation.getAnimationType()) {
            case POSE:
               this.updatePoseType(entity, animation.getPoseTypeName(), false);
               break;
            case BATTLE:
               this.setBattleState(entity, true);
               this.updatePoseType(entity, animation.getPoseTypeName(), true);
               break;
            case NAMED:
               this.setBattleState(entity, true);
               this.triggerNamedAnimation(entity, animation.getPoseTypeName());
         }
      } catch (Exception var4) {
         Minimons.LOGGER.debug("Error updating entity pose/animation: {}", var4.getMessage());
      }
   }

   private void setBattleState(Entity entity, boolean battling) {
      try {
         for (Method m : entity.getClass().getMethods()) {
            String methodName = m.getName();
            if ((methodName.equals("setBattleId") || methodName.equals("setBattling")) && m.getParameterCount() == 1) {
               Class<?> paramType = m.getParameterTypes()[0];
               if (paramType.getName().contains("UUID") || paramType.getName().contains("Optional")) {
                  if (paramType.getName().contains("Optional")) {
                     Class<?> optionalClass = Class.forName("java.util.Optional");
                     Object optValue = battling
                        ? optionalClass.getMethod("of", Object.class).invoke(null, UUID.randomUUID())
                        : optionalClass.getMethod("empty").invoke(null);
                     m.invoke(entity, optValue);
                  } else {
                     Object uuid = battling ? UUID.randomUUID() : null;
                     m.invoke(entity, uuid);
                  }

                  Minimons.LOGGER.debug("Set entity battle ID via method to: {}", battling);
                  return;
               }
            }
         }

         for (Field f : entity.getClass().getDeclaredFields()) {
            String name = f.getName().toLowerCase();
            if (name.equals("battleid") || name.contains("battle") && name.contains("id")) {
               f.setAccessible(true);
               String typeName = f.getType().getName();
               if (typeName.contains("Optional")) {
                  Class<?> optionalClass = Class.forName("java.util.Optional");
                  Object optValue = battling
                     ? optionalClass.getMethod("of", Object.class).invoke(null, UUID.randomUUID())
                     : optionalClass.getMethod("empty").invoke(null);
                  f.set(entity, optValue);
                  Minimons.LOGGER.debug("Set entity battleId field to: {}", battling);
                  return;
               }

               if (typeName.contains("UUID")) {
                  Object uuid = battling ? UUID.randomUUID() : null;
                  f.set(entity, uuid);
                  Minimons.LOGGER.debug("Set entity battleId field to: {}", battling);
                  return;
               }
            }
         }

         for (Class<?> currentClass = entity.getClass().getSuperclass();
            currentClass != null && currentClass != Object.class;
            currentClass = currentClass.getSuperclass()
         ) {
            for (Field fx : currentClass.getDeclaredFields()) {
               String name = fx.getName().toLowerCase();
               if (name.equals("battleid") || name.contains("battle") && name.contains("id")) {
                  fx.setAccessible(true);
                  String typeNamex = fx.getType().getName();
                  if (typeNamex.contains("Optional")) {
                     Class<?> optionalClass = Class.forName("java.util.Optional");
                     Object optValue = battling
                        ? optionalClass.getMethod("of", Object.class).invoke(null, UUID.randomUUID())
                        : optionalClass.getMethod("empty").invoke(null);
                     fx.set(entity, optValue);
                     Minimons.LOGGER.debug("Set entity battleId field (superclass) to: {}", battling);
                     return;
                  }

                  if (typeNamex.contains("UUID")) {
                     Object uuid = battling ? UUID.randomUUID() : null;
                     fx.set(entity, uuid);
                     Minimons.LOGGER.debug("Set entity battleId field (superclass) to: {}", battling);
                     return;
                  }
               }
            }
         }

         Method getDelegateMethod = null;

         for (Method mx : entity.getClass().getMethods()) {
            if (mx.getName().equals("getDelegate") && mx.getParameterCount() == 0) {
               getDelegateMethod = mx;
               break;
            }
         }

         if (getDelegateMethod != null) {
            Object delegate = getDelegateMethod.invoke(entity);
            if (delegate != null) {
               for (Method mxx : delegate.getClass().getMethods()) {
                  if ((mxx.getName().contains("setBattleId") || mxx.getName().contains("setBattling")) && mxx.getParameterCount() == 1) {
                     Class<?> paramType = mxx.getParameterTypes()[0];
                     if (paramType == boolean.class) {
                        mxx.invoke(delegate, battling);
                        Minimons.LOGGER.debug("Set delegate battle state to: {}", battling);
                        return;
                     }

                     if (paramType.getName().contains("UUID")) {
                        Object uuid = battling ? UUID.randomUUID() : null;
                        mxx.invoke(delegate, uuid);
                        Minimons.LOGGER.debug("Set delegate battle ID to: {}", uuid);
                        return;
                     }
                  }
               }
            }
         }

         Minimons.LOGGER.debug("Could not set battle state - particles may not show for this Pokemon");
      } catch (Exception var12) {
         Minimons.LOGGER.debug("Error setting battle state: {}", var12.getMessage());
      }
   }

   private void triggerNamedAnimation(Entity entity, String animationName) {
      try {
         Method getDelegateMethod = null;

         for (Method m : entity.getClass().getMethods()) {
            if (m.getName().equals("getDelegate") && m.getParameterCount() == 0) {
               getDelegateMethod = m;
               break;
            }
         }

         if (getDelegateMethod == null) {
            Minimons.LOGGER.debug("No getDelegate method found on entity");
            return;
         }

         Object delegate = getDelegateMethod.invoke(entity);
         if (delegate == null) {
            Minimons.LOGGER.debug("Delegate is null");
            return;
         }

         if (!hasLoggedAnimationMethods) {
            hasLoggedAnimationMethods = true;
            Minimons.LOGGER.debug("[MinimonDisplay] Delegate class: {}", delegate.getClass().getName());

            for (Method mx : delegate.getClass().getMethods()) {
               String methodName = mx.getName();
               if (methodName.contains("Animation")
                  || methodName.contains("animation")
                  || methodName.contains("State")
                  || methodName.contains("state")
                  || methodName.contains("Model")
                  || methodName.contains("model")
                  || methodName.contains("Current")
                  || methodName.contains("current")) {
                  StringBuilder params = new StringBuilder();

                  for (Class<?> p : mx.getParameterTypes()) {
                     if (params.length() > 0) {
                        params.append(", ");
                     }

                     params.append(p.getSimpleName());
                  }

                  Minimons.LOGGER.debug("[MinimonDisplay] Method: {}({}) -> {}", new Object[]{mx.getName(), params, mx.getReturnType().getSimpleName()});
               }
            }
         }

         Object currentModel = null;

         try {
            Method getCurrentModelMethod = delegate.getClass().getMethod("getCurrentModel");
            currentModel = getCurrentModelMethod.invoke(delegate);
         } catch (NoSuchMethodException var16) {
         }

         for (Method mxx : delegate.getClass().getMethods()) {
            if (mxx.getName().equals("addFirstAnimation") && mxx.getParameterCount() == 1) {
               try {
                  Set<String> animSet = new HashSet<>();
                  animSet.add(animationName);
                  mxx.invoke(delegate, animSet);
                  Minimons.LOGGER
                     .debug(
                        "[MinimonDisplay] Triggered animation '{}' via addFirstAnimation(Set) (model={})",
                        animationName,
                        currentModel != null ? currentModel.getClass().getSimpleName() : "null"
                     );
                  return;
               } catch (Exception var17) {
               }
            }
         }

         for (Method mxxx : delegate.getClass().getMethods()) {
            String name = mxxx.getName().toLowerCase();
            if ((
                  name.contains("addfirstanimation")
                     || name.contains("addanimation")
                     || name.contains("playanimation")
                     || name.contains("triggeranimation")
                     || name.contains("animation")
               )
               && mxxx.getParameterCount() == 1) {
               Class<?> ptype = mxxx.getParameterTypes()[0];

               try {
                  if (ptype.isAssignableFrom(Set.class)) {
                     Set<String> animSet = new HashSet<>();
                     animSet.add(animationName);
                     mxxx.invoke(delegate, animSet);
                     Minimons.LOGGER.debug("[MinimonDisplay] Triggered animation '{}' via {}(Set)", animationName, mxxx.getName());
                     return;
                  }

                  if (ptype.isAssignableFrom(String.class)) {
                     mxxx.invoke(delegate, animationName);
                     Minimons.LOGGER.debug("[MinimonDisplay] Triggered animation '{}' via {}(String)", animationName, mxxx.getName());
                     return;
                  }
               } catch (Exception var15) {
               }
            }
         }

         for (Method mxxxx : delegate.getClass().getMethods()) {
            String name = mxxxx.getName().toLowerCase();
            if ((name.equals("setcurrentanimation") || name.equals("setanimation") || name.equals("setcurrentstate"))
               && mxxxx.getParameterCount() == 1
               && mxxxx.getParameterTypes()[0].isAssignableFrom(String.class)) {
               try {
                  mxxxx.invoke(delegate, animationName);
                  Minimons.LOGGER.debug("[MinimonDisplay] Triggered animation '{}' via {}(String)", animationName, mxxxx.getName());
                  return;
               } catch (Exception var18) {
               }
            }
         }

         Minimons.LOGGER.warn("[MinimonDisplay] Could not trigger animation '{}' on delegate (no suitable method found)", animationName);
      } catch (Exception var19) {
         Minimons.LOGGER.warn("Error triggering named animation '{}': {}", animationName, var19.getMessage());
         var19.printStackTrace();
      }
   }

    private void updatePoseType(Entity entity, String poseTypeName, boolean isBattleContext) {
        block10: {
            try {
                Class<?> poseTypeClass = Class.forName("com.cobblemon.mod.common.entity.PoseType");
                Object poseType = null;
                for (Object enumConst : poseTypeClass.getEnumConstants()) {
                    if (!enumConst.toString().equalsIgnoreCase(poseTypeName)) continue;
                    poseType = enumConst;
                    break;
                }
                if (poseType == null) break block10;
                try {
                    Method setEnablePoseTypeRecalculation = entity.getClass().getMethod("setEnablePoseTypeRecalculation", Boolean.TYPE);
                    setEnablePoseTypeRecalculation.invoke((Object)entity, false);
                }
                catch (Exception setEnablePoseTypeRecalculation) {
                    // empty catch block
                }
                try {
                    Class<?> companionClass = Class.forName("com.cobblemon.mod.common.entity.pokemon.PokemonEntity$Companion");
                    Field companionInstance = entity.getClass().getField("Companion");
                    Object companion = companionInstance.get(null);
                    Method getPoseTypeAccessor = companionClass.getMethod("getPOSE_TYPE", new Class[0]);
                    Object poseTypeAccessor = getPoseTypeAccessor.invoke(companion, new Object[0]);
                    if (poseTypeAccessor == null) break block10;
                    Object entityData = null;
                    block7: for (Class<?> currentClass = entity.getClass(); currentClass != null && entityData == null; currentClass = currentClass.getSuperclass()) {
                        for (AccessibleObject accessibleObject : currentClass.getDeclaredFields()) {
                            String typeName = ((Field)accessibleObject).getType().getName();
                            if (!typeName.contains("SynchedEntityData") && !typeName.contains("class_2945")) continue;
                            ((Field)accessibleObject).setAccessible(true);
                            entityData = ((Field)accessibleObject).get(entity);
                            continue block7;
                        }
                    }
                    if (entityData == null) break block10;
                    for (AccessibleObject accessibleObject : entityData.getClass().getMethods()) {
                        Class<?> param0Type;
                        if (((Method)accessibleObject).getParameterCount() != 2 || !(param0Type = ((Method)accessibleObject).getParameterTypes()[0]).isAssignableFrom(poseTypeAccessor.getClass())) continue;
                        ((Method)accessibleObject).invoke(entityData, poseTypeAccessor, poseType);
                        Minimons.LOGGER.debug("Updated pose to: {} (battle context: {})", (Object)poseTypeName, (Object)isBattleContext);
                        break;
                    }
                }
                catch (Exception e) {
                    Minimons.LOGGER.debug("Could not update pose: {}", (Object)e.getMessage());
                }
            }
            catch (Exception e) {
                Minimons.LOGGER.debug("Error updating entity pose: {}", (Object)e.getMessage());
            }
        }
    }

   private void disablePoseRecalculation(Entity entity) {
      if (!poseMethodCached) {
         poseMethodCached = true;

         try {
            setEnablePoseTypeRecalculationMethod = entity.getClass().getMethod("setEnablePoseTypeRecalculation", boolean.class);
         } catch (Exception var4) {
         }
      }

      if (setEnablePoseTypeRecalculationMethod != null) {
         try {
            setEnablePoseTypeRecalculationMethod.invoke(entity, false);
         } catch (Exception var3) {
         }
      }
   }

   public static void clearCache() {
      entityCache.clear();
   }

   public static void clearCacheForPosition(BlockPos pos) {
      String posPrefix = pos.toShortString() + "_";
      entityCache.entrySet().removeIf(entry -> entry.getKey().startsWith(posPrefix));
      Minimons.LOGGER.debug("Cleared entity cache for position: {}", pos.toShortString());
   }

   public boolean shouldRenderOffScreen() {
      return true;
   }

   public int getViewDistance() {
      return 48;
   }
}
