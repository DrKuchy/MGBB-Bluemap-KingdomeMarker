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
package me.dev.bluemapkingdommarker;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import me.dev.bluemapkingdommarker.Kingdom;
import me.dev.bluemapkingdommarker.KingdomManager;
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
        this.getLogger().info("BlueMap-KingdomMarker enabled successfully!");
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
            String titleHeader = this.translateColor(this.getConfig().getString("messages.title-header", "&6Kingdom"));
            String subtitleEnter = this.translateColor(this.getConfig().getString("messages.subtitle-enter", "&7Kingdom of Team: &e%kingdom%")).replace("%kingdom%", currentName);
            int fadeIn = this.getConfig().getInt("messages.title-fade-in", 10);
            int stay = this.getConfig().getInt("messages.title-stay", 60);
            int fadeOut = this.getConfig().getInt("messages.title-fade-out", 15);
            player.sendTitle(titleHeader, subtitleEnter, fadeIn, stay, fadeOut);
        } else if (currentName == null && previousName != null) {
            this.currentKingdoms.remove(player.getUniqueId());
            if (this.getConfig().getBoolean("messages.leave-title-enabled", true)) {
                String leaveHeader = this.translateColor(this.getConfig().getString("messages.leave-title-header", ""));
                String leaveSubtitle = this.translateColor(this.getConfig().getString("messages.leave-subtitle-leave", "&cYou have left the kingdom of %kingdom%")).replace("%kingdom%", previousName);
                int fadeIn = this.getConfig().getInt("messages.title-fade-in", 10);
                int stay = this.getConfig().getInt("messages.title-stay", 40);
                int fadeOut = this.getConfig().getInt("messages.title-fade-out", 15);
                player.sendTitle(leaveHeader, leaveSubtitle, fadeIn, stay, fadeOut);
            }
        }
    }

    private void renderParticles() {
        Particle particleEnum = this.getDustParticle();
        if (particleEnum == null) {
            return;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            Location loc = player.getLocation();
            World world = loc.getWorld();
            if (world == null) continue;
            for (Kingdom kingdom : this.kingdomManager.getKingdoms()) {
                double renderDistance = this.getConfig().getDouble("particles.render-distance", 40.0);
                for (Location boundaryLoc : kingdom.getBoundaryLocations(world, loc, renderDistance)) {
                    Particle.DustOptions dust = new Particle.DustOptions(kingdom.getColor(), 1.2f);
                    world.spawnParticle(particleEnum, boundaryLoc, 1, (Object)dust);
                }
            }
        }
    }

    private Particle getDustParticle() {
        try {
            return Particle.valueOf((String)"DUST");
        }
        catch (IllegalArgumentException err1) {
            try {
                return Particle.valueOf((String)"REDSTONE");
            }
            catch (IllegalArgumentException err2) {
                return null;
            }
        }
    }

    private String translateColor(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "\u00a7");
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("bluemapkingdommarker.admin")) {
                String noPerm = this.translateColor(this.getConfig().getString("messages.no-permission", "&cYou do not have permission to execute this command."));
                sender.sendMessage(noPerm);
                return true;
            }
            this.reloadConfig();
            this.kingdomManager.loadKingdoms();
            String reloadSuccess = this.translateColor(this.getConfig().getString("messages.reload-success", "&aConfiguration and BlueMap markers reloaded successfully!"));
            sender.sendMessage(this.getConfig().getString("messages.prefix", "&8[&6KingdomMarker&8] ") + reloadSuccess);
            return true;
        }
        String prefix = this.translateColor(this.getConfig().getString("messages.prefix", "&8[&6KingdomMarker&8] "));
        String usage = this.translateColor(this.getConfig().getString("messages.command-usage", "&eUsage: /bmkm reload"));
        sender.sendMessage(prefix + usage);
        return true;
    }
}

