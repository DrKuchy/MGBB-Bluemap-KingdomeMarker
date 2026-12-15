package me.dev.bluemapkingdommarker;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

public class BlueMapKingdomMarker extends JavaPlugin implements Listener, CommandExecutor {
    private KingdomManager kingdomManager;
    private final Map<UUID, String> currentKingdoms = new HashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        kingdomManager = new KingdomManager(this);
        kingdomManager.loadKingdoms();

        getServer().getPluginManager().registerEvents(this, this);
        Objects.requireNonNull(getCommand("bmkm"), "Command 'bmkm' is missing from plugin.yml")
                .setExecutor(this);

        Bukkit.getScheduler().runTaskTimer(this, this::renderParticles, 10L, 10L);
        getLogger().info("BlueMap-KingdomMarker enabled successfully!");
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Location to = event.getTo();
        Location from = event.getFrom();

        if (to == null || (from.getBlockX() == to.getBlockX() && from.getBlockZ() == to.getBlockZ())) {
            return;
        }

        Player player = event.getPlayer();
        Kingdom current = kingdomManager.getKingdomAt(to.getX(), to.getZ());
        String currentName = current != null ? current.getLabel() : null;
        String previousName = currentKingdoms.get(player.getUniqueId());

        if (currentName != null && !currentName.equals(previousName)) {
            if (previousName != null) {
                sendLeaveMessage(player, previousName);
            }

            currentKingdoms.put(player.getUniqueId(), currentName);
            sendEnterMessage(player, currentName);
        } else if (currentName == null && previousName != null) {
            currentKingdoms.remove(player.getUniqueId());
            sendLeaveMessage(player, previousName);
        }
    }

    private void sendEnterMessage(Player player, String kingdom) {
        if (!getConfig().getBoolean("messages.enter-chat-enabled", true)) {
            return;
        }

        String prefix = translateColor(getConfig().getString("messages.prefix", ""));
        String message = translateColor(getConfig().getString(
                "messages.enter-chat", "&7Kingdom of Team: &e%kingdom%"))
                .replace("%kingdom%", kingdom);

        player.sendMessage(prefix + message);
    }

    private void sendLeaveMessage(Player player, String kingdom) {
        if (!getConfig().getBoolean("messages.leave-chat-enabled", true)) {
            return;
        }

        String prefix = translateColor(getConfig().getString("messages.prefix", ""));
        String message = translateColor(getConfig().getString(
                "messages.leave-chat", "&cYou have left the kingdom of %kingdom%"))
                .replace("%kingdom%", kingdom);

        player.sendMessage(prefix + message);
    }

    private void renderParticles() {
        Particle particle = getDustParticle();
        if (particle == null) {
            return;
        }

        double renderDistance = getConfig().getDouble("particles.render-distance", 40.0);

        for (Player player : Bukkit.getOnlinePlayers()) {
            Location playerLocation = player.getLocation();
            World world = playerLocation.getWorld();

            if (world == null) {
                continue;
            }

            for (Kingdom kingdom : kingdomManager.getKingdoms()) {
                for (Location boundaryLocation :
                        kingdom.getBoundaryLocations(world, playerLocation, renderDistance)) {
                    Particle.DustOptions dust = new Particle.DustOptions(kingdom.getColor(), 1.2f);
                    world.spawnParticle(particle, boundaryLocation, 1, dust);
                }
            }
        }
    }

    private Particle getDustParticle() {
        try {
            return Particle.valueOf("DUST");
        } catch (IllegalArgumentException first) {
            try {
                return Particle.valueOf("REDSTONE");
            } catch (IllegalArgumentException second) {
                getLogger().warning("No supported dust particle type was found.");
                return null;
            }
        }
    }

    private String translateColor(String text) {
        return text == null ? "" : text.replace("&", "§");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("bluemapkingdommarker.admin")) {
                sender.sendMessage(translateColor(getConfig().getString(
                        "messages.no-permission", "&cYou do not have permission to execute this command.")));
                return true;
            }

            reloadConfig();
            kingdomManager.loadKingdoms();
            currentKingdoms.clear();

            String prefix = translateColor(getConfig().getString("messages.prefix", "&8[&6KingdomMarker&8] "));
            String success = translateColor(getConfig().getString(
                    "messages.reload-success", "&aConfiguration and BlueMap markers reloaded successfully!"));
            sender.sendMessage(prefix + success);
            return true;
        }

        String prefix = translateColor(getConfig().getString("messages.prefix", "&8[&6KingdomMarker&8] "));
        String usage = translateColor(getConfig().getString("messages.command-usage", "&eUsage: /bmkm reload"));
        sender.sendMessage(prefix + usage);
        return true;
    }
}
