package universalcoins.worldgen;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import net.minecraft.block.BlockStairs;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.StructureVillagePieces;
import net.minecraft.world.gen.structure.StructureVillagePieces.Start;
import universalcoins.UniversalCoins;
import universalcoins.block.BlockUCWallSign;
import universalcoins.tileentity.TileVendor;
import universalcoins.util.UCItemPricer;
import universalcoins.util.UCItemPricer.VendorOffer;

public class ComponentVillageShop extends StructureVillagePieces.Village {


	public ComponentVillageShop() {
	}

	public ComponentVillageShop(Start startPiece, int p5, Random random, StructureBoundingBox box, EnumFacing facing) {
		super(startPiece, p5);
		this.boundingBox = box;
		this.setCoordBaseMode(facing);
	}

	public static ComponentVillageShop buildComponent(Start startPiece, List<StructureComponent> pieces, Random random, int p1, int p2,
			int p3, EnumFacing facing, int p5) {
		StructureBoundingBox box = StructureBoundingBox.getComponentToAddBoundingBox(p1, p2, p3, 0, 0, 0, 6, 6, 8,
				facing);
		return canVillageGoDeeper(box) && StructureComponent.findIntersecting(pieces, box) == null
				? new ComponentVillageShop(startPiece, p5, random, box, facing)
				: null;
	}

