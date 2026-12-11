package com.minimons.client.screen;

import com.minimons.Minimons;
import com.minimons.block.MinimonDisplayBlock;
import com.minimons.block.entity.MinimonDisplayBlockEntity;
import com.minimons.block.entity.PokemonAnimation;
import com.minimons.client.network.MinimonClientNetworking;
import com.minimons.data.MinimonData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

@Environment(EnvType.CLIENT)
public class MinimonDisplayScreen extends Screen {
   private static final int PANEL_BG = color(25, 22, 22, 255);
   private static final int HEADER_BG = color(35, 28, 28, 255);
   private static final int SECTION_BG = color(30, 25, 25, 255);
   private static final int BORDER_COLOR = color(60, 35, 35, 255);
   private static final int BORDER_HIGHLIGHT = color(90, 50, 50, 255);
   private static final int ACCENT_COLOR = color(200, 60, 60, 255);
   private static final int ACCENT_SECONDARY = color(255, 180, 80, 255);
   private static final int TEXT_PRIMARY = color(240, 235, 235, 255);
   private static final int TEXT_SECONDARY = color(180, 160, 160, 255);
   private static final int TEXT_DIM = color(140, 120, 120, 255);
   private static final int PREVIEW_BG = color(18, 15, 15, 255);
   private final MinimonDisplayBlockEntity blockEntity;
   private final BlockPos blockPos;
   private PokemonAnimation selectedAnimation;
   private float currentScale;
   private boolean autoRotate;
   private EditBox autoRepeatMsBox;
   private Entity previewEntity;
   private float previewRotation = 0.0F;
   private float facingRotation = 0.0F;
   private boolean previewDragging = false;
   private double lastMouseX;
   private long lastPreviewTickTime = 0L;
   private static final long PREVIEW_TICK_INTERVAL_MS = 50L;
   private long lastNamedAnimationTime = 0L;
   private static final long NAMED_ANIMATION_REPEAT_MS = 1500L;
   private static final float MIN_SCALE = 0.05F;
   private static final float MAX_SCALE = 2.0F;
   private static final float SCALE_STEP = 0.05F;
   private static final int PANEL_WIDTH = 400;
   private static final int PANEL_HEIGHT = 275;
   private static final int CONTROLS_WIDTH = 245;
   private static final int PREVIEW_WIDTH = 135;
   private int panelX;
   private int panelY;
   private Button scaleLabelButton;
   private Button autoRotateButton;
   private static Class<?> pokemonEntityClass = null;
   private static Class<?> pokemonClass = null;
   private static Class<?> speciesClass = null;
   private static Object pokemonSpeciesRegistry = null;
   private static boolean reflectionInitialized = false;
   private boolean previewInBattleState = false;
   private long screenOpenTime = 0L;
   private static final long TOOLTIP_DELAY_MS = 300L;

   private static int color(int r, int g, int b, int a) {
      return a << 24 | r << 16 | g << 8 | b;
   }

   public MinimonDisplayScreen(MinimonDisplayBlockEntity blockEntity) {
      super(Component.translatable("screen.minimons.display"));
      this.blockEntity = blockEntity;
      this.blockPos = blockEntity.getBlockPos();
      this.selectedAnimation = blockEntity.getCurrentAnimation();
      this.currentScale = blockEntity.getScale();
      this.autoRotate = blockEntity.isAutoRotating();
      this.previewRotation = blockEntity.getRotation();
      Direction facing = (Direction)blockEntity.getBlockState().getValue(MinimonDisplayBlock.FACING);

      this.facingRotation = switch (facing) {
         case NORTH -> 0.0F;
         case SOUTH -> 180.0F;
         case WEST -> 90.0F;
         case EAST -> -90.0F;
         default -> 0.0F;
      };
      initializeReflection();
      this.createPreviewEntity();
   }

   private static void initializeReflection() {
      if (!reflectionInitialized) {
         reflectionInitialized = true;

         try {
            pokemonEntityClass = Class.forName("com.cobblemon.mod.common.entity.pokemon.PokemonEntity");
            pokemonClass = Class.forName("com.cobblemon.mod.common.pokemon.Pokemon");
            speciesClass = Class.forName("com.cobblemon.mod.common.pokemon.Species");
            Class<?> pokemonSpeciesClass = Class.forName("com.cobblemon.mod.common.api.pokemon.PokemonSpecies");
            Field instanceField = pokemonSpeciesClass.getField("INSTANCE");
            pokemonSpeciesRegistry = instanceField.get(null);
         } catch (Exception var2) {
            Minimons.LOGGER.error("Failed to initialize reflection for preview: {}", var2.getMessage());
         }
      }
   }

