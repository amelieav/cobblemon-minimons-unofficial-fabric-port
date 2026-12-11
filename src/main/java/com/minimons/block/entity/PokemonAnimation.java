package com.minimons.block.entity;

public enum PokemonAnimation {
   STAND("Stand", "STAND", PokemonAnimation.AnimationType.POSE, "Default standing pose"),
   WALK("Walk", "WALK", PokemonAnimation.AnimationType.POSE, "Walking animation (if available)"),
   SLEEP("Sleep", "SLEEP", PokemonAnimation.AnimationType.POSE, "Sleeping pose (if available)"),
   HOVER("Hover", "HOVER", PokemonAnimation.AnimationType.POSE, "Hovering in place (flying Pokemon)"),
   FLY("Fly", "FLY", PokemonAnimation.AnimationType.POSE, "Flying animation (flying Pokemon)"),
   FLOAT("Float", "FLOAT", PokemonAnimation.AnimationType.POSE, "Floating on water (if available)"),
   SWIM("Swim", "SWIM", PokemonAnimation.AnimationType.POSE, "Swimming animation (if available)"),
   PORTRAIT("Portrait", "PORTRAIT", PokemonAnimation.AnimationType.POSE, "Front-facing portrait pose"),
   PROFILE("Profile", "PROFILE", PokemonAnimation.AnimationType.POSE, "Side profile pose"),
   SHOULDER_LEFT("Shoulder L", "SHOULDER_LEFT", PokemonAnimation.AnimationType.POSE, "Left shoulder pose (small Pokemon)"),
   SHOULDER_RIGHT("Shoulder R", "SHOULDER_RIGHT", PokemonAnimation.AnimationType.POSE, "Right shoulder pose (small Pokemon)"),
   BATTLE_IDLE("Battle", "STAND", PokemonAnimation.AnimationType.BATTLE, "Battle idle stance (if available)"),
   CRY("Cry", "cry", PokemonAnimation.AnimationType.NAMED, "Cry animation (plays once)"),
   PHYSICAL("Physical", "physical", PokemonAnimation.AnimationType.NAMED, "Physical attack animation (plays once)"),
   SPECIAL("Special", "special", PokemonAnimation.AnimationType.NAMED, "Special attack animation (plays once)"),
   STATUS("Status", "status", PokemonAnimation.AnimationType.NAMED, "Status move animation (plays once)");

   private final String displayName;
   private final String animationName;
   private final PokemonAnimation.AnimationType animationType;
   private final String description;

   private PokemonAnimation(String displayName, String animationName, PokemonAnimation.AnimationType animationType, String description) {
      this.displayName = displayName;
      this.animationName = animationName;
      this.animationType = animationType;
      this.description = description;
   }

   public String getDisplayName() {
      return "animation.cobblemon_minimons." + this.name().toLowerCase();
   }

   public String getDescription() {
      return "animation.cobblemon_minimons." + this.name().toLowerCase() + ".desc";
   }

   public String getAnimationName() {
      return this.animationName;
   }

   public PokemonAnimation.AnimationType getAnimationType() {
      return this.animationType;
   }

   public boolean isPoseType() {
      return this.animationType == PokemonAnimation.AnimationType.POSE;
   }

   public boolean isBattleAnimation() {
      return this.animationType == PokemonAnimation.AnimationType.BATTLE;
   }

   public boolean isNamedAnimation() {
      return this.animationType == PokemonAnimation.AnimationType.NAMED;
   }

   public String getPoseTypeName() {
      return this.animationName;
   }

   public static PokemonAnimation fromName(String name) {
      for (PokemonAnimation anim : values()) {
         if (anim.animationName.equalsIgnoreCase(name) || anim.name().equalsIgnoreCase(name)) {
            return anim;
         }
      }

      return STAND;
   }

   public PokemonAnimation next() {
      int nextIndex = (this.ordinal() + 1) % values().length;
      return values()[nextIndex];
   }

   public PokemonAnimation previous() {
      int prevIndex = (this.ordinal() - 1 + values().length) % values().length;
      return values()[prevIndex];
   }

   public static enum AnimationType {
      POSE,
      BATTLE,
      NAMED;
   }
}
