package net.anweisen.notenoughpots.client;

import net.anweisen.notenoughpots.NotEnoughPotsBlockType;
import net.anweisen.notenoughpots.NotEnoughPotsCommons;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * @author anweisen | https://github.com/anweisen
 * @since 1.0
 */
// RegisterColorHandlersEvent lives on the default bus group since 26.1, the bus param must not be set
@Mod.EventBusSubscriber(
  value = Dist.CLIENT,
  modid = NotEnoughPotsCommons.MOD_ID
)
public class NotEnoughPotsForgeClient {

  // the amount of tint layers our block models index into ("tintindex" 0 and 1)
  private static final int TINT_LAYERS = 2;

  // since 1.21.6 blocks no longer belong to a single render layer (cutout);
  // the chunk section layer is computed per quad from the transparency of its texture (26.1).
  // the CutoutDelegateModel override and the "render_type" of the model json files are obsolete because of that

  @SubscribeEvent
  public static void onRegisterBlockColors(RegisterColorHandlersEvent.Block event) {
    BlockColors blockColors = event.getBlockColors();

    event.register(mimicBlockColor(blockColors, Blocks.SUGAR_CANE), NotEnoughPotsBlockType.POTTED_SUGAR_CANE.findBlock());
    event.register(mimicBlockColor(blockColors, Blocks.SHORT_GRASS), NotEnoughPotsBlockType.POTTED_SHORT_GRASS.findBlock());
    event.register(mimicBlockColor(blockColors, Blocks.TALL_GRASS), NotEnoughPotsBlockType.POTTED_TALL_GRASS.findBlock());
    event.register(mimicBlockColor(blockColors, Blocks.LARGE_FERN), NotEnoughPotsBlockType.POTTED_LARGE_FERN.findBlock());
    event.register(mimicBlockColor(blockColors, Blocks.VINE), NotEnoughPotsBlockType.POTTED_VINE.findBlock());
    event.register(mimicBlockColor(blockColors, Blocks.OAK_LEAVES), NotEnoughPotsBlockType.POTTED_OAK_LEAVES.findBlock());
    event.register(mimicBlockColor(blockColors, Blocks.SPRUCE_LEAVES), NotEnoughPotsBlockType.POTTED_SPRUCE_LEAVES.findBlock());
    event.register(mimicBlockColor(blockColors, Blocks.BIRCH_LEAVES), NotEnoughPotsBlockType.POTTED_BIRCH_LEAVES.findBlock());
    event.register(mimicBlockColor(blockColors, Blocks.JUNGLE_LEAVES), NotEnoughPotsBlockType.POTTED_JUNGLE_LEAVES.findBlock());
    event.register(mimicBlockColor(blockColors, Blocks.ACACIA_LEAVES), NotEnoughPotsBlockType.POTTED_ACACIA_LEAVES.findBlock());
    event.register(mimicBlockColor(blockColors, Blocks.DARK_OAK_LEAVES), NotEnoughPotsBlockType.POTTED_DARK_OAK_LEAVES.findBlock());
    event.register(mimicBlockColor(blockColors, Blocks.GRASS_BLOCK), NotEnoughPotsBlockType.POTTED_GRASS_BLOCK.findBlock());
    event.register(waterPlantBlockColor(blockColors, Blocks.LILY_PAD), NotEnoughPotsBlockType.POTTED_LILY_PAD.findBlock());
    // 1.17+ (AZALEA_LEAVES, FLOWERING_AZALEA_LEAVES and GLOW_LICHEN are not tinted!)
    // 1.19+ (MANGROVE_ROOTS is not tinted!)
    event.register(mimicBlockColor(blockColors, Blocks.MANGROVE_LEAVES), NotEnoughPotsBlockType.POTTED_MANGROVE_LEAVES.findBlock());
    // 1.20+ (the two bamboo blocks are not tinted!)
    event.register(mimicBlockColor(blockColors, Blocks.PINK_PETALS), NotEnoughPotsBlockType.POTTED_PINK_PETALS.findBlock());
    // 1.20.3+ (PALE_OAK_LEAVES are not tinted!)
    // 1.21.5+
    event.register(mimicBlockColor(blockColors, Blocks.BUSH), NotEnoughPotsBlockType.POTTED_BUSH.findBlock());
    event.register(mimicBlockColor(blockColors, Blocks.WILDFLOWERS), NotEnoughPotsBlockType.POTTED_WILDFLOWERS.findBlock());
    event.register(mimicBlockColor(blockColors, Blocks.LEAF_LITTER), NotEnoughPotsBlockType.POTTED_LEAF_LITTER.findBlock());
    // 26.3+ (the poplar leaves, RED_SHRUB and SHELF_MUSHROOM are not tinted!)

    event.register(agedStemBlockColor(blockColors, Blocks.MELON_STEM, 5), NotEnoughPotsBlockType.POTTED_MELON_STEM.findBlock());
    event.register(agedStemBlockColor(blockColors, Blocks.PUMPKIN_STEM, 7), NotEnoughPotsBlockType.POTTED_PUMPKIN_STEM.findBlock());

    // 1.13+ (DRIED_KELP_BLOCK is not tinted!)
    event.register(warmWaterBlockColor(), NotEnoughPotsBlockType.POTTED_KELP.findBlock());
    event.register(warmWaterBlockColor(), NotEnoughPotsBlockType.POTTED_SEAGRASS.findBlock());
    event.register(warmWaterBlockColor(), NotEnoughPotsBlockType.POTTED_TUBE_CORAL.findBlock());
    event.register(warmWaterBlockColor(), NotEnoughPotsBlockType.POTTED_BRAIN_CORAL.findBlock());
    event.register(warmWaterBlockColor(), NotEnoughPotsBlockType.POTTED_BUBBLE_CORAL.findBlock());
    event.register(warmWaterBlockColor(), NotEnoughPotsBlockType.POTTED_FIRE_CORAL.findBlock());
    event.register(warmWaterBlockColor(), NotEnoughPotsBlockType.POTTED_HORN_CORAL.findBlock());
    event.register(warmWaterBlockColor(), NotEnoughPotsBlockType.POTTED_TUBE_CORAL_FAN.findBlock());
    event.register(warmWaterBlockColor(), NotEnoughPotsBlockType.POTTED_BRAIN_CORAL_FAN.findBlock());
    event.register(warmWaterBlockColor(), NotEnoughPotsBlockType.POTTED_BUBBLE_CORAL_FAN.findBlock());
    event.register(warmWaterBlockColor(), NotEnoughPotsBlockType.POTTED_FIRE_CORAL_FAN.findBlock());
    event.register(warmWaterBlockColor(), NotEnoughPotsBlockType.POTTED_HORN_CORAL_FAN.findBlock());
    // 1.19+
    event.register(warmWaterBlockColor(), NotEnoughPotsBlockType.POTTED_FROGSPAWN.findBlock());
  }

