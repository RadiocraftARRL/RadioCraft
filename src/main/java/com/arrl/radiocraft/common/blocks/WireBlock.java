package com.arrl.radiocraft.common.blocks;

import com.arrl.radiocraft.api.benetworks.BENetwork;
import com.arrl.radiocraft.api.benetworks.BENetworkObject;
import com.arrl.radiocraft.api.benetworks.PowerBENetwork;
import com.arrl.radiocraft.api.benetworks.PowerNetworkObject;
import com.arrl.radiocraft.common.be_networks.ICoaxNetworkObject;
import com.arrl.radiocraft.common.be_networks.WireFaults;
import com.arrl.radiocraft.common.be_networks.WireUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import com.arrl.radiocraft.common.blocks.radios.RadioBlock;
import com.arrl.radiocraft.common.init.RadiocraftTags;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Maps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Power wire, waterproof wire and coax. A wire links to the six blocks around it (other wires of its kind and the
 * devices its kind connects to). Horizontal runs lie on the floor of the block, through its middle unless there is a
 * wall beside them: then against the wall they keep to ({@link #HUG}, {@link WireLook#lie}; since 2026-11-11 cable
 * hugs a block face wherever it can, never floating where a face is near). Vertical runs
 * follow an <em>edge</em> of the block: a run going up picks a solid wall to hug ({@link #HUG}), and the wire above
 * keeps the run on that same edge (see {@link #look}) whether or not there is
 * still a wall there, so a cable going up a post keeps its line above the post. Only where the run must reach
 * something in the middle of a block (a device above it, or a horizontal branch) does it turn in from the edge.
 * Like redstone dust, a wire at the foot of a wall with nothing above it but a wire or device on top of the wall
 * <em>climbs</em>: the run up the wall continues to the block on top and links to it diagonally ({@link #CLIMB}).
 * A wire placed against the underside of a block hangs from it ({@link #CEILING}): everything above is mirrored, so
 * its runs lie along the ceiling, its runs downwards hug walls, and it climbs <em>down</em> the face of a beam to the
 * wire or device underneath. "Up" in the rules below is away from the surface the wire lies on ({@link #up}).
 * {@link #getLinks} is the single source of truth for what a wire is linked to; the network code and the Jade
 * overlay walk those links rather than the six neighbours.
 * <p>
 * A tower beam counts as a wall to run up and climb, though its faces are not solid: coax goes up a tower leg to the
 * antenna on top. The steel is set back in the beam's block, so the cable is drawn out against it
 * ({@link WireLook.Look#hugReach}); where the beam ends under a run that carries on up, the run eases back to the
 * block edge over the next block.
 * <p>
 * The climb and the arrival from a climber depend on blocks that are not direct neighbours, so they are only
 * computed on placement and in {@link #refresh}, which {@link WireClimbUpdater} runs for every wire near a changed
 * block. {@link #refresh} also merges or splits the networks when the climb link appears, disappears or moves,
 * since no wire is placed or removed then. Everything that follows direct neighbours is kept up to date by
 * {@link #updateShape} as well.
 * <p>
 * Several wires can share a block as a {@link WireBundleBlock}: each cable in it (a {@link Strand}) keeps the state
 * it would have as a wire block of its own, and every rule here is written against strands, so a neighbour that is a
 * bundle counts for the kinds of cable it holds. Using a wire item on a wire of another kind makes the bundle.
 */
public class WireBlock extends Block implements SimpleWaterloggedBlock, net.minecraft.world.level.block.EntityBlock {

	public final boolean isPower;
	/**
	 * Data wire (2026-10-30): the line between radios, their accessories, wired speakers and the stations a microwave
	 * radio serves. It carries no power and joins no power or coax network: what it links is found by walking it
	 * ({@code DataWire}). Power wire no longer links devices.
	 */
	public final boolean isData;
	public final boolean isWaterproof;
	/** A dyed cable's colour (null for plain): it only joins cable of the same colour, plain counting as one (see {@link #joins}). */
	@Nullable
	public final net.minecraft.world.item.DyeColor colour;

	public static final BooleanProperty NORTH = BooleanProperty.create("north");
	public static final BooleanProperty EAST = BooleanProperty.create("east");
	public static final BooleanProperty SOUTH = BooleanProperty.create("south");
	public static final BooleanProperty WEST = BooleanProperty.create("west");
	public static final BooleanProperty UP = BooleanProperty.create("up");
	public static final BooleanProperty DOWN = BooleanProperty.create("down");
	/**
	 * The edge this wire's run upwards follows (none: up the middle of the block), or for a wire with no run upwards
	 * the side wall it keeps to on the level (2026-11-11; none for none or no wall): see {@link #runEdge}.
	 */
	public static final EnumProperty<Edge> HUG = EnumProperty.create("hug", Edge.class);
	/**
	 * Whether the run up the {@link #HUG} wall is a climb to the block on top of that wall (a diagonal network link),
	 * and in a one-wide trench also up the opposite wall. Stored because the network has to notice when it changes;
	 * everything else about the look is worked out from the neighbours ({@link #look}).
	 */
	public static final EnumProperty<Climb> CLIMB = EnumProperty.create("climb", Climb.class);
	/** True for a wire hanging from the underside of a block: its whole look and climb logic is upside down. */
	public static final BooleanProperty CEILING = BooleanProperty.create("ceiling");

	/** True if {@code state} is a wire hanging from a ceiling (blocks without the property, like the passthrough, are not). */
	public static boolean isCeiling(BlockState state) {
		return state.hasProperty(CEILING) && state.getValue(CEILING);
	}

	/**
	 * The edge the run up (or the climb) of the wire in {@code state} follows, null for none. Since 2026-11-11
	 * {@link #HUG} is the side wall a cable keeps to on the level too, so it only means a run up the edge when the wire
	 * goes up from here or climbs.
	 */
	@Nullable
	public static Direction runEdge(BlockState state) {
		if(!state.hasProperty(HUG) || state.getValue(HUG) == Edge.NONE)
			return null;
		if(state.getValue(CLIMB) != Climb.NONE || state.getValue(upLink(isCeiling(state))))
			return state.getValue(HUG).direction();
		return null;
	}

	/**
	 * Whether the cable at {@code pos} (with strands of the kinds in {@code strands}) can keep to its {@code dir} side
	 * (2026-11-11): a face sturdy towards it that none of the strands links to, or a passthrough (the cable runs into
	 * the wall it is set in). Not a tower beam: cable beside a beam is drawn out to the steel by the run up it
	 * ({@link WireLook.Look#hugReach}), not moved over.
	 */
	public static boolean isSideWall(BlockGetter level, BlockPos pos, Direction dir, List<BlockState> strands) {
		BlockPos wallPos = pos.relative(dir);
		BlockState wall = level.getBlockState(wallPos);
		if(wall.getBlock() instanceof WireBlock wire && wire.conductsAll())
			return true;
		if(Strand.isCable(wall) || wall.isAir() || isMast(wall))
			return false;
		for(BlockState strand : strands)
			if(((WireBlock)strand.getBlock()).canConnectTo(level, wallPos))
				return false;
		return wall.isFaceSturdy(level, wallPos, dir.getOpposite());
	}

	/**
	 * How far the cable at {@code pos} (its strands, half its width {@code halfWidth} pixels) is moved over to keep to
	 * the walls beside it, sixteenths ({@link WireLook#lie}, 2026-11-11). Where it has nothing under it (nor over it,
	 * hanging) and no wall on an axis, it follows the cable it joins on that axis, so a run over a gap stays on its
	 * wall's line; only that cable's own walls count, so this reads no further than the blocks next to its neighbours.
	 */
	public static WireLook.Lateral wallShift(BlockGetter level, BlockPos pos, List<BlockState> strands, double halfWidth) {
		return wallShift(level, pos, strands, halfWidth, true);
	}

	private static WireLook.Lateral wallShift(BlockGetter level, BlockPos pos, List<BlockState> strands, double halfWidth, boolean follow) {
		if(strands.isEmpty() || !strands.getFirst().hasProperty(HUG))
			return WireLook.Lateral.ZERO;
		boolean n = isSideWall(level, pos, Direction.NORTH, strands), s = isSideWall(level, pos, Direction.SOUTH, strands);
		boolean w = isSideWall(level, pos, Direction.WEST, strands), e = isSideWall(level, pos, Direction.EAST, strands);
		int followX = 0, followZ = 0;
		if(follow && (n == s || w == e) && !supported(level, pos, isCeiling(strands.getFirst()))) {
			// Across a north-south run (x) from the cable north and south of us; across an east-west one from west and east.
			followX = w == e ? followSign(level, pos, strands, Direction.NORTH, Direction.Axis.X) : 0;
			followZ = n == s ? followSign(level, pos, strands, Direction.WEST, Direction.Axis.Z) : 0;
		}
		return WireLook.lie(n, s, w, e, strands.getFirst().getValue(HUG).direction(), halfWidth, followX, followZ);
	}

	/** True if the cable at {@code pos} lies on something: a floor under it, or for a hanging one a ceiling over it. */
	private static boolean supported(BlockGetter level, BlockPos pos, boolean ceiling) {
		Direction toSurface = ceiling ? Direction.UP : Direction.DOWN;
		BlockPos surface = pos.relative(toSurface);
		return level.getBlockState(surface).isFaceSturdy(level, surface, toSurface.getOpposite())
				|| !ceiling && stepUnder(level, pos) != null; // A step of a staircase holds it up (2026-11-15).
	}

	/**
	 * Whether the block at {@code stairPos}, in direction {@code dir} from a floor wire, is a step it climbs (2026-11-15,
	 * the maintainer: "make wires and bundles cleanly run up stairs"): a straight, right-way-up stair rising away from
	 * the wire. Its face towards the wire is only half a block high, so it is no wall to run up; the cable follows the
	 * step instead ({@link CableRoutes}: up the riser, along the tread, up the next riser) to the wire on top.
	 */
	public static boolean isStepUp(BlockGetter level, BlockPos stairPos, Direction dir) {
		if(!dir.getAxis().isHorizontal())
			return false;
		BlockState stair = level.getBlockState(stairPos);
		return stair.getBlock() instanceof net.minecraft.world.level.block.StairBlock
				&& stair.getValue(net.minecraft.world.level.block.StairBlock.HALF) == net.minecraft.world.level.block.state.properties.Half.BOTTOM
				&& stair.getValue(net.minecraft.world.level.block.StairBlock.SHAPE) == net.minecraft.world.level.block.state.properties.StairsShape.STRAIGHT
				&& stair.getValue(net.minecraft.world.level.block.StairBlock.FACING) == dir;
	}

	/** The way the step under a floor wire at {@code pos} rises ({@link #isStepUp}), or null if it is not on one. */
	@Nullable
	public static Direction stepUnder(BlockGetter level, BlockPos pos) {
		BlockState below = level.getBlockState(pos.below());
		if(!(below.getBlock() instanceof net.minecraft.world.level.block.StairBlock))
			return null;
		Direction rise = below.getValue(net.minecraft.world.level.block.StairBlock.FACING);
		return isStepUp(level, pos.below(), rise) ? rise : null;
	}

	/**
	 * -1, 0 or 1: the side on {@code axis} that the cable joined to {@code pos} through {@code first}, its opposite, up
	 * or down keeps to by its own walls (0 if none does, or they disagree).
	 */
	private static int followSign(BlockGetter level, BlockPos pos, List<BlockState> strands, Direction first, Direction.Axis axis) {
		int sign = 0;
		// The cable above and below counts on both axes: where a run up a wall reaches a block whose wall has ended,
		// it turns towards its next wall along the top of the one it came up.
		for(Direction dir : new Direction[] { first, first.getOpposite(), Direction.UP, Direction.DOWN }) {
			boolean linked = false;
			for(BlockState strand : strands)
				linked |= strand.getValue(PROPERTY_BY_DIRECTION.get(dir));
			BlockPos next = pos.relative(dir);
			List<BlockState> there = linked ? Strand.statesAt(level, next) : List.of();
			if(there.isEmpty())
				continue;
			WireLook.Lateral theirs = wallShift(level, next, there, 1.0D, false);
			int s = (int)Math.signum(axis == Direction.Axis.X ? theirs.x() : theirs.z());
			if(s == 0)
				continue;
			if(sign != 0 && sign != s)
				return 0;
			sign = s;
		}
		return sign;
	}

	/** "Up" for a wire: away from the floor it lies on, or down for one on a ceiling. */
	public static Direction up(boolean ceiling) {
		return ceiling ? Direction.DOWN : Direction.UP;
	}

	private static BlockPos above(BlockPos pos, boolean ceiling) {
		return pos.relative(up(ceiling));
	}

	private static BlockPos below(BlockPos pos, boolean ceiling) {
		return pos.relative(up(ceiling).getOpposite());
	}

	/** The connection property that points "up" (see {@link #up}) and the one that points "down". */
	private static BooleanProperty upLink(boolean ceiling) {
		return PROPERTY_BY_DIRECTION.get(up(ceiling));
	}

	private static BooleanProperty downLink(boolean ceiling) {
		return PROPERTY_BY_DIRECTION.get(up(ceiling).getOpposite());
	}

	/** See {@link #CLIMB}. */
	public enum Climb implements StringRepresentable {
		NONE, ONE, BOTH;

		@Override
		public @NotNull String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public static final Map<Direction, BooleanProperty> PROPERTY_BY_DIRECTION = Maps.newEnumMap(ImmutableMap.of(
			Direction.NORTH, NORTH, Direction.EAST, EAST,
			Direction.SOUTH, SOUTH, Direction.WEST, WEST,
			Direction.UP, UP, Direction.DOWN, DOWN));

	/** A horizontal side of the block, or none. */
	public enum Edge implements StringRepresentable {
		NONE(null), NORTH(Direction.NORTH), EAST(Direction.EAST), SOUTH(Direction.SOUTH), WEST(Direction.WEST);

		@Nullable
		private final Direction direction;

		Edge(@Nullable Direction direction) {
			this.direction = direction;
		}

		@Nullable
		public Direction direction() {
			return direction;
		}

		public static Edge of(@Nullable Direction direction) {
			if(direction == null)
				return NONE;
			return switch(direction) {
				case NORTH -> NORTH;
				case EAST -> EAST;
				case SOUTH -> SOUTH;
				case WEST -> WEST;
				default -> NONE;
			};
		}

		@Override
		public @NotNull String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	private static final double SHAPE_PADDING = 1.0D; // The cable with 1 px either side: enough to click, tight enough to read as the cable.

	/** The outline pieces of a cable {@code w} pixels square, centred on the middle of the block (see tools/wire_assets.py). */
	private record Pieces(VoxelShape middle, VoxelShape vertical, Map<Direction, VoxelShape> stubs, Map<Direction, VoxelShape> edges, Map<Direction, VoxelShape> corners) {
		static Pieces of(double w) {
			double lo = 8.0D - w / 2.0D, hi = 8.0D + w / 2.0D, h = w / 2.0D;
			Map<Direction, VoxelShape> stubs = new HashMap<>(), edges = new HashMap<>(), corners = new HashMap<>();
			corners.put(Direction.NORTH, makePaddedBox(lo, 0.0D, 0.0D, hi, w, h));
			corners.put(Direction.SOUTH, makePaddedBox(lo, 0.0D, 16.0D - h, hi, w, 16.0D));
			corners.put(Direction.WEST, makePaddedBox(0.0D, 0.0D, lo, h, w, hi));
			corners.put(Direction.EAST, makePaddedBox(16.0D - h, 0.0D, lo, 16.0D, w, hi));
			stubs.put(Direction.NORTH, makePaddedBox(lo, 0.0D, 0.0D, hi, w, lo));
			stubs.put(Direction.SOUTH, makePaddedBox(lo, 0.0D, hi, hi, w, 16.0D));
			stubs.put(Direction.WEST, makePaddedBox(0.0D, 0.0D, lo, lo, w, hi));
			stubs.put(Direction.EAST, makePaddedBox(hi, 0.0D, lo, 16.0D, w, hi));
			// The vertical run along an edge, floor to ceiling (it straddles the face; only the half inside the block counts).
			edges.put(Direction.NORTH, makePaddedBox(lo, 0.0D, 0.0D, hi, 16.0D, h));
			edges.put(Direction.SOUTH, makePaddedBox(lo, 0.0D, 16.0D - h, hi, 16.0D, 16.0D));
			edges.put(Direction.WEST, makePaddedBox(0.0D, 0.0D, lo, h, 16.0D, hi));
			edges.put(Direction.EAST, makePaddedBox(16.0D - h, 0.0D, lo, 16.0D, 16.0D, hi));
			return new Pieces(makePaddedBox(lo, 0.0D, lo, hi, w, hi), makePaddedBox(lo, w, lo, hi, 16.0D, hi), stubs, edges, corners);
		}
	}

	private static final Map<Double, Pieces> PIECES = new ConcurrentHashMap<>();

	/** How thick the cable is drawn, pixels: power and data wire 1, coax 2 (thin hookup wire against fat RG-8, so they tell apart however dyed). */
	public double width() {
		return isCoax() ? 2.0D : 1.0D;
	}

	/** True for coax of any colour (not power wire, data wire or a passthrough). */
	public boolean isCoax() {
		return !isPower && !isData && !conductsAll();
	}

	public WireBlock(Properties properties, boolean isPower, boolean isWaterproof) {
		this(properties, isPower, isWaterproof, null);
	}

	/** {@code colour} for dyed coax (null for plain): see {@link #joins}. */
    @SuppressWarnings("this-escape")
	public WireBlock(Properties properties, boolean isPower, boolean isWaterproof, @Nullable net.minecraft.world.item.DyeColor colour) {
		this(properties, isPower, false, isWaterproof, colour);
	}

	/** The data wire: {@code isData} true, {@code isPower} false. */
	public static WireBlock data(Properties properties) {
		return data(properties, null);
	}

	/** Data wire dyed {@code colour} (null for plain): see {@link #joins}. */
	public static WireBlock data(Properties properties, @Nullable net.minecraft.world.item.DyeColor colour) {
		return new WireBlock(properties, false, true, false, colour);
	}

    @SuppressWarnings("this-escape")
	protected WireBlock(Properties properties, boolean isPower, boolean isData, boolean isWaterproof, @Nullable net.minecraft.world.item.DyeColor colour) {
		super(properties);
		this.colour = colour;
		// trySetValue: a subclass may define fewer properties (the passthrough only has the six connections).
		registerDefaultState(defaultBlockState()
				.trySetValue(BlockStateProperties.WATERLOGGED, false)
				.trySetValue(NORTH, false).trySetValue(EAST, false)
				.trySetValue(SOUTH, false).trySetValue(WEST, false)
				.trySetValue(UP, false).trySetValue(DOWN, false)
				.trySetValue(HUG, Edge.NONE).trySetValue(CLIMB, Climb.NONE).trySetValue(CEILING, false));
		this.isPower = isPower;
		this.isData = isData;
        this.isWaterproof = isWaterproof;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN, HUG, CLIMB, CEILING, BlockStateProperties.WATERLOGGED);
	}

	/**
	 * The state this kind's strands start from: the default state, or for a colour ({@link DyedWireBlock}, which has no
	 * properties of its own) a {@link VirtualWireState} over the plain wire's.
	 */
	public BlockState wireDefault() {
		return defaultBlockState();
	}

	/**
	 * A lone dyed wire keeps its colour here (1.14): made when a {@link VirtualWireState} is put in the world
	 * ({@link WireColours}); plain wire has none. On the client every wire that could be dyed gets one, empty until the
	 * server's data fills it (2026-11-28): the client makes a chunk's block entities from the blocks before reading
	 * their data, and a wire that made none there lost its colour, drawn plain (and lined up as plain) after a reload.
	 */
	@Nullable
	@Override
	public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
		if(!WireColours.hasColours(this))
			return null;
		net.minecraft.world.item.DyeColor colour = WireColours.pendingColour(pos);
		return colour == null && !WireColours.onClientThread() ? null : new com.arrl.radiocraft.common.blockentities.WireColourBlockEntity(pos, state, colour);
	}

	@Nullable
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		if(!wireDefault().hasProperty(CEILING))
			return getBlockState(context.getLevel(), context.getClickedPos());
		return getBlockState(context.getLevel(), context.getClickedPos(), placesOnCeiling(context));
	}

	/**
	 * A wire hangs from the ceiling when placed against the underside of a block, when it carries on sideways from a
	 * wire that hangs, or when there is a ceiling above it but no floor under it.
	 */
	private static boolean placesOnCeiling(BlockPlaceContext context) {
		Direction face = context.getClickedFace();
		if(face == Direction.DOWN)
			return true;
		if(face == Direction.UP)
			return false;
		BlockGetter level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockPos against = pos.relative(face.getOpposite());
		if(Strand.isCable(level.getBlockState(against)))
			return Strand.isCeilingAt(level, against);
		BlockPos floor = pos.below(), ceiling = pos.above();
		return !level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP) && level.getBlockState(ceiling).isFaceSturdy(level, ceiling, Direction.DOWN);
	}

	/**
	 * Calculate desired blockstate for a wire given its connections, the walls around it and the fluid at its location,
	 * keeping whether the wire already there hangs from the ceiling.
	 */
	public BlockState getBlockState(BlockGetter level, BlockPos pos) {
		return getBlockState(level, pos, Strand.isCeilingAt(level, pos));
	}

	/** As {@link #getBlockState(BlockGetter, BlockPos)}, for a wire on the floor or hanging from the ceiling. */
	public BlockState getBlockState(BlockGetter level, BlockPos pos, boolean ceiling) {
		BlockState state = wireDefault()
				.setValue(BlockStateProperties.WATERLOGGED, level.getFluidState(pos).getType() == Fluids.WATER)
				.trySetValue(CEILING, ceiling);

		for(Direction direction : Direction.values())
			state = state.setValue(PROPERTY_BY_DIRECTION.get(direction), canConnectTo(level, pos.relative(direction)));
		if(state.hasProperty(CEILING) && settledCeiling(level, pos, state, ceiling) != ceiling) {
			ceiling = !ceiling;
			state = state.setValue(CEILING, ceiling);
		}
		if(state.hasProperty(CEILING) && !ceiling && hangsForSupport(level, pos, state)) {
			ceiling = true;
			state = state.setValue(CEILING, true);
		}
		Direction arrive = arrival(level, pos, state);

		// A climb if there is one, trying the edge the run from below is already on first so the cable keeps its line.
		for(Direction dir : wallOrder(Edge.of(arrive))) {
			if(canClimb(level, pos, dir, ceiling)) {
				Direction back = dir.getOpposite();
				boolean climbBack = canClimb(level, pos, back, ceiling) && sameKindState(level, above(pos.relative(back), ceiling)) != null;
				return state.setValue(HUG, Edge.of(dir)).setValue(CLIMB, climbBack ? Climb.BOTH : Climb.ONE);
			}
		}
		return state.setValue(HUG, Edge.of(wallSide(level, pos, state, arrive))).setValue(CLIMB, Climb.NONE);
	}

	/**
	 * {@link #HUG} for a wire that does not climb: the edge its run up follows ({@link #hugEdge}), or for a wire with no
	 * run up, the side wall it keeps to on the level (2026-11-11, {@link WireLook#lie}). Cable already laid keeps its
	 * wall while the wall is there, so laying more next to it never moves it (maintainer); else it takes the edge the
	 * run from below comes up on, then the wall the cable it joins keeps to, then the first wall clockwise from north.
	 */
	@Nullable
	private Direction wallSide(BlockGetter level, BlockPos pos, BlockState state, @Nullable Direction arrive) {
		if(state.getValue(upLink(isCeiling(state))))
			return hugEdge(level, pos, state, arrive);
		List<BlockState> strands = sideWallKinds(level, pos, state);
		BlockState current = Strand.stateOf(level, pos, this);
		Direction kept = current != null && current.hasProperty(HUG) ? current.getValue(HUG).direction() : null;
		if(kept != null && isSideWall(level, pos, kept, strands))
			return kept;
		if(arrive != null && isSideWall(level, pos, arrive, strands))
			return arrive;
		for(Direction dir : Direction.Plane.HORIZONTAL) {
			if(!state.getValue(PROPERTY_BY_DIRECTION.get(dir)))
				continue;
			BlockState there = sameKindState(level, pos.relative(dir));
			Direction theirs = there == null || !there.hasProperty(HUG) ? null : there.getValue(HUG).direction();
			if(theirs != null && theirs.getAxis() != dir.getAxis() && isSideWall(level, pos, theirs, strands))
				return theirs;
		}
		for(Direction dir : Direction.Plane.HORIZONTAL)
			if(isSideWall(level, pos, dir, strands))
				return dir;
		return null;
	}

	/** {@code state} with the other strands of a bundle at {@code pos}: what may not be a wall to any of them. */
	private List<BlockState> sideWallKinds(BlockGetter level, BlockPos pos, BlockState state) {
		List<BlockState> out = new ArrayList<>();
		out.add(state);
		for(BlockState strand : Strand.statesAt(level, pos))
			if(strand.getBlock() != this)
				out.add(strand);
		return out;
	}

	/**
	 * Whether the wire in {@code state} (its connections worked out) at {@code pos} should hang from the ceiling, from
	 * {@code ceiling}, whether it hangs now: a cable joined sideways only to cable of its kind on the other level (a
	 * hanging one beside floor wire, say) goes over to that level, since a floor wire and a hanging one side by side
	 * cannot meet. Up and down links do not count: a run up a wall may turn onto a ceiling at its top.
	 */
	private boolean settledCeiling(BlockGetter level, BlockPos pos, BlockState state, boolean ceiling) {
		// Plugged into a device under it (a cable on a battery), it lies on that device whatever its neighbours do: else
		// one laid or rebuilt beside it first, hanging, turned it over for good (2026-11-14, the maintainer's house).
		BlockPos below = pos.below();
		BlockState under = level.getBlockState(below);
		if(state.getValue(DOWN) && !under.isAir() && !Strand.isCable(under))
			return false;
		int hanging = 0, floor = 0;
		for(Direction dir : Direction.Plane.HORIZONTAL) {
			if(!state.getValue(PROPERTY_BY_DIRECTION.get(dir)))
				continue;
			BlockState there = sameKindState(level, pos.relative(dir));
			if(there == null || !there.hasProperty(CEILING))
				continue;
			if(isCeiling(there))
				hanging++;
			else
				floor++;
		}
		if(ceiling && floor > 0 && hanging == 0)
			return false;
		if(!ceiling && hanging > 0 && floor == 0)
			return true;
		return ceiling;
	}

	/**
	 * Whether a floor wire in {@code state} at {@code pos} should hang from the ceiling instead because nothing else
	 * holds it (2026-11-11): no floor under it, a ceiling over it, no wall beside it, no run up or down, and not joined
	 * to floor cable that lies on a floor, keeps to a wall, or has no ceiling to follow us onto (it could not meet that
	 * cable from up there). So a run
	 * carried on under a block from the top of a run up a wall goes onto the ceiling; the wire at the top of the run
	 * then follows it there ({@link #settledCeiling}) and turns down the wall. A bundle's strands are left as they are.
	 */
	private boolean hangsForSupport(BlockGetter level, BlockPos pos, BlockState state) {
		BlockState here = level.getBlockState(pos);
		if(state.getValue(UP) || state.getValue(DOWN) || (Strand.isCable(here)
				&& !(here.getBlock() instanceof WireBlock wire && WireColours.kindAt(level, pos, wire) == this)))
			return false; // A bundle, or a strand being laid in with another cable: they keep the level they share.
		BlockPos roof = pos.above();
		if(supported(level, pos, false) || !level.getBlockState(roof).isFaceSturdy(level, roof, Direction.DOWN))
			return false;
		List<BlockState> self = List.of(state);
		for(Direction dir : Direction.Plane.HORIZONTAL) {
			if(isSideWall(level, pos, dir, self))
				return false;
			if(!state.getValue(PROPERTY_BY_DIRECTION.get(dir)))
				continue;
			BlockPos next = pos.relative(dir);
			BlockState there = sameKindState(level, next);
			if(there == null || isCeiling(there) || there.getValue(UP) || there.getValue(DOWN))
				continue;
			BlockPos theirRoof = next.above();
			if(supported(level, next, false) || !level.getBlockState(theirRoof).isFaceSturdy(level, theirRoof, Direction.DOWN))
				return false; // It lies on a floor, or could not follow us up (nothing over it to hang from).
			for(Direction side : Direction.Plane.HORIZONTAL)
				if(isSideWall(level, next, side, List.of(there)))
					return false;
		}
		return true;
	}

	/**
	 * The look of the wire at {@code pos} in {@code state}: the stored climb and hugged edge, plus the edge a run
	 * from below arrives on and how the run up ends, both worked out from the neighbours. Called by the client model
	 * while a chunk is drawn (with a render region as {@code level}) and by the hitbox.
	 */
	public WireLook.Look look(BlockGetter level, BlockPos pos, BlockState state) {
		if(!state.hasProperty(HUG))
			return WireLook.Look.NONE;
		Direction hug = runEdge(state); // HUG on a wire with no run up is only the wall it keeps to (2026-11-11).
		Climb climb = state.getValue(CLIMB);
		boolean ceiling = isCeiling(state);
		WireLook.End end = WireLook.End.NONE;
		if(hug != null && climb != Climb.NONE)
			end = sameKindState(level, above(pos.relative(hug), ceiling)) != null ? WireLook.End.CLIMB_WIRE : WireLook.End.CLIMB_DEVICE;
		else if(hug != null) {
			BlockPos abovePos = above(pos, ceiling);
			if(sameKindState(level, abovePos) == null && canConnectTo(level, abovePos))
				// The run up the edge ends at a device above: turn in to its middle; or, for a device on the very wall
				// it runs up (a fire alarm box), go straight on into it: the device draws the rest (2026-11-11).
				end = isData && deviceWall(level, abovePos) == hug || mountWall(level, abovePos) == hug ? WireLook.End.NONE : WireLook.End.UP_DEVICE;
		}
		Direction arrive = arrival(level, pos, state);
		int hugReach = hug == null ? 0 : beamReach(level, pos.relative(hug));
		int backReach = hug != null && climb == Climb.BOTH ? beamReach(level, pos.relative(hug.getOpposite())) : 0;
		int arriveReach = arrive == null ? 0 : arrivalReach(level, pos, state, arrive);
		// The run up the hugged edge, at the bottom and top faces of the block (world): where it carries on into the
		// block beyond, both blocks take the larger of their two walls' reaches there, so a run beside a lattice leg
		// (beam, gap, beam) keeps a straight line against the steel; at an end it takes this block's wall.
		int reachBottom = hug == null ? 0 : runReach(level, pos, hug, Direction.DOWN, hugReach);
		int reachTop = hug == null ? 0 : runReach(level, pos, hug, Direction.UP, hugReach);
		Direction feed = null;
		int feedSide = 0;
		if(isCoax())
			for(Direction dir : Direction.Plane.HORIZONTAL)
				if(state.getValue(PROPERTY_BY_DIRECTION.get(dir))) {
					Integer side = hornFeedSide(level, pos, dir);
					if(side != null) {
						feed = dir;
						feedSide = side;
						break;
					}
				}
		int stubs = 0, drops = 0, dropEnds = 0;
		for(Direction dir : Direction.Plane.HORIZONTAL)
			if(ceiling && dir != hug && state.getValue(PROPERTY_BY_DIRECTION.get(dir)) && floorDevice(level, pos.relative(dir))) {
				drops |= 1 << dir.get2DDataValue();
				dropEnds = WireLook.Look.withDropEnd(dropEnds, dir, connectorHeight(level, pos.relative(dir)));
			}
		for(Direction dir : Direction.Plane.HORIZONTAL)
			if(dir != hug && dir != arrive && state.getValue(PROPERTY_BY_DIRECTION.get(dir))) {
				int set = turnsOutTowards(level, pos.relative(dir), dir.getOpposite());
				if(set > 0)
					stubs = WireLook.Look.withStub(stubs, dir, -set);
				else if(!isCeiling(state) || (drops >> dir.get2DDataValue() & 1) != 0) { // Or dropping to it: in to its body.
					int inset = deviceInset(level, pos.relative(dir), dir.getOpposite());
					if(inset > 0) // A device whose body is set back in its block: the stub runs in to meet it (2026-11-09).
						stubs = WireLook.Look.withStub(stubs, dir, inset);
				}
			}
		return new WireLook.Look(hug, arrive, end, climb == Climb.BOTH, hugReach, arriveReach, backReach, feed, feedSide, reachBottom, reachTop, stubs, drops, dropEnds);
	}

	/**
	 * Where a drop from the ceiling plugs into a floor device, pixels up from the floor: halfway up its body, at least
	 * the cable's width (2026-11-14, the maintainer: the drop ran down a radio's back all the way to the desk); an
	 * antenna at its foot, where its feed is (0).
	 */
	private int connectorHeight(BlockGetter level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if(isAntenna(level, pos))
			return 0;
		net.minecraft.world.phys.shapes.VoxelShape shape = state.getShape(level, pos);
		if(shape.isEmpty())
			return 0;
		double top = shape.max(Direction.Axis.Y) * 16.0D;
		return (int)Math.max(Math.ceil(width()), Math.round(top / 2.0D));
	}

	/**
	 * True for a device (not cable) at {@code pos} standing low on its floor: a radio on a desk, not one hung from the
	 * ceiling or on a wall, and not a tall one a ceiling wire meets near its top anyway. A ceiling wire linked to it
	 * drops down its face to meet it ({@link WireLook.Look#drops}, 2026-11-13).
	 */
	public static boolean floorDevice(BlockGetter level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if(state.isAir() || Strand.isCable(state) || state.getBlock() instanceof WireBlock)
			return false;
		if(state.hasProperty(com.arrl.radiocraft.common.blocks.radios.RadioBlock.CEILING) && state.getValue(com.arrl.radiocraft.common.blocks.radios.RadioBlock.CEILING))
			return false;
		if(WallMount.onWall(state))
			return false;
		net.minecraft.world.phys.shapes.VoxelShape shape = state.getShape(level, pos);
		if(shape.isEmpty())
			return false;
		net.minecraft.world.phys.AABB box = shape.bounds();
		return box.minY <= 0.25D && box.maxY <= 0.9375D; // Short of the ceiling a hanging cable runs at: it must come down to meet it.
	}

	/**
	 * The reach of the run up edge {@code hug} at the {@code face} (up or down) of the block at {@code pos}: if the run
	 * carries on across it (linked, and the cable there runs on the same edge), the larger of the two blocks' walls;
	 * else this block's own ({@code own}).
	 */
	private int runReach(BlockGetter level, BlockPos pos, Direction hug, Direction face, int own) {
		BlockState here = sameKindState(level, pos);
		if(here == null || !here.getValue(PROPERTY_BY_DIRECTION.get(face)))
			return own;
		BlockPos next = pos.relative(face);
		BlockState there = sameKindState(level, next);
		if(there == null || runEdge(there) != hug)
			return own;
		return Math.max(own, beamReach(level, next.relative(hug)));
	}

	/**
	 * If the block on side {@code dir} of a wire at {@code pos} is a microwave horn's base, how far to the side of the
	 * wire's line its feed is, in pixels (along x for north or south, z for east or west): the feed is where the four
	 * base blocks meet, under the throat. Null for anything else.
	 */
	@Nullable
	public static Integer hornFeedSide(BlockGetter level, BlockPos pos, Direction dir) {
		BlockPos hornPos = pos.relative(dir);
		BlockState horn = level.getBlockState(hornPos);
		if(!(horn.getBlock() instanceof MicrowaveHornBlock) || horn.getValue(MicrowaveHornBlock.PART_Y) != 0)
			return null;
		double[] feed = MicrowaveHornBlock.feedXZ(MicrowaveHornBlock.originOf(horn, hornPos), horn.getValue(MicrowaveHornBlock.FACING));
		double lateral = dir.getAxis() == Direction.Axis.Z ? feed[0] - (pos.getX() + 0.5D) : feed[1] - (pos.getZ() + 0.5D);
		return (int)Math.round(lateral * 16.0D);
	}

	/**
	 * Pixels from the face of the block at {@code wallPos} to the steel of the tower beam there (8 minus half its
	 * width), which a cable running up it is drawn out against; 0 for anything else (a solid wall: the face itself).
	 */
	public static int beamReach(BlockGetter level, BlockPos wallPos) {
		BlockState wall = level.getBlockState(wallPos);
		if(wall.getBlock() instanceof com.arrl.radiocraft.common.blocks.antennas.AntennaPoleBlock)
			return 7; // An antenna pole, 2 px thick: coax beside it clings to it (2026-11-18).
		return wall.getBlock() instanceof TowerBeamBlock beam ? 8 - beam.getWidth() / 2 : 0;
	}

	/** A tower beam or an antenna pole: a cable beside it runs up against the metal, not the block's face. */
	public static boolean isMast(BlockState state) {
		return state.getBlock() instanceof TowerBeamBlock || state.getBlock() instanceof com.arrl.radiocraft.common.blocks.antennas.AntennaPoleBlock;
	}

	/**
	 * How far out the run from below sits where it comes in on edge {@code arrive} ({@link WireLook.Look#arriveReach}):
	 * the wire below ran up a beam on that side, or a climber beside the beam under us ran up it (set back into this
	 * block, so negative). Only blocks next to the ones below us, so a redraw of the blocks around a change covers it.
	 */
	private int arrivalReach(BlockGetter level, BlockPos pos, BlockState state, Direction arrive) {
		boolean ceiling = isCeiling(state);
		BlockPos below = below(pos, ceiling);
		if(state.getValue(downLink(ceiling)) && sameKindState(level, below) != null) // Where it crosses the face: the larger wall.
			return Math.max(beamReach(level, below.relative(arrive)), beamReach(level, pos.relative(arrive)));
		return -beamReach(level, below);
	}

	/**
	 * The six connections of {@code state} as {@link WireLook} sees them: for a wire on a ceiling, up and down swapped,
	 * since its look is drawn upside down.
	 */
	public static Set<Direction> lookConnections(BlockState state) {
		Set<Direction> out = connected(state);
		if(isCeiling(state)) {
			boolean up = out.remove(Direction.UP), down = out.remove(Direction.DOWN);
			if(up)
				out.add(Direction.DOWN);
			if(down)
				out.add(Direction.UP);
		}
		return out;
	}

	/** The six connections of {@code state} as a set. */
	public static Set<Direction> connected(BlockState state) {
		Set<Direction> out = java.util.EnumSet.noneOf(Direction.class);
		for(Direction dir : Direction.values())
			if(state.getValue(PROPERTY_BY_DIRECTION.get(dir)))
				out.add(dir);
		return out;
	}

	/** The four sides, with {@code first} (if any) ahead of the others. */
	private static List<Direction> wallOrder(Edge first) {
		List<Direction> order = new ArrayList<>(4);
		if(first.direction() != null)
			order.add(first.direction());
		for(Direction dir : Direction.Plane.HORIZONTAL)
			if(!order.contains(dir))
				order.add(dir);
		return order;
	}

	/**
	 * Where a run from below comes into this block: the edge the wire below follows, or the side a climber at the
	 * foot of the block below-diagonal comes up on. Null for the middle or no run from below.
	 */
	@Nullable
	private Direction arrival(BlockGetter level, BlockPos pos, BlockState state) {
		boolean ceiling = isCeiling(state);
		BlockState below = sameKindState(level, below(pos, ceiling));
		if(state.getValue(downLink(ceiling)) && below != null) {
			if(isCeiling(below) == ceiling)
				return runEdge(below);
			// A floor wire and a ceiling wire joined end to end (a ceiling run turning up a wall, say): one run between
			// them, on the edge either of them hugs, so each turns its corner on that edge with no stub to the middle.
			Direction shared = runEdge(below);
			return shared != null ? shared : runEdge(state);
		}
		if(isData && !ceiling && state.getValue(DOWN)) { // Down to a wall-mounted device: the run comes down its wall (2026-11-11).
			Direction wall = deviceWall(level, pos.below());
			if(wall != null)
				return wall;
		}
		for(Direction dir : Direction.Plane.HORIZONTAL)
			if(climbsTowards(level, below(pos.relative(dir), ceiling), dir.getOpposite(), ceiling))
				return dir;
		return null;
	}

	/** The sides climbers of this kind come up to {@code pos} on (see {@link #arrival}), in the usual order. */
	private List<Direction> climbers(BlockGetter level, BlockPos pos, boolean ceiling) {
		List<Direction> out = new ArrayList<>(1);
		for(Direction dir : Direction.Plane.HORIZONTAL)
			if(climbsTowards(level, below(pos.relative(dir), ceiling), dir.getOpposite(), ceiling))
				out.add(dir);
		return out;
	}

	/** The wall a wall-mounted device at {@code pos} is on ({@link com.arrl.radiocraft.common.blocks.mesh.WallWired}), or null. */
	/**
	 * The wall a {@link WallMount} block at {@code pos} (an antenna or power switch on a wall) is fixed to, as a
	 * direction from it, or null: its connectors sit against that wall, so a run up to it keeps to the wall and goes
	 * straight in at the top, with no turn out to the middle of the block (2026-11-13).
	 */
	@Nullable
	private static Direction mountWall(BlockGetter level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return WallMount.onWall(state) ? state.getValue(WallMount.FACING).getOpposite() : null;
	}

	@Nullable
	private static Direction deviceWall(BlockGetter level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.getBlock() instanceof com.arrl.radiocraft.common.blocks.mesh.WallWired device ? device.wallBehind(state) : null;
	}

	/**
	 * {@link #lookConnections(BlockState)}, but a data wire running up (or coming up) a wall drops its link sideways to a
	 * device on that same wall: the device's own cable runs along the wall to it (2026-11-11). The link is drawn as one
	 * into the wall instead, so a run that ends there ends at the wall, not with a stub to the block's middle.
	 */
	public Set<Direction> lookConnections(BlockGetter level, BlockPos pos, BlockState state) {
		Set<Direction> out = lookConnections(state);
		if(state.hasProperty(HUG) && !state.getValue(downLink(isCeiling(state)))) {
			// A second climber (up the far side of a one-wide wall, 2026-11-11): a stub out to the edge it comes up on,
			// as to a neighbour. The first is the arrival, drawn as such.
			List<Direction> climbers = climbers(level, pos, isCeiling(state));
			for(int i = 1; i < climbers.size(); i++)
				out.add(climbers.get(i));
		}
		if(isCoax() && level.getBlockState(pos).getBlock() instanceof WireBundleBlock) // Coax only running past a device in a bundle draws no stub to it (2026-11-11).
			for(Strand strand : Strand.at(level, pos))
				if(strand.kind() == this && com.arrl.radiocraft.common.be_networks.WireUtils.passesDevicesBy(level, strand, state)) {
					out.removeIf(dir -> Strand.at(level, pos.relative(dir)).isEmpty() && !level.getBlockState(pos.relative(dir)).isAir());
					break;
				}
		if(!isData || isCeiling(state) || !state.hasProperty(HUG))
			return out;
		Direction hug = runEdge(state), arrive = null;
		for(Direction dir : Direction.Plane.HORIZONTAL) {
			if(!out.contains(dir))
				continue;
			Direction wall = deviceWall(level, pos.relative(dir));
			if(wall == null || wall.getAxis() == dir.getAxis())
				continue;
			if(arrive == null)
				arrive = arrival(level, pos, state);
			if(wall == hug || wall == arrive) {
				out.remove(dir);
				out.add(wall);
			}
		}
		return out;
	}

	/**
	 * The edge our run upwards (if any, and not a climb) follows: the edge the run from below is on, so the cable
	 * keeps its line; else the first solid wall; else null for up the middle.
	 */
	@Nullable
	private Direction hugEdge(BlockGetter level, BlockPos pos, BlockState state, @Nullable Direction arrive) {
		boolean ceiling = isCeiling(state);
		if(!state.getValue(upLink(ceiling)))
			return null;
		// Keep the line of the run from below, unless its wall has ended here and another side has one: then go over
		// to that wall rather than on up through the air (2026-11-11).
		if(arrive != null && (isWall(level, pos.relative(arrive), arrive.getOpposite()) || !anyWall(level, pos)))
			return arrive;
		if(isData && !ceiling) { // A run up to a wall-mounted device keeps to the device's wall (2026-11-11).
			Direction wall = deviceWall(level, pos.above());
			if(wall != null)
				return wall;
		}
		if(!ceiling) { // And to a switch on a wall (2026-11-13): its connector is at the wall.
			Direction wall = mountWall(level, pos.above());
			if(wall != null && isWall(level, pos.relative(wall), wall.getOpposite()))
				return wall;
		}
		// A floor wire and a ceiling wire running towards each other share the run: follow the edge the other is on.
		BlockState facing = sameKindState(level, above(pos, ceiling));
		if(facing != null && isCeiling(facing) != ceiling && runEdge(facing) != null)
			return runEdge(facing);
		// A run coming down its wall to a passthrough in that wall (2026-11-28, the maintainer's house: coax down the
		// outside wall into the house): it keeps to the wall down to the passthrough, instead of leaving it a block up to
		// come down through the air and back.
		if(facing != null && isCeiling(facing) == ceiling && runEdge(facing) != null
				&& level.getBlockState(pos.relative(runEdge(facing))).getBlock() instanceof WireBlock wall && wall.conductsAll()
				&& state.getValue(PROPERTY_BY_DIRECTION.get(runEdge(facing))))
			return runEdge(facing);
		// Of the solid walls around, prefer the one on the side the run leads to at the top, so the cable goes
		// straight up to the wire it joins instead of up the nearest wall and across.
		for(Direction dir : wallOrder(Edge.of(destinationSide(level, pos, ceiling))))
			if(isWall(level, pos.relative(dir), dir.getOpposite()))
				return dir;
		return arrive;
	}

	/** True if any side of {@code pos} is a wall a run up could follow ({@link #isWall}). */
	private boolean anyWall(BlockGetter level, BlockPos pos) {
		for(Direction dir : Direction.Plane.HORIZONTAL)
			if(isWall(level, pos.relative(dir), dir.getOpposite()))
				return true;
		return false;
	}

	/**
	 * The side the wire directly above leaves towards (its first horizontal connection), null if none. Only one block
	 * up: the client only redraws blocks next to a change, so a look must not depend on anything further away.
	 */
	@Nullable
	private Direction destinationSide(BlockGetter level, BlockPos pos, boolean ceiling) {
		BlockState above = sameKindState(level, above(pos, ceiling));
		if(above == null)
			return null;
		for(Direction dir : Direction.Plane.HORIZONTAL)
			if(above.getValue(PROPERTY_BY_DIRECTION.get(dir)))
				return dir;
		return null;
	}

	/**
	 * Something we can run a cable up: a face sturdy towards us, or a tower beam, and not something the wire links to
	 * instead.
	 */
	private boolean isWall(BlockGetter level, BlockPos wallPos, Direction faceTowardsUs) {
		if(canConnectTo(level, wallPos))
			return false;
		BlockState wall = level.getBlockState(wallPos);
		return isMast(wall) || wall.isFaceSturdy(level, wallPos, faceTowardsUs);
	}

	/**
	 * True if the block at {@code climberPos} is a wire of this kind climbing the wall in direction {@code towards},
	 * the same way up as {@code ceiling} (a floor wire climbs up, a ceiling wire down).
	 */
	public boolean climbsTowards(BlockGetter level, BlockPos climberPos, Direction towards, boolean ceiling) {
		BlockState state = sameKindState(level, climberPos);
		return state != null && isCeiling(state) == ceiling && climbsTowards(state, towards);
	}

	/** True if a wire in {@code state} climbs the wall in direction {@code towards} (its main climb or the second one). */
	public static boolean climbsTowards(BlockState state, Direction towards) {
		if(!state.hasProperty(CLIMB) || state.getValue(CLIMB) == Climb.NONE)
			return false;
		Direction hug = state.getValue(HUG).direction();
		return hug == towards || (state.getValue(CLIMB) == Climb.BOTH && hug != null && hug.getOpposite() == towards);
	}

	/** The blocks a climb in {@code state} links to: the top of the climbed wall, and of the opposite one for a second climb. */
	private static Set<BlockPos> climbTargets(BlockPos pos, BlockState state) {
		if(!state.hasProperty(CLIMB) || state.getValue(CLIMB) == Climb.NONE)
			return Set.of();
		Direction hug = state.getValue(HUG).direction();
		boolean ceiling = isCeiling(state);
		Set<BlockPos> out = new HashSet<>();
		out.add(above(pos.relative(hug), ceiling));
		if(state.getValue(CLIMB) == Climb.BOTH)
			out.add(above(pos.relative(hug.getOpposite()), ceiling));
		return out;
	}

	/**
	 * Whether a wire at {@code pos} climbs the block in {@code direction}: that block is a wall, a wire or device of
	 * our kind sits on top of it, and no wire of our kind sits directly above us (that one carries the run up
	 * instead, on the same edge).
	 */
	public boolean canClimb(BlockGetter level, BlockPos pos, Direction direction, boolean ceiling) {
		BlockPos wall = pos.relative(direction);
		if(!isWall(level, wall, direction.getOpposite()) && (ceiling || !isStepUp(level, wall, direction)))
			return false;
		BlockPos targetPos = above(wall, ceiling);
		BlockState target = sameKindState(level, targetPos);
		if(!canConnectTo(level, targetPos) || (target != null && isCeiling(target) != ceiling))
			return false; // Nothing to climb to, or a wire the other way up (it could not take the climb in).
		return sameKindState(level, above(pos, ceiling)) == null;
	}

	/** True if {@code other} is a wire this one runs on as (power with power, coax with coax of a colour that joins). */
	public boolean isSameKind(WireBlock other) {
		return !other.conductsAll() && other.isPower == isPower && other.isData == isData && joins(other);
	}

	/**
	 * The state of the wire of this kind at {@code pos}: the wire block there if it is one, or in a bundle the strand of
	 * exactly this kind, else the first strand of the same kind. Null if there is none.
	 */
	@Nullable
	public BlockState sameKindState(BlockGetter level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if(state.getBlock() instanceof WireBlock wire) {
			WireBlock kind = WireColours.kindAt(level, pos, wire);
			return isSameKind(kind) ? WireColours.strandAt(level, pos, state) : null;
		}
		if(!(state.getBlock() instanceof WireBundleBlock))
			return null;
		BlockState fallback = null;
		for(BlockState strand : Strand.statesAt(level, pos)) {
			WireBlock kind = (WireBlock)strand.getBlock();
			if(kind == this)
				return strand;
			if(fallback == null && isSameKind(kind))
				fallback = strand;
		}
		return fallback;
	}

	/**
	 * Get a {@link Set} of {@link Direction}s this block is connected to through its six neighbours. Prefer
	 * {@link #getLinks}, which includes the diagonal climb links.
	 */
	public Set<Direction> getConnections(BlockGetter level, BlockPos pos) {
		Set<Direction> out = new HashSet<>();

		BlockState state = level.getBlockState(pos);
		for(Direction dir : Direction.values())
			if(state.getValue(PROPERTY_BY_DIRECTION.get(dir)))
				out.add(dir);

		return out;
	}

	/**
	 * Every block this wire is linked to, with the side of that block the wire touches (which is what a device's
	 * network map is keyed by; for a linked wire the side is informational). Covers the six neighbours, the block on
	 * top of a climbed wall, and a climber at the foot of the block below-diagonal that comes up to us.
	 */
	public Map<BlockPos, Direction> getLinks(BlockGetter level, BlockPos pos, BlockState state) {
		Map<BlockPos, Direction> out = new LinkedHashMap<>();
		for(Direction dir : Direction.values()) {
			if(state.getValue(PROPERTY_BY_DIRECTION.get(dir)))
				out.put(pos.relative(dir), dir.getOpposite());
		}
		boolean ceiling = isCeiling(state);
		if(!state.getValue(downLink(ceiling))) // Not from the wire below, so from climbers: every one (both sides of a one-wide wall, 2026-11-11).
			for(Direction dir : climbers(level, pos, ceiling))
				out.put(below(pos.relative(dir), ceiling), dir);
		if(state.getValue(CLIMB) != Climb.NONE) {
			Direction hug = state.getValue(HUG).direction();
			BlockPos top = above(pos.relative(hug), ceiling);
			if(canConnectTo(level, top))
				out.put(top, hug.getOpposite());
			if(state.getValue(CLIMB) == Climb.BOTH) {
				BlockPos back = above(pos.relative(hug.getOpposite()), ceiling);
				if(canConnectTo(level, back))
					out.put(back, hug);
			}
		}
		return out;
	}

	public Map<BlockPos, Direction> getLinks(BlockGetter level, BlockPos pos) {
		return getLinks(level, pos, level.getBlockState(pos));
	}

	/**
	 * The cables of the given kinds that a device at {@code pos} is linked to: its six neighbours, any climber at the
	 * foot of a block below-diagonal that climbs up to it, and any ceiling wire above-diagonal that climbs down to it.
	 * A bundle counts if any of its strands is of one of the kinds. The value is the side of the device the wire touches.
	 */
	public static Map<BlockPos, Direction> wireLinksAround(BlockGetter level, BlockPos pos, Set<WireBlock> wires) {
		Map<BlockPos, Direction> out = new LinkedHashMap<>();
		for(Direction dir : Direction.values()) {
			BlockPos next = pos.relative(dir);
			for(Strand strand : Strand.at(level, next))
				if(wires.contains(strand.kind())) {
					out.put(next, dir);
					break;
				}
			if(dir.getAxis().isHorizontal()) {
				for(boolean ceiling : new boolean[] { false, true }) {
					BlockPos foot = below(next, ceiling); // Below-diagonal for a floor climber, above for a ceiling one.
					for(BlockState footState : Strand.statesAt(level, foot))
						if(wires.contains((WireBlock)footState.getBlock()) && isCeiling(footState) == ceiling && climbsTowards(footState, dir.getOpposite())) {
							out.put(foot, dir);
							break;
						}
				}
			}
		}
		return out;
	}

	@Override
	public @NotNull FluidState getFluidState(BlockState state) {
		return state.hasProperty(BlockStateProperties.WATERLOGGED) && state.getValue(BlockStateProperties.WATERLOGGED) ? // A dyed block's own state has none.
				Fluids.WATER.getSource(false) : super.getFluidState(state);
	}

	/** True if this wire, in {@code state}, links two or more blocks, i.e. it actually joins something. */
	public boolean checkMultipleSides(Level level, BlockPos pos, BlockState state) {
		return getLinks(level, pos, state).size() >= 2;
	}

	/** What counts as a connection on this wire's networks. */
	public Predicate<BENetworkObject> connectionPredicate() {
		return isPower ? no -> no instanceof com.arrl.radiocraft.api.benetworks.PowerMember : no -> no instanceof ICoaxNetworkObject;
	}

	/** New-network factory for this wire's networks. */
	public Supplier<BENetwork> networkSupplier() {
		return isPower ? PowerBENetwork::new : BENetwork::new;
	}

	/** The wire blocks a run of this kind can pass through. */
	public WireBlock[] networkWires() {
		return isPower ? WireUtils.powerWires() : WireUtils.coaxWires();
	}

	@Override
	public void onPlace(@NotNull BlockState state, Level level, @NotNull BlockPos pos, @NotNull BlockState oldState, boolean isMoving) {
		if(level.isClientSide)
			return;
		if(oldState.is(this))
			return; // A change of shape (or of colour, which WireColours deals with).
		WireBlock kind = WireColours.kindAt(level, pos, this); // A colour being put here is pending until its block entity is made.
		kind.strandPlaced(level, pos, WireColours.strandState(kind, state));
	}

	/** The network bookkeeping for a strand of this kind that has just appeared at {@code pos} (as a block or in a bundle). */
	public void strandPlaced(Level level, BlockPos pos, BlockState state) {
		if(isData) {
			com.arrl.radiocraft.common.be_networks.DataWire.changed(level, pos); // No network: what it links is walked when asked.
			return;
		}
		if(checkMultipleSides(level, pos, state)) // Only bother running merge if this wire is actually connecting things.
			WireUtils.mergeNetworks(level, new Strand(pos, this), connectionPredicate(), networkSupplier(), networkWires());
		if(isPower && level instanceof ServerLevel serverLevel)
			WireFaults.check(serverLevel, pos); // Shorted, wet, or an open end in the rain.
	}

	/** A lone dyed wire drops its colour's item (the block in the world is the plain wire's, 1.14). */
	@Override
	protected @NotNull List<ItemStack> getDrops(@NotNull BlockState state, net.minecraft.world.level.storage.loot.LootParams.@NotNull Builder params) {
		List<ItemStack> drops = super.getDrops(state, params);
		if(!(params.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY)
				instanceof com.arrl.radiocraft.common.blockentities.WireColourBlockEntity entity) || entity.colour() == null)
			return drops;
		Item plain = asItem(), dyed = WireColours.kind(this, entity.colour()).asItem();
		List<ItemStack> out = new ArrayList<>(drops.size());
		for(ItemStack stack : drops)
			out.add(stack.is(plain) ? new ItemStack(dyed, stack.getCount()) : stack);
		return out;
	}

	/** Picking a lone dyed wire gives its colour's item. */
	@Override
	public @NotNull ItemStack getCloneItemStack(@NotNull BlockState state, net.minecraft.world.phys.HitResult target, @NotNull net.minecraft.world.level.LevelReader level,
			@NotNull BlockPos pos, net.minecraft.world.entity.player.Player player) {
		return new ItemStack(WireColours.kindAt(level, pos, this).asItem());
	}

	/** Power wire ticks now and then to notice rain on an open end, or faults again after a restart (see WireFaults). */
	@Override
	protected boolean isRandomlyTicking(@NotNull BlockState state) {
		return isPower;
	}

	@Override
	protected void randomTick(@NotNull BlockState state, @NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull RandomSource random) {
		WireFaults.check(level, pos);
	}

	@Override
	public void onRemove(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, BlockState newState, boolean isMoving) {
		if(newState.is(this))
			return; // A change of shape (or of colour, which WireColours deals with): the colour's block entity stays.
		// Another cable joining it makes a bundle, and this one carries on as a strand of it (see WireBundleBlock#add).
		if(!level.isClientSide && !(newState.getBlock() instanceof WireBundleBlock)) {
			WireBlock kind = WireColours.kindAt(level, pos, this);
			kind.strandRemoved(level, pos, WireColours.strandState(kind, state), Set.of(new Strand(pos, kind)));
		}
		super.onRemove(state, level, pos, newState, isMoving); // Takes a lone dyed wire's colour block entity with it.
	}

	/**
	 * The network bookkeeping for a strand of this kind that was at {@code pos} in {@code state} and is gone, with
	 * every strand gone at the same time in {@code gone} (the walk must not pass through any of them).
	 */
	public void strandRemoved(Level level, BlockPos pos, BlockState state, Set<Strand> gone) {
		if(isData) {
			com.arrl.radiocraft.common.be_networks.DataWire.changed(level, pos);
			return;
		}
		// The old state: the strand is already gone. As the walk saw it: not to devices it only ran past (2026-11-11).
		Map<BlockPos, Direction> links = WireUtils.walkLinks(level, new Strand(pos, this), state);
		if(links.size() >= 2) // Only bother running split if this wire was actually connecting things.
			WireUtils.splitNetworks(level, new Strand(pos, this), gone, links, connectionPredicate(), networkWires());
		if(isPower && level instanceof ServerLevel serverLevel) {
			if(WireFaults.hasPowerWire(level, pos))
				WireFaults.queue(serverLevel, pos); // Other power cables of a bundle are still there: look at them again.
			else
				WireFaults.forget(level, pos); // Its short (or other fault) goes with it.
		}
	}

	/**
	 * Recomputes this wire's state from its surroundings (server side). If the climb link appeared, disappeared or
	 * moved, the networks are merged or split to match, since no wire was placed or removed to do that. Called by
	 * {@link WireClimbUpdater} for every wire near a changed block; a no-op when nothing changed.
	 */
	public void refresh(Level level, BlockPos pos) {
		if(level.isClientSide)
			return;
		BlockState world = level.getBlockState(pos);
		if(!(world.getBlock() instanceof WireBlock wire) || WireColours.kindAt(level, pos, wire) != this)
			return;
		refreshStrand(level, pos, WireColours.strandState(this, world), fresh -> level.setBlock(pos, fresh, Block.UPDATE_ALL));
	}

	/**
	 * {@link #refresh} for a strand of this kind at {@code pos} whose current state is {@code old}: works out the fresh
	 * state and, if it differs, hands it to {@code store} (which must make it the strand's state before returning, as
	 * the network walk that follows reads it back) and settles the networks. Returns whether anything changed.
	 */
	public boolean refreshStrand(Level level, BlockPos pos, BlockState old, Consumer<BlockState> store) {
		BlockState fresh = getBlockState(level, pos, isCeiling(old));
		if(fresh == old)
			return false;

		boolean climbChanged = !climbTargets(pos, old).equals(climbTargets(pos, fresh));
		Map<BlockPos, Direction> oldLinks = climbChanged ? WireUtils.walkLinks(level, new Strand(pos, this), old) : Map.of(); // As the walk sees them (2026-11-11).

		store.accept(fresh);
		if(isData)
			com.arrl.radiocraft.common.be_networks.DataWire.changed(level, pos);
		if(!climbChanged || isData)
			return true;

		Strand strand = new Strand(pos, this);
		Map<BlockPos, Direction> newLinks = WireUtils.walkLinks(level, strand, fresh);
		if(!oldLinks.keySet().containsAll(newLinks.keySet()))
			WireUtils.mergeNetworks(level, strand, connectionPredicate(), networkSupplier(), networkWires());
		if(!newLinks.keySet().containsAll(oldLinks.keySet())) {
			Map<BlockPos, Direction> all = new LinkedHashMap<>(oldLinks);
			all.putAll(newLinks);
			WireUtils.splitNetworks(level, strand, Set.of(), all, connectionPredicate(), networkWires());
		}
		return true;
	}

	@Override
	public @NotNull BlockState updateShape(BlockState state, @NotNull Direction direction, @NotNull BlockState neighborState,
										   @NotNull LevelAccessor level, @NotNull BlockPos pos, @NotNull BlockPos neighborPos) {
		if (state.getValue(BlockStateProperties.WATERLOGGED))
			level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		if(isPower && level instanceof ServerLevel serverLevel)
			WireFaults.queue(serverLevel, pos); // Water next to it, a wire joined on: look again next tick.
		if(isData && level instanceof ServerLevel serverLevel)
			com.arrl.radiocraft.common.be_networks.DataWire.changed(serverLevel, pos); // A device came or went at its end.
		WireBlock kind = WireColours.kindAt(level, pos, this); // A lone dyed wire follows its neighbours as its colour.
		return WireColours.worldState(kind.followNeighbours(level, pos, WireColours.strandState(kind, state)));
	}

	/**
	 * {@code state} with everything that follows direct neighbours recomputed; the climb (which depends on a diagonal
	 * block and carries network bookkeeping) is left to {@link #refresh}.
	 */
	public BlockState followNeighbours(BlockGetter level, BlockPos pos, BlockState state) {
		BlockState fresh = getBlockState(level, pos, isCeiling(state)).setValue(BlockStateProperties.WATERLOGGED, state.getValue(BlockStateProperties.WATERLOGGED));
		if(state.getValue(CLIMB) != Climb.NONE)
			return fresh.setValue(CLIMB, state.getValue(CLIMB)).setValue(HUG, state.getValue(HUG));
		if(fresh.getValue(CLIMB) != Climb.NONE)
			fresh = fresh.setValue(CLIMB, Climb.NONE).setValue(HUG, Edge.of(wallSide(level, pos, fresh, arrival(level, pos, fresh))));
		return fresh;
	}

	private record ShapeKey(List<WireLook.Placed> parts, boolean ceiling, WireLook.Lateral offset, WireLook.Faces faces, double width) {}

	/**
	 * Where a strand of this kind at {@code pos}, drawn {@code offset} off the middle, meets the cable in each
	 * neighbouring block: halfway between its offset and the neighbour's ({@link Strand#offsetOf}), so both sides draw
	 * the crossing in the same place.
	 */
	/**
	 * Whether two blocks of a run up a wall, a cable's width or more apart but under four, would each step over too little
	 * if they met halfway: two steps of a cable's width or so, each two pieces barely joined, which read as a broken
	 * cable (2026-11-25, the maintainer's house: power wire down the wall behind the volt meter, 2.5 px over in two
	 * steps of 1.25). The upper block takes the whole step instead, one clear step.
	 */
	private boolean oneStep(BlockGetter level, BlockPos pos, BlockState own, BlockPos other, WireLook.Lateral ours, WireLook.Lateral theirs) {
		double apart = Math.max(Math.abs(ours.x() - theirs.x()), Math.abs(ours.z() - theirs.z()));
		if(apart < width() - 1.0E-6D || apart >= 4.0D * width() - 1.0E-6D)
			return false;
		// Not where either turns onto the level at the top of the run: that corner steps on the floor.
		BlockState next = sameKindState(level, other);
		return next != null && !turnsAtTop(level, pos, own) && !turnsAtTop(level, other, next);
	}

	/** Whether a run from below turns onto the level here (its {@link #arrival}), rather than going on up its edge. */
	private boolean turnsAtTop(BlockGetter level, BlockPos pos, BlockState state) {
		Direction arrive = arrival(level, pos, state);
		return arrive != null && runEdge(state) != arrive;
	}

	public WireLook.Faces faces(BlockGetter level, BlockPos pos, WireLook.Lateral offset) {
		WireLook.Lateral[] at = new WireLook.Lateral[6];
		BlockState own = sameKindState(level, pos);
		for(Direction dir : Direction.values()) {
			// Halfway to the cable we link to there; where we link to nothing (a run up a wall or beam, a dead end) the
			// cable stays at our own place, not drawn towards the middle of a block that has no cable to meet. Where
			// one side's cable is a run up its edge on that face (not a stub), the meeting is at that run: the run is
			// a straight line, and the other side's stub goes all the way to it.
			boolean linked = own != null && own.getValue(PROPERTY_BY_DIRECTION.get(dir));
			if(!linked) {
				// Cable kept to a wall need not sit where its neighbours do (2026-11-11), so where cable comes in
				// without a link through this face (up the edge from below, or a climb), meet it halfway too.
				BlockPos other = own == null ? null : unlinkedMeeting(level, pos, own, dir);
				WireLook.Lateral met = other == null ? null : Strand.offsetOf(level, other, this);
				at[dir.ordinal()] = other == null ? offset : other.getY() != pos.getY() && oneStep(level, pos, own, other, offset, met)
						? (other.getY() > pos.getY() ? offset : met) : offset.halfwayTo(met); // As below, by height.
				if(other == null && own != null && dir == up(isCeiling(own)) && runEndsAtDevice(level, pos, own))
					at[dir.ordinal()] = intoDevice(level, pos, own, offset);
				continue;
			}
			WireLook.Lateral theirs = Strand.offsetOf(level, pos.relative(dir), this);
			Direction run = runEdge(own);
			if(dir.getAxis().isHorizontal() && own.hasProperty(HUG) && (run == dir
					|| (run == null && arrival(level, pos, own) == dir)))
				at[dir.ordinal()] = offset; // Our run up this edge, or our corner turning out through it: our line.
			else if(sameKindState(level, pos.relative(dir)) == null) {
				// A device (or a passthrough): a cable kept to a wall jogs back out to the middle of its face
				// (maintainer, 2026-11-11); a bundle's strands still spread as before, halfway to their place.
				WireLook.Lateral shift = Strand.shiftAt(level, pos);
				at[dir.ordinal()] = dir.getAxis().isHorizontal() && bundleCrowded(level, pos, dir) ? offset // No room to step over: straight in.
						: new WireLook.Lateral((offset.x() - shift.x()) / 2.0D, (offset.z() - shift.z()) / 2.0D);
			}
			else if(dir.getAxis().isHorizontal() && runsUpFace(level, pos.relative(dir), dir.getOpposite()))
				at[dir.ordinal()] = theirs;
			else if(dir.getAxis().isHorizontal() && room(offset, dir) < stepRoom() && room(theirs, dir.getOpposite()) >= stepRoom())
				at[dir.ordinal()] = offset; // No room to step over on our side of the face: the next block steps all the way.
			else if(dir.getAxis().isHorizontal() && room(theirs, dir.getOpposite()) < stepRoom() && room(offset, dir) >= stepRoom())
				at[dir.ordinal()] = theirs; // None on theirs: we step all the way.
			else if(dir.getAxis() == Direction.Axis.Y && oneStep(level, pos, own, pos.relative(dir), offset, theirs))
				at[dir.ordinal()] = dir == Direction.UP ? offset : theirs; // The upper block steps all the way.
			else
				at[dir.ordinal()] = offset.halfwayTo(theirs);
		}
		return new WireLook.Faces(at[Direction.DOWN.ordinal()], at[Direction.UP.ordinal()], at[Direction.NORTH.ordinal()],
				at[Direction.SOUTH.ordinal()], at[Direction.WEST.ordinal()], at[Direction.EAST.ordinal()]);
	}

	/**
	 * Pixels from a strand at {@code at} to the {@code dir} face of its block, along the way it leaves (2026-11-16, the
	 * maintainer's house: a bundle kept in a corner put a strand a pixel from the face, with no room to step over to
	 * where it met the next block, and the step poked through into it).
	 */
	static double room(WireLook.Lateral at, Direction dir) {
		double along = at.along(dir);
		return 8.0D - (dir.getAxisDirection() == Direction.AxisDirection.POSITIVE ? along : -along);
	}

	/** Room a square step across ({@code CableRoutes#squared}) needs between the middle and the face: a cable and a half. */
	double stepRoom() {
		return width() * 1.5D;
	}

	/**
	 * True if some strand of the bundle at {@code pos} lies too near its {@code dir} face to step over: then every
	 * strand goes straight in through that face at its own line (into a device), keeping their order, instead of some
	 * stepping across the others.
	 */
	private static boolean bundleCrowded(BlockGetter level, BlockPos pos, Direction dir) {
		List<BlockState> strands = Strand.statesAt(level, pos);
		if(strands.size() < 2 || !(level.getBlockState(pos).getBlock() instanceof WireBundleBlock))
			return false;
		WireLook.Lateral[] laterals = Strand.laterals(level, pos, strands);
		for(int i = 0; i < laterals.length; i++)
			if(strands.get(i).getValue(PROPERTY_BY_DIRECTION.get(dir)) && room(laterals[i], dir) < ((WireBlock)strands.get(i).getBlock()).stepRoom())
				return true;
		return false;
	}

	/**
	 * True if the run up this wire's edge ends at a device: a climb onto a block with a device on it, or a run up to a
	 * device straight above (not one mounted on the very wall it runs up, which draws its own entry).
	 */
	private boolean runEndsAtDevice(BlockGetter level, BlockPos pos, BlockState own) {
		Direction hug = own.hasProperty(HUG) ? runEdge(own) : null;
		if(hug == null)
			return false;
		boolean ceiling = isCeiling(own);
		if(own.getValue(CLIMB) != Climb.NONE) {
			BlockPos top = above(pos.relative(hug), ceiling);
			return sameKindState(level, top) == null && !isAntenna(level, top);
		}
		BlockPos abovePos = above(pos, ceiling);
		return sameKindState(level, abovePos) == null && canConnectTo(level, abovePos) && !isAntenna(level, abovePos)
				&& !(isData && deviceWall(level, abovePos) == hug);
	}

	/**
	 * An antenna draws its own feed point where coax comes up to it (a J-pole's foot, its mast in the middle): a run
	 * up to one keeps its line, or it would sit inside the mast and flicker (2026-11-13).
	 */
	private static boolean isAntenna(BlockGetter level, BlockPos pos) {
		return level.getBlockState(pos).is(com.arrl.radiocraft.common.init.RadiocraftTags.Blocks.ANTENNA_BLOCKS);
	}

	/**
	 * Where a run up the edge into a device comes out at the top (2026-11-13: a data wire kept to a wall, or a bundle
	 * pushed into a corner, climbed into a radio at its corner): across the wall it converges on the middle of the
	 * device's face, a lone wire to the very middle and a bundle's strands to their places in the bundle about it, so
	 * the strands still sit side by side; how close to the wall it runs stays as it is.
	 */
	private WireLook.Lateral intoDevice(BlockGetter level, BlockPos pos, BlockState own, WireLook.Lateral offset) {
		Direction hug = runEdge(own);
		WireLook.Lateral shift = level.getBlockState(pos).getBlock() instanceof WireBlock ? offset : Strand.shiftAt(level, pos);
		return hug.getAxis() == Direction.Axis.Z ? new WireLook.Lateral(offset.x() - shift.x(), offset.z())
				: new WireLook.Lateral(offset.x(), offset.z() - shift.z());
	}

	/**
	 * The cable that meets ours through face {@code dir} with no link there: on the edge a run from below comes up on,
	 * the wire below (or the climber on that side); at the top of a climb to a wire, that wire. Null for none.
	 */
	@Nullable
	private BlockPos unlinkedMeeting(BlockGetter level, BlockPos pos, BlockState own, Direction dir) {
		if(!own.hasProperty(HUG))
			return null;
		boolean ceiling = isCeiling(own);
		if(dir == up(ceiling)) {
			Direction hug = own.getValue(CLIMB) != Climb.NONE ? own.getValue(HUG).direction() : null;
			BlockPos top = hug == null ? null : above(pos.relative(hug), ceiling);
			return top != null && sameKindState(level, top) != null ? top : null;
		}
		if(!dir.getAxis().isHorizontal() || dir == runEdge(own))
			return null;
		BlockPos below = below(pos, ceiling);
		if(own.getValue(downLink(ceiling)) && sameKindState(level, below) != null)
			return arrival(level, pos, own) == dir ? below : null;
		BlockPos climber = below(pos.relative(dir), ceiling);
		return climbsTowards(level, climber, dir.getOpposite(), ceiling) ? climber : null;
	}

	/** The most a stub reaches into a device's block to meet its body, pixels. */
	private static final int MAX_DEVICE_INSET = 8;

	/**
	 * How far, in pixels, the device at {@code pos} sits back from its {@code face} (the face towards the wire) at floor
	 * level (2026-11-09: the all-band radio's body is 3 pixels in, and a stub ending at the block face hung in the air).
	 * 0 for wire, a full face, or a device that is not on the floor.
	 */
	private static int deviceInset(BlockGetter level, BlockPos pos, Direction face) {
		BlockState state = level.getBlockState(pos);
		if(state.getBlock() instanceof WireBlock || state.getBlock() instanceof WireBundleBlock || state.isAir()
				|| com.arrl.radiocraft.common.blocks.antennas.CoaxStubs.drawsRun(state, face)) // It draws the run in itself.
			return 0;
		if(state.getBlock() instanceof CableInset inset) // Its body is set in from a full-block shape (2026-11-25).
			return Math.max(0, Math.min(MAX_DEVICE_INSET, inset.cableInset(state, face)));
		net.minecraft.world.phys.shapes.VoxelShape shape = state.getShape(level, pos);
		if(shape.isEmpty() || shape.min(Direction.Axis.Y) > 2.0D / 16.0D)
			return 0;
		double gap = switch(face) {
			case NORTH -> shape.min(Direction.Axis.Z);
			case SOUTH -> 1.0D - shape.max(Direction.Axis.Z);
			case WEST -> shape.min(Direction.Axis.X);
			case EAST -> 1.0D - shape.max(Direction.Axis.X);
			default -> 0.0D;
		};
		return Math.max(0, Math.min(MAX_DEVICE_INSET, (int)Math.round(gap * 16.0D)));
	}

	/**
	 * Whether this kind's cable at {@code pos} runs up its {@code face} edge, or comes up that edge and turns out
	 * through it (a corner): either way it meets that face at its own line, not a stub's.
	 */
	private boolean runsUpFace(BlockGetter level, BlockPos pos, Direction face) {
		BlockState there = sameKindState(level, pos);
		if(there == null || !there.hasProperty(HUG))
			return false;
		Direction hug = runEdge(there);
		return hug == face || (hug == null && arrival(level, pos, there) == face);
	}

	/**
	 * How far past its {@code face} the corner of this kind's cable at {@code pos} sits, where it comes up that edge
	 * against a beam and turns out through it (a run up a beam turning back over the beam's top); 0 for anything else.
	 */
	private int turnsOutTowards(BlockGetter level, BlockPos pos, Direction face) {
		BlockState there = sameKindState(level, pos);
		if(there == null || !there.hasProperty(HUG) || runEdge(there) != null || arrival(level, pos, there) != face
				|| !there.getValue(PROPERTY_BY_DIRECTION.get(face)))
			return 0;
		return Math.max(0, arrivalReach(level, pos, there, face));
	}

	private static final Map<ShapeKey, VoxelShape> SHAPE_CACHE = new ConcurrentHashMap<>();

	/**
	 * The shape depends on the neighbours (the look is not stored), so Minecraft must not cache it per state. A
	 * dynamic shape also keeps Minecraft from building a shape cache for every possible state when a world loads.
	 */
	@Override
	public boolean hasDynamicShape() {
		return true;
	}

	/** The outline follows the cable: the pieces {@link WireLook#parts} picks, except the overhangs outside the block. */
	/**
	 * Skylight passes a cable (unless it is under water), decided without its shape: the shape reads the neighbours,
	 * and the light engine asks from its own thread, where reading a neighbour in a chunk not loaded yet waits on the
	 * server thread, which may be waiting on the light (a hang, as when a radio site generated).
	 */
	@Override
	protected boolean propagatesSkylightDown(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos) {
		return state.getFluidState().isEmpty();
	}

	@Override
	public @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
		if(level.getBlockState(pos) == state) { // In the world: the outline of what the model draws (WireGeometry#outline).
			VoxelShape drawn = WireGeometry.outline(level, pos);
			if(drawn != null)
				return drawn;
		}
		return shapeFor(level, pos, state, Strand.loneOffset(level, pos, state));
	}

	/** The outline of a wire of this kind in {@code state} at {@code pos}, drawn {@code offset} sixteenths off the middle. */
	public VoxelShape shapeFor(BlockGetter level, BlockPos pos, BlockState state, WireLook.Lateral offset) {
		List<WireLook.Placed> parts = WireLook.parts(look(level, pos, state), lookConnections(level, pos, state));
		WireLook.Faces faces = faces(level, pos, offset);
		if(SHAPE_CACHE.size() > 4096)
			SHAPE_CACHE.clear(); // Bounded (2026-11-15).
		return SHAPE_CACHE.computeIfAbsent(new ShapeKey(parts, isCeiling(state), offset, faces, width()), key -> buildShape(key));
	}

	/** {@code shape} upside down within its block: a ceiling wire's outline. */
	private static VoxelShape flipVertically(VoxelShape shape) {
		VoxelShape out = Shapes.empty();
		for(AABB box : shape.toAabbs())
			out = Shapes.or(out, Shapes.box(box.minX, 1.0D - box.maxY, box.minZ, box.maxX, 1.0D - box.minY, box.maxZ));
		return out;
	}

	/** The pieces of {@code key}, each moved and slanted for its strand ({@link WireLook#affine}), flipped for a ceiling. */
	private static VoxelShape buildShape(ShapeKey key) {
		Pieces pieces = PIECES.computeIfAbsent(key.width(), Pieces::of);
		boolean plain = key.offset().isZero() && key.faces().equals(WireLook.Faces.all(0.0D));
		VoxelShape result = Shapes.empty();
		for(WireLook.Placed placed : key.parts()) {
			VoxelShape piece = switch(placed.part()) {
				case MIDDLE -> pieces.middle();
				case HORIZONTAL -> pieces.stubs().get(placed.dir());
				case CORNER -> pieces.corners().get(placed.dir());
				case VERTICAL -> pieces.vertical();
				case EDGE, EDGE_FULL, DROP -> pieces.edges().get(placed.dir());
				case CLIMB_OVERHANG, UP_OVERHANG, RISER, SPAN, JOINT, POST -> Shapes.empty(); // Beyond the block, or a small hop.
			};
			if(key.ceiling())
				piece = flipVertically(piece);
			// The hitbox keeps cable against a beam at the block edge: out at the steel it would be in the beam's block.
			result = Shapes.or(result, plain ? piece : moved(piece, WireLook.affine(placed.plain(), key.offset(), key.faces(), key.ceiling())));
		}
		if(!result.isEmpty())
			return result;
		VoxelShape middle = key.ceiling() ? flipVertically(pieces.middle()) : pieces.middle();
		return plain ? middle : moved(middle, WireLook.affine(new WireLook.Placed(WireLook.Part.MIDDLE, null), key.offset(), key.faces(), key.ceiling()));
	}

	/** {@code shape} with {@code affine} applied to its boxes (the box round each box's moved corners), kept inside the block. */
	private static VoxelShape moved(VoxelShape shape, WireLook.Affine affine) {
		VoxelShape out = Shapes.empty();
		for(AABB box : shape.toAabbs()) {
			double x0 = 1.0D, x1 = 0.0D, z0 = 1.0D, z1 = 0.0D;
			for(int corner = 0; corner < 8; corner++) {
				double x = (corner & 1) == 0 ? box.minX : box.maxX, y = (corner & 2) == 0 ? box.minY : box.maxY, z = (corner & 4) == 0 ? box.minZ : box.maxZ;
				double mx = affine.x(x, y, z), mz = affine.z(x, y, z);
				x0 = Math.min(x0, mx);
				x1 = Math.max(x1, mx);
				z0 = Math.min(z0, mz);
				z1 = Math.max(z1, mz);
			}
			x0 = Math.max(0.0D, x0);
			x1 = Math.min(1.0D, x1);
			z0 = Math.max(0.0D, z0);
			z1 = Math.min(1.0D, z1);
			if(x1 > x0 && z1 > z0)
				out = Shapes.or(out, Shapes.box(x0, box.minY, z0, x1, box.maxY, z1));
		}
		return out;
	}

	/** Most coax a dye recolours at once: the run it is used on, as far as this. */
	public static final int DYE_RUN_MAX = 256;

	/**
	 * A dye used on coax or power wire recolours it, and every piece of the same cable joined to it (sneak: only that
	 * one), so runs laid side by side can be kept apart (see {@link #joins}); waterproof wire stays plain. A wire item
	 * of another kind used on a wire lays that cable in the same block, making a {@link WireBundleBlock}; the same kind
	 * (or sneaking) places it next to it as usual.
	 */
	@Override
	protected @NotNull net.minecraft.world.ItemInteractionResult useItemOn(@NotNull ItemStack stack, @NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos,
			@NotNull net.minecraft.world.entity.player.Player player, @NotNull net.minecraft.world.InteractionHand hand, @NotNull net.minecraft.world.phys.BlockHitResult hit) {
		WireBlock self = WireColours.kindAt(level, pos, this);
		if(self != this) // A lone dyed wire: the plain wire's block in the world, its colour in a block entity.
			return self.useItemOn(stack, WireColours.strandState(self, state), level, pos, player, hand, hit);
		if(!conductsAll() && stack.getItem() instanceof net.minecraft.world.item.BlockItem item && item.getBlock() instanceof WireBlock kind
				&& !kind.conductsAll() && kind != this && WireBundleBlock.canAdd(level, pos, kind)) {
			if(!level.isClientSide) {
				WireBundleBlock.add(level, pos, kind);
				level.playSound(null, pos, getSoundType(state, level, pos, player).getPlaceSound(), net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 0.8F);
				if(!player.getAbilities().instabuild)
					stack.shrink(1);
			}
			return net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide);
		}
		if(isWaterproof || conductsAll() || !(stack.getItem() instanceof net.minecraft.world.item.DyeItem dye))
			return super.useItemOn(stack, state, level, pos, player, hand, hit);
		WireBlock target = (isPower ? com.arrl.radiocraft.common.init.RadiocraftBlocks.COLOURED_WIRE
				: isData ? com.arrl.radiocraft.common.init.RadiocraftBlocks.COLOURED_DATA_WIRE
				: com.arrl.radiocraft.common.init.RadiocraftBlocks.COLOURED_COAX).get(dye.getDyeColor()).get();
		if(target == this)
			return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		if(!level.isClientSide) {
			dyeRun(level, new Strand(pos, this), target, player.isShiftKeyDown());
			level.playSound(null, pos, net.minecraft.sounds.SoundEvents.DYE_USE, net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 1.0F);
			if(!player.getAbilities().instabuild)
				stack.shrink(1);
		}
		return net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide);
	}

	/**
	 * Recolours the strand {@code start} to {@code target} and, unless {@code single}, every strand of exactly its
	 * kind joined to it, up to {@link #DYE_RUN_MAX}. In a bundle that already holds {@code target} the strand is left as
	 * it is (two cables of one kind in a block would be one cable).
	 */
	public static void dyeRun(Level level, Strand start, WireBlock target, boolean single) {
		WireBlock kind = Objects.requireNonNull(start.kind());
		List<Strand> run = new ArrayList<>();
		ArrayDeque<Strand> queue = new ArrayDeque<>(List.of(start));
		Set<Strand> seen = new HashSet<>(List.of(start));
		while(!queue.isEmpty() && run.size() < DYE_RUN_MAX) {
			Strand at = queue.poll();
			BlockState state = at.state(level);
			if(state == null)
				continue;
			run.add(at);
			if(single)
				break;
			for(BlockPos next : kind.getLinks(level, at.pos(), state).keySet()) {
				Strand same = new Strand(next, kind);
				if(same.state(level) != null && seen.add(same))
					queue.add(same);
			}
		}
		for(Strand at : run) {
			BlockState state = at.state(level);
			if(state == null)
				continue;
			if(level.getBlockState(at.pos()).getBlock() instanceof WireBlock lone && WireColours.kindAt(level, at.pos(), lone) == kind)
				level.setBlock(at.pos(), WireColours.strandState(target, WireColours.worldState(state)), Block.UPDATE_ALL); // A recolour (WireColours).
			else
				WireBundleBlock.recolour(level, at.pos(), kind, target);
		}
	}

	/**
	 * True if a wire of this kind at some position links to the block at {@code pos}: a cable there of a kind it
	 * joins (a wire block, a strand of a bundle, or a passthrough), or a device its kind connects to.
	 */
	public boolean canConnectTo(BlockGetter level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if(state.getBlock() instanceof MicrowaveHornBlock) // Coax goes to the feed, in the base: only the bottom layer takes it.
			return isCoax() && state.getValue(MicrowaveHornBlock.PART_Y) == 0;
		if(state.getBlock() instanceof WireBlock wire)
			return joins(WireColours.kindAt(level, pos, wire)); // The same kind of wire (of a colour that matches), a passthrough, or a device.
		if(state.getBlock() instanceof WireBundleBlock) {
			for(Strand strand : Strand.at(level, pos))
				if(joins(strand.kind()))
					return true;
			return false;
		}
		return isData ? isDataConnection(state) : isValidConnection(state, isPower);
	}

	/**
	 * True if this wire and {@code other} join up when they touch: the same kind (power or coax), and for coax, the same
	 * colour, plain being a colour of its own (maintainer, 2026-10-28: plain wire used to join every colour). So runs of
	 * different colours laid side by side stay apart, plain beside dyed too. A passthrough joins anything; devices take
	 * any colour (they are not wires).
	 */
	public boolean joins(WireBlock other) {
		if(conductsAll() || other.conductsAll())
			return true;
		if(isPower != other.isPower || isData != other.isData)
			return false;
		return colour == other.colour;
	}

	/** True for a conductor every kind of wire runs through (the passthrough block). */
	public boolean conductsAll() {
		return false;
	}

	private static VoxelShape makePaddedBox(double x, double y, double z, double x2, double y2, double z2) {
		return Block.box(
				Math.max(x - SHAPE_PADDING, 0D),
				Math.max(y - SHAPE_PADDING, 0D),
				Math.max(z - SHAPE_PADDING, 0D),
				Math.min(x2 + SHAPE_PADDING, 16D),
				Math.min(y2 + SHAPE_PADDING, 16D),
				Math.min(z2 + SHAPE_PADDING, 16D)
		);
	}

	/** True for a block data wire runs into: one tagged {@code radiocraft:data_blocks}, or any radio. */
	public static boolean isDataConnection(BlockState state) {
		return state.is(RadiocraftTags.Blocks.DATA_BLOCKS) || state.getBlock() instanceof RadioBlock
				|| com.arrl.radiocraft.api.benetworks.IWireConnectable.acceptsDataWire(state); // Or another mod's block says so in code.
	}

	public static boolean isValidConnection(BlockState state, boolean isPower) {
		if(com.arrl.radiocraft.api.benetworks.IWireConnectable.accepts(state, isPower))
			return true; // Another mod's block says so in code.
		return isPower ? state.is(RadiocraftTags.Blocks.POWER_BLOCKS) : state.is(RadiocraftTags.Blocks.COAX_BLOCKS) || state.getBlock() instanceof RadioBlock;
	}

    @Override
    public void appendHoverText(@NotNull ItemStack stack, Item.@NotNull TooltipContext context, @NotNull List<Component> tooltipComponents, @NotNull TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
        tooltipComponents.add(Component.translatable("tooltip.radiocraft." + (isData ? "data_wire" : isPower ? (isWaterproof ? "waterproof_wire" : "wire") : "coax_wire")));
        tooltipComponents.add(Component.translatable("tooltip.radiocraft.wire_bundle").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