   private void createPreviewEntity() {
      MinimonData data = this.blockEntity.getMinimonData();
      if (data != null && data.isValid() && pokemonEntityClass != null) {
         Level level = Minecraft.getInstance().level;
         if (level != null) {
            try {
               String speciesId = data.getSpeciesId();
               Identifier speciesLoc;
               if (speciesId.contains(":")) {
                  String[] parts = speciesId.split(":");
                  speciesLoc = Identifier.fromNamespaceAndPath(parts[0], parts[1]);
               } else {
                  speciesLoc = Identifier.fromNamespaceAndPath("cobblemon", speciesId);
               }

               Method getByIdentifier = pokemonSpeciesRegistry.getClass().getMethod("getByIdentifier", Identifier.class);
               Object species = getByIdentifier.invoke(pokemonSpeciesRegistry, speciesLoc);
               if (species == null) {
                  return;
               }

               Constructor<?> pokemonConstructor = pokemonClass.getConstructor();
               Object pokemon = pokemonConstructor.newInstance();
               Method setSpecies = pokemonClass.getMethod("setSpecies", speciesClass);
               setSpecies.invoke(pokemon, species);
               if (data.isShiny()) {
                  try {
                     Method setShiny = pokemonClass.getMethod("setShiny", boolean.class);
                     setShiny.invoke(pokemon, true);
                  } catch (Exception var27) {
                  }
               }

               String formName = data.getFormName();
               if (formName != null && !formName.isEmpty()) {
                  try {
                     Method getForm = species.getClass().getMethod("getForm", String.class);
                     Object form = getForm.invoke(species, formName);
                     if (form != null) {
                        for (Method m : pokemonClass.getMethods()) {
                           if (m.getName().equals("setForm") && m.getParameterCount() == 1 && m.getParameterTypes()[0].isAssignableFrom(form.getClass())) {
                              m.invoke(pokemon, form);
                              break;
                           }
                        }
                     }
                  } catch (Exception var29) {
                  }
               }

               Set<String> aspects = data.getAspects();
               if (aspects != null && !aspects.isEmpty()) {
                  try {
                     Method setForcedAspects = pokemonClass.getMethod("setForcedAspects", Set.class);
                     setForcedAspects.invoke(pokemon, aspects);
                  } catch (NoSuchMethodException var26) {
                     try {
                        Method setAspects = pokemonClass.getMethod("setAspects", Set.class);
                        setAspects.invoke(pokemon, aspects);
                     } catch (Exception var25) {
                     }
                  }
               }

               Object pokemonEntityType = null;

               try {
                  Class<?> cobblemonEntitiesClass = Class.forName("com.cobblemon.mod.common.CobblemonEntities");
                  Field pokemonTypeField = cobblemonEntitiesClass.getField("POKEMON");
                  pokemonEntityType = pokemonTypeField.get(null);
               } catch (Exception var24) {
                  return;
               }

               if (pokemonEntityType != null) {
                  for (Constructor<?> c : pokemonEntityClass.getConstructors()) {
                     Class<?>[] params = c.getParameterTypes();
                     if (params.length == 3 && params[0].isAssignableFrom(level.getClass()) && params[1].isAssignableFrom(pokemon.getClass())) {
                        this.previewEntity = (Entity)c.newInstance(level, pokemon, pokemonEntityType);
                        this.previewEntity.setId(-0x7FFFFFF0);
                        break;
                     }
                  }
               }

               if (this.previewEntity == null) {
                  return;
               }

               this.previewEntity.setPos(0.0, 0.0, 0.0);
               if (aspects != null && !aspects.isEmpty()) {
                  try {
                     Class<?> companionClass = Class.forName("com.cobblemon.mod.common.entity.pokemon.PokemonEntity$Companion");
                     Field companionInstance = this.previewEntity.getClass().getField("Companion");
                     Object companion = companionInstance.get(null);
                     Method getAspectsAccessor = companionClass.getMethod("getASPECTS");
                     Object aspectsAccessor = getAspectsAccessor.invoke(companion);
                     if (aspectsAccessor != null) {
                        Object entityData = this.findEntityData(this.previewEntity);
                        if (entityData != null) {
                           for (Method mx : entityData.getClass().getMethods()) {
                              if (mx.getParameterCount() == 2) {
                                 Class<?> param0Type = mx.getParameterTypes()[0];
                                 if (param0Type.isAssignableFrom(aspectsAccessor.getClass())) {
                                    mx.invoke(entityData, aspectsAccessor, aspects);
                                    break;
                                 }
                              }
                           }
                        }
                     }
                  } catch (Exception var28) {
                  }
               }

               this.updatePreviewPose();
            } catch (Exception var30) {
               Minimons.LOGGER.error("Failed to create preview entity: {}", var30.getMessage());
            }
         }
      }
   }

