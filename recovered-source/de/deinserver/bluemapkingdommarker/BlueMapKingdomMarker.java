/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.bukkit.Bukkit
 *  org.bukkit.Location
 *  org.bukkit.Particle
 *  org.bukkit.Particle$DustOptions
 *  org.bukkit.World
 *  org.bukkit.command.Command
 *  org.bukkit.command.CommandExecutor
 *  org.bukkit.command.CommandSender
 *  org.bukkit.entity.Player
 *  org.bukkit.event.EventHandler
 *  org.bukkit.event.Listener
 *  org.bukkit.event.player.PlayerMoveEvent
 *  org.bukkit.plugin.Plugin
 *  org.bukkit.plugin.java.JavaPlugin
 */
package de.deinserver.bluemapkingdommarker;

import de.deinserver.bluemapkingdommarker.Kingdom;
import de.deinserver.bluemapkingdommarker.KingdomManager;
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

public class BlueMapKingdomMarker
extends JavaPlugin
implements Listener,
CommandExecutor {
    private KingdomManager kingdomManager;
    private final Map<UUID, String> currentKingdoms = new HashMap<UUID, String>();

    public void onEnable() {
        this.saveDefaultConfig();
        this.kingdomManager = new KingdomManager(this);
        this.kingdomManager.loadKingdoms();
        this.getServer().getPluginManager().registerEvents((Listener)this, (Plugin)this);
        Objects.requireNonNull(this.getCommand("bmkm")).setExecutor((CommandExecutor)this);
        Bukkit.getScheduler().runTaskTimer((Plugin)this, this::renderParticles, 10L, 10L);
        this.getLogger().info("BlueMap-KingdomMarker geladen!");
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Location to = event.getTo();
        Location from = event.getFrom();
        if (to == null || from.getBlockX() == to.getBlockX() && from.getBlockZ() == to.getBlockZ()) {
            return;
        }
        Player player = event.getPlayer();
        Kingdom current = this.kingdomManager.getKingdomAt(to.getX(), to.getZ());
        String currentName = current != null ? current.getLabel() : null;
        String previousName = this.currentKingdoms.get(player.getUniqueId());
        if (currentName != null && !currentName.equals(previousName)) {
            this.currentKingdoms.put(player.getUniqueId(), currentName);
            String titleText = this.getConfig().getString("messages.title-header", "\u00a76K\u00f6nigreich");
            String subtitleText = "\u00a77K\u00f6nigreich von Team: \u00a7e" + currentName;
            player.sendTitle(titleText, subtitleText, 10, 60, 15);
        } else if (currentName == null && previousName != null) {
            this.currentKingdoms.remove(player.getUniqueId());
            player.sendTitle("", "\u00a7cDu hast das K\u00f6nigreich verlassen", 10, 40, 15);
        }
    }

    private void renderParticles() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            Location loc = player.getLocation();
            World world = loc.getWorld();
            if (world == null) continue;
            for (Kingdom kingdom : this.kingdomManager.getKingdoms()) {
                for (Location boundaryLoc : kingdom.getBoundaryLocations(world, loc, 40.0)) {
                    Particle particleEnum;
                    try {
                        particleEnum = Particle.valueOf((String)"DUST");
                    }
                    catch (IllegalArgumentException e) {
                        particleEnum = Particle.valueOf((String)"REDSTONE");
                    }
                    Particle.DustOptions dust = new Particle.DustOptions(kingdom.getColor(), 1.2f);
                    world.spawnParticle(particleEnum, boundaryLoc, 1, (Object)dust);
                }
            }
        }
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("bluemapkingdommarker.admin")) {
                sender.sendMessage("\u00a7cDazu hast du keine Berechtigung.");
                return true;
            }
            this.reloadConfig();
            this.kingdomManager.loadKingdoms();
            sender.sendMessage("\u00a7a[BlueMap-KingdomMarker] Konfiguration und Marker aus BlueMap wurden neu geladen!");
            return true;
        }
        sender.sendMessage("\u00a7eNutze: /bmkm reload");
        return true;
    }
}

