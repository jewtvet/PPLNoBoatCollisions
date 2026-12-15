package ppl.noboatcollisions;

import co.aikar.commands.PaperCommandManager;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.flags.registry.FlagConflictException;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.boat.Boat;
import org.bukkit.Location;
import org.bukkit.craftbukkit.entity.CraftBoat;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPlaceEvent;
import org.bukkit.plugin.java.JavaPlugin;

public final class PPLNoBoatCollisions extends JavaPlugin implements Listener {

	private StateFlag boatNoCol;
	private RegionQuery regionQuery;

	@Override
	public void onEnable() {
		if (boatNoCol == null) {
			getServer().getPluginManager().disablePlugin(this);
			return;
		}
		regionQuery = WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery();
		new PaperCommandManager(this).registerCommand(new CommandNoCol(this));
		getServer().getPluginManager().registerEvents(this, this);
	}

	@Override
	public void onLoad() {
		StateFlag flag = new StateFlag("nocolboats", false);
		try {
			WorldGuard.getInstance().getFlagRegistry().register(flag);
			boatNoCol = flag;
		} catch (FlagConflictException e) {
			getLogger().severe("WorldGuard flag nocolboats is already registered.");
		}
	}

	boolean isNoColActive(Location location) {
		return regionQuery.testState(BukkitAdapter.adapt(location), null, boatNoCol);
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onBoatPlace(EntityPlaceEvent event) {
		if (event.getPlayer() == null || !(event.getEntity() instanceof CraftBoat placed)) return;
		if (!(placed.getHandle() instanceof Boat original) || !(original.level() instanceof ServerLevel level)) return;
		if (!isNoColActive(placed.getLocation())) return;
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