  private static List<BlockTintSource> mimicBlockColor(BlockColors colors, Block template) {
    return mimicBlockColor(colors, template.defaultBlockState());
  }

  private static List<BlockTintSource> agedStemBlockColor(BlockColors colors, Block template, int stage) {
    return mimicBlockColor(colors, template.defaultBlockState().setValue(StemBlock.AGE, stage));
  }

  /**
   * Delegates every tint layer to the tint sources registered for the flower block.
   * The color must always be resolved using the state of the flower, as our potted block does not
   * have the block state properties the vanilla tint sources read (eg. {@link StemBlock#AGE}).
   */
  private static List<BlockTintSource> mimicBlockColor(BlockColors colors, BlockState template) {
    List<BlockTintSource> layers = new ArrayList<>(TINT_LAYERS);
    for (int layer = 0; layer < TINT_LAYERS; layer++) {
      layers.add(mimicTintSource(colors, template, layer));
    }
    return List.copyOf(layers);
  }

  private static BlockTintSource mimicTintSource(BlockColors colors, BlockState template, int layer) {
    return new BlockTintSource() {

      private BlockTintSource resolve() {
        return colors.getTintSource(template, layer);
      }

      @Override
      public int color(BlockState state) {
        BlockTintSource source = resolve();
        return source == null ? -1 : source.color(template);
      }

      @Override
      public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        BlockTintSource source = resolve();
        return source == null ? -1 : source.colorInWorld(template, level, pos);
      }

      @Override
      public int colorAsTerrainParticle(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        BlockTintSource source = resolve();
        return source == null ? -1 : source.colorAsTerrainParticle(template, level, pos);
      }
    };
  }

  private static List<BlockTintSource> warmWaterBlockColor() {
    return List.of(BlockTintSources.constant(NotEnoughPotsCommons.WARM_WATER_COLOR));
  }

  /**
   * A plant potted in water, whose own colour is registered by vanilla.
   * Layer 0 is the water surface of the model, layer 1 the plant floating on it.
   */
  private static List<BlockTintSource> waterPlantBlockColor(BlockColors colors, Block plant) {
    return List.of(BlockTintSources.constant(NotEnoughPotsCommons.WARM_WATER_COLOR), mimicTintSource(colors, plant.defaultBlockState(), 0));
  }

}
