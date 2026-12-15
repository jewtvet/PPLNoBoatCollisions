package ppl.noboatcollisions;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.Subcommand;
import org.bukkit.entity.Player;

@CommandAlias("nocol")
public class CommandNoCol extends BaseCommand {

	private final PPLNoBoatCollisions plugin;

	public CommandNoCol(PPLNoBoatCollisions plugin) {
		this.plugin = plugin;
	}

	@Subcommand("check")
	public void onCheck(Player player) {
		player.sendMessage(plugin.isNoColActive(player.getLocation()) ? "Enabled" : "Disabled");
	}
}