   private Object findEntityData(Entity entity) {
      for (Class<?> currentClass = entity.getClass(); currentClass != null; currentClass = currentClass.getSuperclass()) {
         for (Field f : currentClass.getDeclaredFields()) {
            String typeName = f.getType().getName();
            if (typeName.contains("SynchedEntityData") || typeName.contains("class_2945")) {
               f.setAccessible(true);

               try {
                  return f.get(entity);
               } catch (Exception var9) {
               }
            }
         }
      }

      return null;
   }

   private void updatePreviewPose() {
      if (this.previewEntity != null) {
         try {
            switch (this.selectedAnimation.getAnimationType()) {
               case POSE:
                  if (this.previewInBattleState) {
                     this.setPreviewBattleState(false);
                     this.previewInBattleState = false;
                  }

                  this.updatePreviewPoseType(this.selectedAnimation.getPoseTypeName());
                  break;
               case BATTLE:
                  this.setPreviewBattleState(true);
                  this.previewInBattleState = true;
                  this.updatePreviewPoseType(this.selectedAnimation.getPoseTypeName());
                  break;
               case NAMED:
                  this.triggerPreviewNamedAnimation(this.selectedAnimation.getPoseTypeName());
            }
         } catch (Exception var2) {
         }
      }
   }

   private void setPreviewBattleState(boolean battling) {
      try {
         for (Method m : this.previewEntity.getClass().getMethods()) {
            String name = m.getName();
            if ((name.equals("setBattleId") || name.equals("setBattling")) && m.getParameterCount() == 1) {
               Class<?> paramType = m.getParameterTypes()[0];
               if (paramType == boolean.class) {
                  m.invoke(this.previewEntity, battling);
                  return;
               }

               if (paramType.getName().contains("UUID") || paramType.getName().contains("Optional")) {
                  if (paramType.getName().contains("Optional")) {
                     Class<?> optionalClass = Class.forName("java.util.Optional");
                     Object optValue = battling
                        ? optionalClass.getMethod("of", Object.class).invoke(null, UUID.randomUUID())
                        : optionalClass.getMethod("empty").invoke(null);
                     m.invoke(this.previewEntity, optValue);
                     return;
                  }

                  Object uuid = battling ? UUID.randomUUID() : null;
                  m.invoke(this.previewEntity, uuid);
                  return;
               }
            }
         }
      } catch (Exception var10) {
      }
   }

   private void triggerPreviewNamedAnimation(String animationName) {
      try {
         Method getDelegateMethod = null;

         for (Method m : this.previewEntity.getClass().getMethods()) {
            if (m.getName().equals("getDelegate") && m.getParameterCount() == 0) {
               getDelegateMethod = m;
               break;
            }
         }

         if (getDelegateMethod == null) {
            return;
         }

         Object delegate = getDelegateMethod.invoke(this.previewEntity);
         if (delegate == null) {
            return;
         }

         for (Method mx : delegate.getClass().getMethods()) {
            if (mx.getName().equals("addFirstAnimation") && mx.getParameterCount() == 1) {
               Set<String> animSet = new HashSet<>();
               animSet.add(animationName);
               mx.invoke(delegate, animSet);
               return;
            }
         }
      } catch (Exception var9) {
      }
   }