	@Override
	public boolean addComponentParts(World world, Random random, StructureBoundingBox sbb) {
		if (this.averageGroundLvl < 0) {
			this.averageGroundLvl = this.getAverageGroundLevel(world, sbb);

			if (this.averageGroundLvl < 0)
				return true;

			this.boundingBox.offset(0, this.averageGroundLvl - this.boundingBox.minY, 0);
		}

		IBlockState iblockstate0 = Blocks.STAINED_GLASS.getStateFromMeta(15);
		IBlockState iblockstate1 = this.getBiomeSpecificBlockState(
				Blocks.OAK_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.NORTH));
		IBlockState iblockstate2 = this.getBiomeSpecificBlockState(
				Blocks.OAK_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.SOUTH));
		IBlockState iblockstate3 = this.getBiomeSpecificBlockState(
				Blocks.OAK_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.WEST));
		IBlockState iblockstate4 = this.getBiomeSpecificBlockState(
				Blocks.OAK_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.EAST));
		IBlockState iblockstate5 = this.getBiomeSpecificBlockState(Blocks.OAK_FENCE.getDefaultState());
		IBlockState iblockstate6 = this.getBiomeSpecificBlockState(Blocks.COBBLESTONE.getDefaultState());
		IBlockState iblockstate7 = this.getBiomeSpecificBlockState(Blocks.PLANKS.getDefaultState());

		// Clear area
		fillWithAir(world, sbb, 0, 0, 0, 5, 6, 7);
		// start with block
		fillWithBlocks(world, sbb, 0, 0, 0, 5, 0, 7, iblockstate6, iblockstate6, false);
		// main wall
		fillWithBlocks(world, sbb, 0, 1, 0, 5, 1, 7, iblockstate7, iblockstate7, false);
		// fence front
		fillWithBlocks(world, sbb, 0, 2, 0, 5, 4, 0, iblockstate5, iblockstate5, false);
		fillWithAir(world, sbb, 1, 2, 0, 4, 3, 0);
		// fence back
		fillWithBlocks(world, sbb, 0, 2, 7, 5, 4, 7, iblockstate5, iblockstate5, false);
		fillWithAir(world, sbb, 1, 2, 7, 4, 3, 7);
		// fence left
		fillWithBlocks(world, sbb, 0, 3, 0, 0, 4, 7, iblockstate5, iblockstate5, false);
		fillWithAir(world, sbb, 0, 3, 1, 0, 3, 6);
		// fence right
		fillWithBlocks(world, sbb, 5, 3, 0, 5, 4, 7, iblockstate5, iblockstate5, false);
		fillWithAir(world, sbb, 5, 3, 1, 5, 3, 6);
		// clear doorway and path
		fillWithAir(world, sbb, 2, 1, 0, 3, 1, 7);
		// top
		fillWithBlocks(world, sbb, 1, 5, 1, 4, 5, 6, iblockstate0, iblockstate0, false);
		// top front
		this.setBlockState(world, iblockstate1, 1, 5, 0, sbb);
		this.setBlockState(world, iblockstate1, 2, 5, 0, sbb);
		this.setBlockState(world, iblockstate1, 3, 5, 0, sbb);
		this.setBlockState(world, iblockstate1, 4, 5, 0, sbb);
		// top back
		this.setBlockState(world, iblockstate2, 1, 5, 7, sbb);
		this.setBlockState(world, iblockstate2, 2, 5, 7, sbb);
		this.setBlockState(world, iblockstate2, 3, 5, 7, sbb);
		this.setBlockState(world, iblockstate2, 4, 5, 7, sbb);
		// top right
		this.setBlockState(world, iblockstate3, 5, 5, 0, sbb);
		this.setBlockState(world, iblockstate3, 5, 5, 1, sbb);
		this.setBlockState(world, iblockstate3, 5, 5, 2, sbb);
		this.setBlockState(world, iblockstate3, 5, 5, 3, sbb);
		this.setBlockState(world, iblockstate3, 5, 5, 4, sbb);
		this.setBlockState(world, iblockstate3, 5, 5, 5, sbb);
		this.setBlockState(world, iblockstate3, 5, 5, 6, sbb);
		this.setBlockState(world, iblockstate3, 5, 5, 7, sbb);
		// top left
		this.setBlockState(world, iblockstate4, 0, 5, 0, sbb);
		this.setBlockState(world, iblockstate4, 0, 5, 1, sbb);
		this.setBlockState(world, iblockstate4, 0, 5, 2, sbb);
		this.setBlockState(world, iblockstate4, 0, 5, 3, sbb);
		this.setBlockState(world, iblockstate4, 0, 5, 4, sbb);
		this.setBlockState(world, iblockstate4, 0, 5, 5, sbb);
		this.setBlockState(world, iblockstate4, 0, 5, 6, sbb);
		this.setBlockState(world, iblockstate4, 0, 5, 7, sbb);
		// signs
		this.fillWithBlocks(world, sbb, 1, 1, 1, 1, 1, 6,
				UniversalCoins.Blocks.wall_ucsign.getDefaultState().withProperty(BlockUCWallSign.FACING,
						EnumFacing.EAST),
				UniversalCoins.Blocks.wall_ucsign.getDefaultState().withProperty(BlockUCWallSign.FACING,
						EnumFacing.EAST),
				false);
		this.fillWithBlocks(world, sbb, 4, 1, 1, 4, 1, 6,
				UniversalCoins.Blocks.wall_ucsign.getDefaultState().withProperty(BlockUCWallSign.FACING,
						EnumFacing.WEST),
				UniversalCoins.Blocks.wall_ucsign.getDefaultState().withProperty(BlockUCWallSign.FACING,
						EnumFacing.WEST),
				false);
		// vending blocks
		this.fillWithBlocks(world, sbb, 0, 2, 1, 0, 2, 6, UniversalCoins.Blocks.vendor_block.getDefaultState(),
				UniversalCoins.Blocks.vendor_block.getDefaultState(), false);
		this.fillWithBlocks(world, sbb, 5, 2, 1, 5, 2, 6, UniversalCoins.Blocks.vendor_block.getDefaultState(),
				UniversalCoins.Blocks.vendor_block.getDefaultState(), false);

		Set<Item> used = new HashSet<>();
		stockRow(world, random, sbb, 0, used);
		stockRow(world, random, sbb, 5, used);

		// add stairs if needed
		if (this.getBlockStateFromPos(world, 1, 0, -1, sbb).getMaterial() == Material.AIR
				&& this.getBlockStateFromPos(world, 1, -1, -1, sbb).getMaterial() != Material.AIR) {
			this.setBlockState(world,
					Blocks.STONE_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.NORTH), 2, 0, -1,
					sbb);
			this.setBlockState(world,
					Blocks.STONE_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.NORTH), 3, 0, -1,
					sbb);
			this.setBlockState(world,
					Blocks.STONE_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.SOUTH), 2, 0, 8,
					sbb);
			this.setBlockState(world,
					Blocks.STONE_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.SOUTH), 3, 0, 8,
					sbb);
		}

		// build foundation
		for (int l = 0; l < 8; ++l) {
			for (int k = 0; k < 6; ++k) {
				this.clearCurrentPositionBlocksUpwards(world, k, 7, l, sbb);
				this.replaceAirAndLiquidDownwards(world, iblockstate6, k, -1, l, sbb);
			}
		}

		return true;
	}

	private void stockRow(World world, Random random, StructureBoundingBox bounds, int x, Set<Item> used) {
		UCItemPricer pricer = UCItemPricer.getInstance();
		for (int z = 1; z <= 6; z++) {
			BlockPos pos = new BlockPos(getXWithOffset(x, z), getYWithOffset(2), getZWithOffset(x, z));
			if (!bounds.isVecInside(pos)) {
				continue;
			}
			TileEntity tile = world.getTileEntity(pos);
			if (!(tile instanceof TileVendor)) {
				continue;
			}
			TileVendor vendor = (TileVendor) tile;
			VendorOffer offer = pricer.pickVendorOffer(random, stack -> used.contains(stack.getItem()));
			if (offer == null) {
				offer = pricer.pickVendorOffer(random, stack -> false);
			}
			if (offer != null) {
				used.add(offer.stack.getItem());
				vendor.infiniteMode = true;
				vendor.itemPrice = offer.price;
				vendor.setSellItem(offer.stack);
				vendor.stock.generated(vendor);
				vendor.updateTE();
			}
		}
	}
}
