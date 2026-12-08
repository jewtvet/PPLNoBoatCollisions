package ppl.noboatcollisions;

import co.aikar.commands.PaperCommandManager;
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.boat.Boat;
import org.bukkit.craftbukkit.entity.CraftBoat;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPlaceEvent;
import org.bukkit.plugin.java.JavaPlugin;

public final class PPLNoBoatCollisions extends JavaPlugin implements Listener {

	@Getter
	private static ZoneSettings zones;

	@Override
	public void onEnable() {
		zones = new ZoneSettings(getDataFolder().toPath().resolve("zones.yml"), getLogger());
		zones.load();
		PaperCommandManager manager = new PaperCommandManager(this);
		manager.getCommandCompletions().registerCompletion("zones", _ -> zones.getZones().keySet().stream().sorted().toList());
		manager.registerCommand(new CommandNoCol());
		getServer().getPluginManager().registerEvents(this, this);
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onBoatPlace(EntityPlaceEvent event) {
		if (event.getPlayer() == null || !(event.getEntity() instanceof CraftBoat placed)) return;
		if (!(placed.getHandle() instanceof Boat original) || !(original.level() instanceof ServerLevel level)) return;
		BlockPos position = original.blockPosition();
		if (!zones.isActive(position.getX(), position.getZ())) return;
		getServer().getScheduler().runTaskLater(this, () -> replaceBoat(original, level), 1L);
	}

	private void replaceBoat(Boat original, ServerLevel level) {
		if (!isInWorld(original, level)) return;
		@SuppressWarnings("unchecked")
		EntityType<? extends Boat> type = (EntityType<? extends Boat>) original.getType();
		CollisionlessBoat boat = new CollisionlessBoat(type, level, original.getDropItem());
		boat.snapTo(original.position(), original.getYRot(), original.getXRot());
		if (!level.addFreshEntity(boat)) return;
		if (!isInWorld(original, level) || !isInWorld(boat, level)) {
			boat.getBukkitEntity().remove();
			return;
		}
		original.getPassengers().forEach(passenger -> passenger.stopRiding(true));
		original.getBukkitEntity().remove();
	}

	private boolean isInWorld(Boat boat, ServerLevel level) {
		return boat.level() == level && boat.inWorld && boat.valid && boat.isAlive();
	}
}