    private void updatePreviewPoseType(String poseTypeName) {
        block6: {
            try {
                Object entityData;
                try {
                    Method setEnablePoseTypeRecalculation = this.previewEntity.getClass().getMethod("setEnablePoseTypeRecalculation", Boolean.TYPE);
                    setEnablePoseTypeRecalculation.invoke((Object)this.previewEntity, false);
                }
                catch (Exception setEnablePoseTypeRecalculation) {
                    // empty catch block
                }
                Class<?> poseTypeClass = Class.forName("com.cobblemon.mod.common.entity.PoseType");
                Object poseType = null;
                for (Object enumConst : poseTypeClass.getEnumConstants()) {
                    if (!enumConst.toString().equalsIgnoreCase(poseTypeName)) continue;
                    poseType = enumConst;
                    break;
                }
                if (poseType == null) break block6;
                Class<?> companionClass = Class.forName("com.cobblemon.mod.common.entity.pokemon.PokemonEntity$Companion");
                Field companionInstance = this.previewEntity.getClass().getField("Companion");
                Object companion = companionInstance.get(null);
                Method getPoseTypeAccessor = companionClass.getMethod("getPOSE_TYPE", new Class[0]);
                Object poseTypeAccessor = getPoseTypeAccessor.invoke(companion, new Object[0]);
                if (poseTypeAccessor == null || (entityData = this.findEntityData(this.previewEntity)) == null) break block6;
                for (Method m : entityData.getClass().getMethods()) {
                    Class<?> param0Type;
                    if (m.getParameterCount() != 2 || !(param0Type = m.getParameterTypes()[0]).isAssignableFrom(poseTypeAccessor.getClass())) continue;
                    m.invoke(entityData, poseTypeAccessor, poseType);
                    break;
                }
            }
            catch (Exception exception) {
                // empty catch block
            }
        }
    }


