package ppl.noboatcollisions;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandCompletion;
import co.aikar.commands.annotation.CommandPermission;
import co.aikar.commands.annotation.Subcommand;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;

import java.util.Comparator;

@CommandAlias("nocol")
public class CommandNoCol extends BaseCommand {

	@Subcommand("list")
	@CommandPermission("nocol.admin")
	public static void onList(Player player) {
		ZoneSettings settings = PPLNoBoatCollisions.getZones();
		StringBuilder message = new StringBuilder().append(settings.isEnabled() ? "Enabled" : "Disabled");
		for (ZoneSettings.Zone zone : settings.getZones().values().stream().sorted(Comparator.comparing(ZoneSettings.Zone::name)).toList()) {
			message.append('\n').append(zone.name()).append(" (").append(zone.minX()).append(", ").append(zone.minZ()).append(" to ").append(zone.maxX()).append(", ").append(zone.maxZ()).append(')');
		}
		player.sendMessage(Component.text(message.toString()));
	}

	@Subcommand("create")
	@CommandCompletion("<name> <x1> <z1> <x2> <z2>")
	@CommandPermission("nocol.admin")
	public static void onCreate(Player player, String name, int x1, int z1, int x2, int z2) {
		player.sendMessage(switch (PPLNoBoatCollisions.getZones().create(name, x1, z1, x2, z2)) {
			case SAVED -> "Zone created";
			case EXISTS -> "Zone exists";
			case INVALID_NAME -> "Invalid name";
			default -> "Save failed";
		});
	}

	@Subcommand("remove")
	@CommandCompletion("@zones")
	@CommandPermission("nocol.admin")
	public static void onRemove(Player player, String name) {
		player.sendMessage(switch (PPLNoBoatCollisions.getZones().remove(name)) {
			case SAVED -> "Zone removed";
			case NOT_FOUND -> "Zone not found";
			case INVALID_NAME -> "Invalid name";
			default -> "Save failed";
		});
	}

	@Subcommand("toggle")
	@CommandPermission("nocol.admin")
	public static void onToggle(CommandSender sender) {
		if (!(sender instanceof Player || sender instanceof ConsoleCommandSender)) return;
		ZoneSettings settings = PPLNoBoatCollisions.getZones();
		sender.sendMessage(settings.toggle() ? (settings.isEnabled() ? "Enabled" : "Disabled") : "Save failed");
	}

	@Subcommand("check")
	public static void onCheck(Player player) {
		Location position = player.getLocation();
		player.sendMessage(PPLNoBoatCollisions.getZones().isActive(position.getBlockX(), position.getBlockZ()) ? "Enabled" : "Disabled");
	}
}
