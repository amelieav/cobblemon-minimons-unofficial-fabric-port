package com.minimons.data;

import com.minimons.Minimons;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public class MinimonData {
   private static final String NBT_KEY = "MinimonData";
   private static final String SPECIES_KEY = "Species";
   private static final String SHINY_KEY = "Shiny";
   private static final String FORM_KEY = "Form";
   private static final String ASPECTS_KEY = "Aspects";
   private static final String GENDER_KEY = "Gender";
   private static final String SCALE_KEY = "Scale";
   private static final String ANIMATION_KEY = "Animation";
   private String speciesId;
   private boolean shiny;
   private String formName;
   private Set<String> aspects = new HashSet<>();
   private String gender;
   private float scale = 0.15F;
   private String animationName = "idle";

   public MinimonData() {
      this.formName = "";
      this.gender = "genderless";
   }

   public static MinimonData fromPokemonEntity(Object pokemonEntity) {
      MinimonData data = new MinimonData();

      try {
         Method getPokemon = pokemonEntity.getClass().getMethod("getPokemon");
         Object pokemon = getPokemon.invoke(pokemonEntity);
         if (pokemon != null) {
            Method getSpecies = pokemon.getClass().getMethod("getSpecies");
            Object species = getSpecies.invoke(pokemon);
            if (species != null) {
               try {
                  Field resIdField = species.getClass().getField("resourceIdentifier");
                  Object resourceId = resIdField.get(species);
                  if (resourceId != null) {
                     data.speciesId = resourceId.toString();
                  }
               } catch (NoSuchFieldException var14) {
                  try {
                     Method getResId = species.getClass().getMethod("getResourceIdentifier");
                     Object resourceIdx = getResId.invoke(species);
                     if (resourceIdx != null) {
                        data.speciesId = resourceIdx.toString();
                     }
                  } catch (Exception var13) {
                     Method getName = species.getClass().getMethod("getName");
                     data.speciesId = "cobblemon:" + getName.invoke(species).toString().toLowerCase();
                  }
               }
            }

            try {
               Method getShiny = pokemon.getClass().getMethod("getShiny");
               data.shiny = (Boolean)getShiny.invoke(pokemon);
            } catch (Exception var12) {
            }

            try {
               Method getForm = pokemon.getClass().getMethod("getForm");
               Object form = getForm.invoke(pokemon);
               if (form != null) {
                  Method getFormName = form.getClass().getMethod("getName");
                  data.formName = getFormName.invoke(form).toString();
               }
            } catch (Exception var11) {
            }

            try {
               Method getAspects = pokemon.getClass().getMethod("getAspects");
               Object aspects = getAspects.invoke(pokemon);
               if (aspects instanceof Set) {
                  data.aspects = new HashSet<>((Set)aspects);
               }
            } catch (Exception var10) {
            }

            try {
               Method getGender = pokemon.getClass().getMethod("getGender");
               Object gender = getGender.invoke(pokemon);
               if (gender != null) {
                  data.gender = gender.toString().toLowerCase();
               }
            } catch (Exception var9) {
            }
         }
      } catch (Exception var15) {
         Minimons.LOGGER.error("Failed to extract Pokemon data: {}", var15.getMessage());
      }

      return data;
   }

   public static String getPokemonDisplayName(Object pokemonEntity) {
      try {
         Method getPokemon = pokemonEntity.getClass().getMethod("getPokemon");
         Object pokemon = getPokemon.invoke(pokemonEntity);
         if (pokemon != null) {
            try {
               Method getDisplayName = pokemon.getClass().getMethod("getDisplayName", boolean.class);
               Object name = getDisplayName.invoke(pokemon, false);
               if (name != null) {
                  Method getString = name.getClass().getMethod("getString");
                  return getString.invoke(name).toString();
               }
            } catch (NoSuchMethodException var7) {
               Method getSpecies = pokemon.getClass().getMethod("getSpecies");
               Object species = getSpecies.invoke(pokemon);
               if (species != null) {
                  Method getName = species.getClass().getMethod("getName");
                  return getName.invoke(species).toString();
               }
            }
         }
      } catch (Exception var8) {
         Minimons.LOGGER.debug("Failed to get Pokemon display name: {}", var8.getMessage());
      }

      return "Pokemon";
   }

   public void saveToStack(ItemStack stack) {
      CompoundTag tag = new CompoundTag();
      this.saveToTag(tag);
      stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
   }

   public static MinimonData fromStack(ItemStack stack) {
      CustomData customData = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
      if (customData == null) {
         return null;
      } else {
         CompoundTag tag = customData.copyTag();
         return !tag.contains("Species") ? null : fromTag(tag);
      }
   }

   public void saveToTag(CompoundTag tag) {
      tag.putString("Species", this.speciesId != null ? this.speciesId : "");
      tag.putBoolean("Shiny", this.shiny);
      tag.putString("Form", this.formName != null ? this.formName : "");
      tag.putString("Gender", this.gender != null ? this.gender : "genderless");
      tag.putFloat("Scale", this.scale);
      tag.putString("Animation", this.animationName != null ? this.animationName : "idle");
      if (this.aspects != null && !this.aspects.isEmpty()) {
         tag.putString("Aspects", String.join(",", this.aspects));
      }
   }

   public static MinimonData fromTag(CompoundTag tag) {
      MinimonData data = new MinimonData();
      data.speciesId = tag.getStringOr("Species", "");
      data.shiny = tag.getBooleanOr("Shiny", false);
      data.formName = tag.getStringOr("Form", "");
      data.gender = tag.getStringOr("Gender", "genderless");
      data.scale = tag.getFloatOr("Scale", 0.25F);
      data.animationName = tag.getStringOr("Animation", "idle");
      String aspectsStr = tag.getStringOr("Aspects", "");
      if (!aspectsStr.isEmpty()) {
         for (String aspect : aspectsStr.split(",")) {
            data.aspects.add(aspect.trim());
         }
      }

      return data;
   }

   public boolean isValid() {
      return this.speciesId != null && !this.speciesId.isEmpty();
   }

   public String getSpeciesId() {
      return this.speciesId;
   }

   public void setSpeciesId(String speciesId) {
      this.speciesId = speciesId;
   }

   public boolean isShiny() {
      return this.shiny;
   }

   public void setShiny(boolean shiny) {
      this.shiny = shiny;
   }

   public String getFormName() {
      return this.formName;
   }

   public void setFormName(String formName) {
      this.formName = formName;
   }

   public Set<String> getAspects() {
      return this.aspects;
   }

   public void setAspects(Set<String> aspects) {
      this.aspects = aspects;
   }

   public String getGender() {
      return this.gender;
   }

   public void setGender(String gender) {
      this.gender = gender;
   }

   public float getScale() {
      return this.scale;
   }

   public void setScale(float scale) {
      this.scale = scale;
   }

   public String getAnimationName() {
      return this.animationName;
   }

   public void setAnimationName(String animationName) {
      this.animationName = animationName;
   }

   public MinimonData copy() {
      MinimonData copy = new MinimonData();
      copy.speciesId = this.speciesId;
      copy.shiny = this.shiny;
      copy.formName = this.formName;
      copy.aspects = new HashSet<>(this.aspects);
      copy.gender = this.gender;
      copy.scale = this.scale;
      copy.animationName = this.animationName;
      return copy;
   }
}