   protected void init() {
      super.init();
      this.panelX = (this.width - 400) / 2;
      this.panelY = (this.height - 275) / 2;
      int contentX = this.panelX + 12;
      int y = this.panelY + 40;
      int btnWidth = 76;
      int btnHeight = 16;
      int padding = 3;
      int columns = 3;
      PokemonAnimation[] animations = PokemonAnimation.values();

      for (int i = 0; i < animations.length; i++) {
         PokemonAnimation anim = animations[i];
         int col = i % columns;
         int row = i / columns;
         int bx = contentX + col * (btnWidth + padding);
         int by = y + row * (btnHeight + padding);
         MinimonsStyledButton button = new MinimonsStyledButton(
            bx, by, btnWidth, btnHeight, Component.translatable(anim.getDisplayName()), btn -> this.selectAnimation(anim)
         );
         button.setTooltip(Tooltip.create(Component.translatable(anim.getDescription())));
         this.addRenderableWidget(button);
      }

      int animRows = (animations.length + columns - 1) / columns;
      int controlsY = y + animRows * (btnHeight + padding) + 8;
      int halfWidth = 115;
      this.autoRotateButton = new MinimonsStyledButton(
         contentX,
         controlsY,
         halfWidth,
         16,
         Component.translatable(
            "gui.cobblemon_minimons.auto_rotate",
            new Object[]{Component.translatable(this.autoRotate ? "gui.cobblemon_minimons.on" : "gui.cobblemon_minimons.off")}
         ),
         btn -> {
            this.autoRotate = !this.autoRotate;
            MinimonClientNetworking.sendAutoRotatePacket(this.blockPos, this.autoRotate, this.blockEntity.getRotation());
            btn.setMessage(
               Component.translatable(
                  "gui.cobblemon_minimons.auto_rotate",
                  new Object[]{Component.translatable(this.autoRotate ? "gui.cobblemon_minimons.on" : "gui.cobblemon_minimons.off")}
               )
            );
         }
      );
      this.autoRotateButton.setTooltip(Tooltip.create(Component.translatable("gui.cobblemon_minimons.auto_rotate.tooltip")));
      this.addRenderableWidget(this.autoRotateButton);
      MinimonsStyledButton hideBlockButton = new MinimonsStyledButton(
         contentX + halfWidth + 4,
         controlsY,
         halfWidth,
         16,
         Component.translatable(
            this.blockEntity.isHideBlock() ? "screen.cobblemon_minimons.button.hide_block_on" : "screen.cobblemon_minimons.button.hide_block_off"
         ),
         btn -> {
            boolean newHide = !this.blockEntity.isHideBlock();
            MinimonClientNetworking.sendHideBlockPacket(this.blockPos, newHide);
            btn.setMessage(
               Component.translatable(newHide ? "screen.cobblemon_minimons.button.hide_block_on" : "screen.cobblemon_minimons.button.hide_block_off")
            );
         }
      );
      hideBlockButton.setTooltip(Tooltip.create(Component.translatable("tooltip.cobblemon_minimons.hide_block")));
      this.addRenderableWidget(hideBlockButton);
      controlsY += 20;
      MinimonsStyledButton autoRepeatButton = new MinimonsStyledButton(
         contentX,
         controlsY,
         78,
         16,
         Component.translatable(this.blockEntity.isAutoRepeat() ? "screen.cobblemon_minimons.button.repeat_on" : "screen.cobblemon_minimons.button.repeat_off"),
         btn -> {
            boolean newRepeat = !this.blockEntity.isAutoRepeat();

            try {
               this.blockEntity.setAutoRepeat(newRepeat);
            } catch (Exception var4x) {
            }

            MinimonClientNetworking.sendAutoRepeatPacket(this.blockPos, newRepeat);
            btn.setMessage(Component.translatable(newRepeat ? "screen.cobblemon_minimons.button.repeat_on" : "screen.cobblemon_minimons.button.repeat_off"));
         }
      );
      autoRepeatButton.setTooltip(Tooltip.create(Component.translatable("tooltip.cobblemon_minimons.auto_repeat")));
      this.addRenderableWidget(autoRepeatButton);
      this.autoRepeatMsBox = new EditBox(this.font, contentX + 82, controlsY, 55, 16, Component.literal("ms"));

      try {
         this.autoRepeatMsBox.setValue(Integer.toString(this.blockEntity.getAutoRepeatMs()));
      } catch (Exception var21) {
         this.autoRepeatMsBox.setValue("3500");
      }

      this.addRenderableWidget(this.autoRepeatMsBox);
      MinimonsStyledButton applyMsButton = new MinimonsStyledButton(
         contentX + 141, controlsY, 32, 16, Component.translatable("screen.cobblemon_minimons.button.set"), btn -> {
            try {
               int ms = Integer.parseInt(this.autoRepeatMsBox.getValue().trim());
               ms = Math.max(100, Math.min(20000, ms));

               try {
                  this.blockEntity.setAutoRepeatMs(ms);
               } catch (Exception var4x) {
               }

               MinimonClientNetworking.sendAutoRepeatMsPacket(this.blockPos, ms);
            } catch (NumberFormatException var5x) {
            }
         }
      );
      applyMsButton.setTooltip(Tooltip.create(Component.translatable("tooltip.cobblemon_minimons.apply_interval")));
      this.addRenderableWidget(applyMsButton);
      controlsY += 20;
      MinimonsStyledButton minusButton = new MinimonsStyledButton(
         contentX, controlsY, 30, 16, Component.translatable("screen.cobblemon_minimons.button.minus"), btn -> this.adjustScale(-0.05F)
      );
      minusButton.setTooltip(Tooltip.create(Component.translatable("tooltip.cobblemon_minimons.decrease_size")));
      this.addRenderableWidget(minusButton);
      this.scaleLabelButton = new MinimonsStyledButton(contentX + 34, controlsY, 130, 16, Component.literal(this.getScaleDisplayText()), btn -> {
      });
      this.addRenderableWidget(this.scaleLabelButton);
      MinimonsStyledButton plusButton = new MinimonsStyledButton(
         contentX + 168, controlsY, 30, 16, Component.translatable("screen.cobblemon_minimons.button.plus"), btn -> this.adjustScale(0.05F)
      );
      plusButton.setTooltip(Tooltip.create(Component.translatable("tooltip.cobblemon_minimons.increase_size")));
      this.addRenderableWidget(plusButton);
      controlsY += 24;
      if (this.blockEntity.getBlockState().getBlock() instanceof MinimonDisplayBlock displayBlock && displayBlock.isDyeable()) {
         MinimonsStyledButton clearColorButton = new MinimonsStyledButton(
            contentX,
            controlsY,
            halfWidth,
            16,
            Component.translatable("screen.cobblemon_minimons.button.clear_color"),
            btn -> MinimonClientNetworking.sendClearColorPacket(this.blockPos)
         );
         clearColorButton.setTooltip(Tooltip.create(Component.translatable("tooltip.cobblemon_minimons.remove_dye")));
         this.addRenderableWidget(clearColorButton);
      }

      MinimonsStyledButton clearModelButton = new MinimonsStyledButton(
         contentX + halfWidth + 4, controlsY, halfWidth, 16, Component.translatable("screen.cobblemon_minimons.button.clear_model"), btn -> {
            MinimonClientNetworking.sendClearModelPacket(this.blockPos);
            this.onClose();
         }
      );
      clearModelButton.setTooltip(Tooltip.create(Component.translatable("tooltip.cobblemon_minimons.clear_model")));
      this.addRenderableWidget(clearModelButton);
      int doneY = this.panelY + 275 - 28;
      MinimonsStyledButton doneButton = new MinimonsStyledButton(
         contentX, doneY, 237, 20, Component.translatable("screen.cobblemon_minimons.button.done"), btn -> this.onClose()
      );
      this.addRenderableWidget(doneButton);
   }

