package com.arrl.radiocraft.common.blocks;

import it.unimi.dsi.fastutil.objects.Reference2ObjectArrayMap;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A dyed cable's state as the cable code sees it (1.14, doc/Plan-1.14.md step 2): owned by the {@link DyedWireBlock}
 * (the kind: {@code getBlock()} gives the colour, so every {@code joins}, {@code isSameKind} and bundle lookup works as
 * it did), with the connections, hug, climb and ceiling of a state of the plain {@code base} wire, which is what
 * every value is read from and set on. The dyed blocks themselves have no properties: that is what saves their
 * 184,320 states.
 * <p>
 * Interned, one per (dyed block, base state), so {@code ==} and {@code equals} hold as for real states. Never stored in
 * a chunk (it has no id): {@code Level.setBlock} turns it into its base state plus a {@code WireColourBlockEntity}
 * ({@code mixin.MixinLevelWireColour}), and a bundle saves it as the dyed block's name with its properties.
 */
public final class VirtualWireState extends BlockState {

	private static final Map<DyedWireBlock, Map<BlockState, VirtualWireState>> INTERNED = new ConcurrentHashMap<>();

	private final BlockState base;

	private VirtualWireState(DyedWireBlock kind, BlockState base) {
		super(kind, new Reference2ObjectArrayMap<>(base.getValues()), null);
		this.base = base;
	}

	/** The state of {@code kind} with {@code base}'s values ({@code base} a state of the kind's plain wire). */
	public static VirtualWireState of(DyedWireBlock kind, BlockState base) {
		if(base instanceof VirtualWireState virtual)
			base = virtual.base;
		if(base.getBlock() != kind.base())
			throw new IllegalArgumentException(base + " is not a state of " + kind.base() + ", the plain wire of " + kind);
		return INTERNED.computeIfAbsent(kind, k -> new ConcurrentHashMap<>()).computeIfAbsent(base, b -> new VirtualWireState(kind, b));
	}

	/** The plain wire's state with the same values: what goes in the world. */
	public BlockState base() {
		return base;
	}

	public DyedWireBlock kind() {
		return (DyedWireBlock)owner;
	}

	// Every value is the base state's. Setting goes through it too: a virtual state has no neighbour table of its own
	// (and with FerriteCore installed, none of FerriteCore's either).

	@Override
	public <T extends Comparable<T>, V extends T> BlockState setValue(Property<T> property, V value) {
		return of(kind(), base.setValue(property, value));
	}

	@Override
	public <T extends Comparable<T>, V extends T> BlockState trySetValue(Property<T> property, V value) {
		return of(kind(), base.trySetValue(property, value));
	}

	@Override
	public <T extends Comparable<T>> BlockState cycle(Property<T> property) {
		return of(kind(), base.cycle(property));
	}

	@Override
	public <T extends Comparable<T>> T getValue(Property<T> property) {
		return base == null ? super.getValue(property) : base.getValue(property); // Null while the super constructor asks (its own copy of the values answers).
	}

	@Override
	public <T extends Comparable<T>> Optional<T> getOptionalValue(Property<T> property) {
		return base == null ? super.getOptionalValue(property) : base.getOptionalValue(property);
	}

	@Override
	public <T extends Comparable<T>> boolean hasProperty(Property<T> property) {
		return base == null ? super.hasProperty(property) : base.hasProperty(property);
	}

	@Override
	public Collection<Property<?>> getProperties() {
		return base == null ? super.getProperties() : base.getProperties();
	}

	@Override
	public Map<Property<?>, Comparable<?>> getValues() {
		return base == null ? super.getValues() : base.getValues();
	}

	@Override
	public String toString() {
		return "Virtual" + super.toString();
	}
}
