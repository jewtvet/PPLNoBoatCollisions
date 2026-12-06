package ppl.noboatcollisions;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.item.Item;

final class CollisionlessBoat extends Boat {

	CollisionlessBoat(EntityType<? extends Boat> entityType, ServerLevel level, Item dropItem) {
		super(entityType, level, () -> dropItem);
		persist = false;
	}

	@Override
	public boolean canCollideWith(Entity entity) {
		return false;
	}

	@Override
	public void push(Entity entity) {}
}
