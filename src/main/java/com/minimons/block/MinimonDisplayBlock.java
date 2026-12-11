package com.minimons.block;

import com.minimons.block.entity.MinimonBlockEntities;
import com.minimons.block.entity.MinimonDisplayBlockEntity;
import com.minimons.data.MinimonData;
import com.minimons.item.MinimonItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class MinimonDisplayBlock extends BaseEntityBlock {
   public static final IntegerProperty COLOR = IntegerProperty.create("color", 0, 16);
   public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
   public static final BooleanProperty HIDDEN = BooleanProperty.create("hidden");
   private static final VoxelShape SHAPE_DISPLAY_CASE = Block.box(1.0, 0.0, 1.0, 15.0, 16.0, 15.0);
   private static final VoxelShape SHAPE_DISPLAY = Block.box(1.0, 0.0, 1.0, 15.0, 2.0, 15.0);
   private static final VoxelShape SHAPE_PEDESTAL = Block.box(1.0, 0.0, 1.0, 15.0, 16.0, 15.0);
   private final VoxelShape shape;
   private final boolean dyeable;
   private final Item dropItem;

   public MinimonDisplayBlock(Properties properties) {
      this(properties, SHAPE_DISPLAY_CASE, true, null);
   }

   public MinimonDisplayBlock(Properties properties, VoxelShape shape, boolean dyeable, Item dropItem) {
      super(properties);
      this.shape = shape;
      this.dyeable = dyeable;
      this.dropItem = dropItem;
      this.registerDefaultState(
         this.stateDefinition.any().setValue(COLOR, 0).setValue(FACING, Direction.NORTH).setValue(HIDDEN, false)
      );
   }

   public static MinimonDisplayBlock displayCase(Properties properties) {
      return new MinimonDisplayBlock(properties, SHAPE_DISPLAY_CASE, true, null);
   }

   public static MinimonDisplayBlock display(Properties properties) {
      return new MinimonDisplayBlock(properties, SHAPE_DISPLAY, true, null);
   }

   public static MinimonDisplayBlock pedestal(Properties properties) {
      return new MinimonDisplayBlock(properties, SHAPE_PEDESTAL, true, null);
   }

   public boolean isDyeable() {
      return this.dyeable;
   }

   public void setDropItem(Item item) {
   }

   public Item getDropItem() {
      return this.dropItem;
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{COLOR, FACING, HIDDEN});
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return this.shape;
   }

   public RenderShape getRenderShape(BlockState state) {
      return state.getValue(HIDDEN) ? RenderShape.INVISIBLE : RenderShape.MODEL;
   }

   @Nullable
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new MinimonDisplayBlockEntity(pos, state);
   }

   @Nullable
   public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
      return level.isClientSide()
         ? createTickerHelper(type, MinimonBlockEntities.MINIMON_DISPLAY, (lvl, pos, blockState, blockEntity) -> blockEntity.clientTick())
         : null;
   }

   protected InteractionResult useItemOn(
      ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit
   ) {
      if (hand != InteractionHand.MAIN_HAND) {
         return InteractionResult.TRY_WITH_EMPTY_HAND;
      } else {
         BlockEntity be = level.getBlockEntity(pos);
         DyeColor heldDye = stack.get(DataComponents.DYE);
         if (!level.isClientSide()) {
            if (be instanceof MinimonDisplayBlockEntity displayBlock) {
               if (this.dyeable && heldDye != null) {
                  displayBlock.setDisplayColor(heldDye);
                  int colorValue = heldDye.getId() + 1;
                  level.setBlock(pos, state.setValue(COLOR, colorValue), 3);
                  if (!player.getAbilities().instabuild) {
                     stack.shrink(1);
                  }

                  return InteractionResult.SUCCESS;
               }

               if (!player.isShiftKeyDown() && displayBlock.getMinimonData() != null && displayBlock.getMinimonData().isValid()) {
                  if (!displayBlock.isOwner(player)) {
                     player.sendOverlayMessage(Component.literal("§cOnly the owner can access this display!"));
                     return InteractionResult.CONSUME;
                  }

                  return InteractionResult.SUCCESS;
               }
            }
         } else if (be instanceof MinimonDisplayBlockEntity displayBlock) {
            if (this.dyeable && heldDye != null) {
               return InteractionResult.SUCCESS;
            }

            if (!player.isShiftKeyDown() && displayBlock.getMinimonData() != null && displayBlock.getMinimonData().isValid()) {
               return InteractionResult.SUCCESS;
            }
         }

         return InteractionResult.TRY_WITH_EMPTY_HAND;
      }
   }

   private static Item getDropItemForBlock(BlockState state) {
      Block block = state.getBlock();
      if (block == MinimonBlocks.DISPLAY) {
         return MinimonItems.DISPLAY;
      } else {
         return block == MinimonBlocks.DISPLAY_PEDESTAL ? MinimonItems.DISPLAY_PEDESTAL : MinimonItems.MINIMON_DISPLAY_CASE;
      }
   }

   protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
      if (player.isShiftKeyDown()
         || !(level.getBlockEntity(pos) instanceof MinimonDisplayBlockEntity displayBlock)
         || displayBlock.getMinimonData() == null
         || !displayBlock.getMinimonData().isValid()) {
         return InteractionResult.PASS;
      } else if (!displayBlock.isOwner(player)) {
         if (!level.isClientSide()) {
            player.sendOverlayMessage(Component.literal("§cOnly the owner can access this display!"));
         }

         return InteractionResult.CONSUME;
      } else {
         return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
      }
   }

   /** Called by the block entity when the block is actually removed (not on blockstate changes). */
   public static void dropContents(BlockState state, Level level, BlockPos pos, MinimonDisplayBlockEntity displayBlock) {
      MinimonData data = displayBlock.getMinimonData();
      Item itemToDrop = getDropItemForBlock(state);
      ItemStack minimonStack = new ItemStack(itemToDrop);
      if (data != null && data.isValid()) {
         data.saveToStack(minimonStack);
      }

      if (state.getBlock() instanceof MinimonDisplayBlock block && block.dyeable) {
         int colorValue = state.getValue(COLOR);
         if (colorValue > 0) {
            CustomData existingData = minimonStack.get(DataComponents.CUSTOM_DATA);
            CompoundTag tag = existingData != null ? existingData.copyTag() : new CompoundTag();
            tag.putInt("DisplayColor", colorValue);
            minimonStack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
         }
      }

      popResource(level, pos, minimonStack);
   }
}