   private String getScaleDisplayText() {
      int percent = Math.round(this.currentScale * 100.0F);
      return Component.translatable("screen.cobblemon_minimons.button.size", new Object[]{percent}).getString();
   }

   private void adjustScale(float delta) {
      this.currentScale = Math.max(0.05F, Math.min(2.0F, this.currentScale + delta));
      MinimonClientNetworking.sendScalePacket(this.blockPos, this.currentScale);
      if (this.scaleLabelButton != null) {
         this.scaleLabelButton.setMessage(Component.literal(this.getScaleDisplayText()));
      }
   }

   private void selectAnimation(PokemonAnimation animation) {
      if (animation.isNamedAnimation()) {
         this.lastNamedAnimationTime = System.currentTimeMillis();
      }

      this.selectedAnimation = animation;
      MinimonClientNetworking.sendAnimationPacket(this.blockPos, animation);
      this.updatePreviewPose();
   }

   public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      graphics.fill(0, 0, this.width, this.height, color(0, 0, 0, 160));
      this.drawPanel(graphics, this.panelX, this.panelY, 400, 275);
      this.drawHeader(graphics, this.panelX, this.panelY, 400);
      int previewX = this.panelX + 245 + 16;
      int previewY = this.panelY + 40;
      int previewH = 195;
      this.drawPreviewPanel(graphics, previewX, previewY, 135, previewH);
      this.renderPreviewEntity(graphics, previewX, previewY, 135, previewH, mouseX, mouseY, partialTick);
      Component currentAnimLabel = this.selectedAnimation != null
         ? Component.translatable(this.selectedAnimation.getDisplayName())
         : Component.translatable("screen.cobblemon_minimons.label.none");
      graphics.centeredText(this.font, currentAnimLabel, previewX + 67, previewY + previewH + 6, ACCENT_COLOR);
      super.extractRenderState(graphics, mouseX, mouseY, partialTick);
   }

   private void drawPanel(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
      graphics.fill(x, y, x + width, y + height, PANEL_BG);
      graphics.fill(x, y, x + width, y + 2, BORDER_COLOR);
      graphics.fill(x, y + height - 2, x + width, y + height, BORDER_COLOR);
      graphics.fill(x, y, x + 2, y + height, BORDER_COLOR);
      graphics.fill(x + width - 2, y, x + width, y + height, BORDER_COLOR);
      graphics.fill(x + 2, y + 2, x + width - 2, y + 3, BORDER_HIGHLIGHT);
      graphics.fill(x + 2, y + 2, x + 3, y + height - 2, BORDER_HIGHLIGHT);
   }

   private void drawHeader(GuiGraphicsExtractor graphics, int x, int y, int width) {
      graphics.fill(x + 2, y + 2, x + width - 2, y + 36, HEADER_BG);
      graphics.fill(x + 8, y + 8, x + 10, y + 30, ACCENT_COLOR);
      MinimonData data = this.blockEntity.getMinimonData();
      String pokemonName = data != null && data.isValid() ? data.getSpeciesId() : Component.translatable("screen.cobblemon_minimons.label.unknown").getString();
      if (!pokemonName.isEmpty()) {
         pokemonName = pokemonName.substring(0, 1).toUpperCase() + pokemonName.substring(1);
      }

      graphics.text(this.font, Component.translatable("screen.cobblemon_minimons.label.minimon_display"), x + 16, y + 10, TEXT_PRIMARY, true);
      graphics.text(this.font, pokemonName, x + 16, y + 22, TEXT_SECONDARY, false);
      if (data != null && data.isShiny()) {
         graphics.text(
            this.font, Component.translatable("screen.cobblemon_minimons.label.shiny_symbol"), x + width - 20, y + 14, ACCENT_SECONDARY, true
         );
      }

      graphics.fill(x + 8, y + 36, x + width - 8, y + 37, BORDER_COLOR);
   }

   private void drawPreviewPanel(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
      graphics.fill(x, y, x + width, y + height, PREVIEW_BG);
      graphics.outline(x, y, width, height, BORDER_COLOR);
      graphics.centeredText(this.font, Component.translatable("screen.cobblemon_minimons.preview"), x + width / 2, y - 12, TEXT_DIM);
   }

   private void renderPreviewEntity(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int mouseX, int mouseY, float partialTick) {
      if (this.previewEntity == null) {
         graphics.centeredText(this.font, Component.translatable("screen.cobblemon_minimons.no_preview"), x + width / 2, y + height / 2, TEXT_DIM);
      } else {
         if (!this.previewDragging) {
            this.previewRotation = this.blockEntity.getRotation();
            this.autoRotate = this.blockEntity.isAutoRotating();
         }

         long currentTime = System.currentTimeMillis();
         if (currentTime - this.lastPreviewTickTime >= 50L) {
            this.lastPreviewTickTime = currentTime;

            try {
               double savedX = this.previewEntity.getX();
               double savedY = this.previewEntity.getY();
               double savedZ = this.previewEntity.getZ();

               try {
                  Method setEnablePoseTypeRecalculation = this.previewEntity.getClass().getMethod("setEnablePoseTypeRecalculation", boolean.class);
                  setEnablePoseTypeRecalculation.invoke(this.previewEntity, false);
               } catch (Exception var20) {
               }

               this.previewEntity.tick();
               this.previewEntity.tickCount++;
               this.previewEntity.setPos(savedX, savedY, savedZ);
            } catch (Exception var21) {
            }
         }

         try {
            if (this.blockEntity.isAutoRepeat() && this.selectedAnimation != null && this.selectedAnimation.isNamedAnimation()) {
               long interval = (long)this.blockEntity.getAutoRepeatMs();
               if (System.currentTimeMillis() - this.lastNamedAnimationTime >= interval) {
                  this.selectAnimation(this.selectedAnimation);
               }
            }
         } catch (Exception var19) {
         }

         float entityScale = 100.0F * this.currentScale;
         EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();

         try {
            EntityRenderState entityState = dispatcher.extractEntity(this.previewEntity, partialTick);
            entityState.lightCoords = 15728880;
            entityState.shadowRadius = 0.0F;
            entityState.shadowPieces.clear();
            entityState.nameTag = null;
            float yawRad = (float)Math.toRadians((double)(this.facingRotation - this.previewRotation));
            Quaternionf rotation = new Quaternionf().rotateZ((float)Math.PI).rotateY(yawRad);
            Quaternionf cameraAngle = new Quaternionf();
            float bbHeight = this.previewEntity.getBbHeight();
            Vector3f translation = new Vector3f(0.0F, bbHeight - 40.0F / entityScale, 0.0F);
            graphics.entity(entityState, entityScale, translation, rotation, cameraAngle, x, y, x + width, y + height);
         } catch (Exception var18) {
         }
      }
   }

   public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      double mouseX = event.x();
      double mouseY = event.y();
      int previewX = this.panelX + 245 + 16;
      int previewY = this.panelY + 40;
      int previewH = 195;
      if (mouseX >= (double)previewX && mouseX <= (double)(previewX + 135) && mouseY >= (double)previewY && mouseY <= (double)(previewY + previewH)) {
         this.previewDragging = true;
         this.lastMouseX = mouseX;
         return true;
      } else {
         return super.mouseClicked(event, doubleClick);
      }
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      this.previewDragging = false;
      return super.mouseReleased(event);
   }

   public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
      if (this.previewDragging) {
         double deltaX = event.x() - this.lastMouseX;
         this.previewRotation -= (float)deltaX;
         this.lastMouseX = event.x();
         return true;
      } else {
         return super.mouseDragged(event, dragX, dragY);
      }
   }

   public boolean isPauseScreen() {
      return false;
   }
}
