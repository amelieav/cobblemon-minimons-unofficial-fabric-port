package com.minimons.client.screen;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

@Environment(EnvType.CLIENT)
public class MinimonsStyledButton extends Button {
   private static final int BTN_BG = color(60, 20, 20, 255);
   private static final int BTN_HOVER = color(90, 30, 30, 255);
   private static final int BTN_DISABLED = color(35, 20, 20, 255);
   private static final int BTN_ACTIVE = color(120, 35, 35, 255);
   private static final int BTN_BORDER = color(110, 45, 45, 255);
   private static final int BTN_BORDER_HOVER = color(160, 60, 60, 255);
   private static final int TEXT_PRIMARY = color(240, 235, 235, 255);
   private static final int TEXT_DIM = color(140, 120, 120, 255);
   private final boolean isActive;
   private final Font font;
   private Tooltip storedTooltip = null;
   private boolean hasBeenHovered = false;

   private static int color(int r, int g, int b, int a) {
      return a << 24 | r << 16 | g << 8 | b;
   }

   private static int lighten(int color, int amount) {
      int a = color >> 24 & 0xFF;
      int r = Math.min(255, (color >> 16 & 0xFF) + amount);
      int g = Math.min(255, (color >> 8 & 0xFF) + amount);
      int b = Math.min(255, (color & 0xFF) + amount);
      return a << 24 | r << 16 | g << 8 | b;
   }

   private static int darken(int color, int amount) {
      int a = color >> 24 & 0xFF;
      int r = Math.max(0, (color >> 16 & 0xFF) - amount);
      int g = Math.max(0, (color >> 8 & 0xFF) - amount);
      int b = Math.max(0, (color & 0xFF) - amount);
      return a << 24 | r << 16 | g << 8 | b;
   }

   public MinimonsStyledButton(int x, int y, int width, int height, Component message, OnPress onPress) {
      this(x, y, width, height, message, onPress, false);
   }

   public MinimonsStyledButton(int x, int y, int width, int height, Component message, OnPress onPress, boolean isActive) {
      super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
      this.isActive = isActive;
      this.font = Minecraft.getInstance().font;
   }

   public void setTooltip(Tooltip tooltip) {
      this.storedTooltip = tooltip;
   }

   protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      boolean hovered = this.active && this.isHovered();
      if (hovered && !this.hasBeenHovered) {
         this.hasBeenHovered = true;
         if (this.storedTooltip != null) {
            super.setTooltip(this.storedTooltip);
         }
      }

      int bgColor = !this.active ? BTN_DISABLED : (this.isActive ? BTN_ACTIVE : (hovered ? BTN_HOVER : BTN_BG));
      graphics.fill(this.getX(), this.getY(), this.getX() + this.width, this.getY() + this.height, bgColor);
      int borderColor = hovered ? BTN_BORDER_HOVER : BTN_BORDER;
      graphics.fill(this.getX(), this.getY(), this.getX() + this.width, this.getY() + 1, borderColor);
      graphics.fill(
         this.getX(),
         this.getY() + this.height - 1,
         this.getX() + this.width,
         this.getY() + this.height,
         darken(borderColor, 20)
      );
      graphics.fill(this.getX(), this.getY(), this.getX() + 1, this.getY() + this.height, borderColor);
      graphics.fill(
         this.getX() + this.width - 1,
         this.getY(),
         this.getX() + this.width,
         this.getY() + this.height,
         darken(borderColor, 20)
      );
      if (this.active && !this.isActive) {
         graphics.fill(
            this.getX() + 1, this.getY() + 1, this.getX() + this.width - 1, this.getY() + 2, lighten(bgColor, 15)
         );
      }

      int textColor = this.active ? TEXT_PRIMARY : TEXT_DIM;
      graphics.centeredText(
         this.font, this.getMessage(), this.getX() + this.width / 2, this.getY() + (this.height - 8) / 2, textColor
      );
   }

   public void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
      this.defaultButtonNarrationText(narrationElementOutput);
   }
}
