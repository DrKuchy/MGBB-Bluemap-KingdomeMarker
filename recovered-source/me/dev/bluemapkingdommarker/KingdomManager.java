/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.bukkit.Color
 */
package me.dev.bluemapkingdommarker;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import me.dev.bluemapkingdommarker.BlueMapKingdomMarker;
import me.dev.bluemapkingdommarker.Kingdom;
import org.bukkit.Color;

public class KingdomManager {
    private final BlueMapKingdomMarker plugin;
    private final List<Kingdom> kingdoms = new ArrayList<Kingdom>();

    public KingdomManager(BlueMapKingdomMarker plugin) {
        this.plugin = plugin;
    }

    public void loadKingdoms() {
        this.kingdoms.clear();
        String filePath = this.plugin.getConfig().getString("bluemap-file", "plugins/BlueMap/maps/world_one_normal.conf");
        File file = new File(filePath);
        if (!file.isAbsolute()) {
            file = new File(this.plugin.getDataFolder().getParentFile().getParentFile(), filePath);
        }
        if (!file.exists()) {
            this.plugin.getLogger().warning("BlueMap config file not found at: " + file.getAbsolutePath());
            return;
        }
        try {
            String content = Files.readString(file.toPath());
            this.parseConf(content);
            this.plugin.getLogger().info(this.kingdoms.size() + " kingdom markers successfully loaded from BlueMap!");
        }
        catch (Exception e) {
            this.plugin.getLogger().severe("Error reading BlueMap config file: " + e.getMessage());
        }
    }

    private void parseConf(String content) {
        String[] blocks = content.split("label:\\s*\"");
        for (int i = 1; i < blocks.length; ++i) {
            String block = blocks[i];
            String label = block.substring(0, block.indexOf("\""));
            int r = this.extractInt(block, "r:\\s*(\\d+)");
            int g = this.extractInt(block, "g:\\s*(\\d+)");
            int b = this.extractInt(block, "b:\\s*(\\d+)");
            Color color = Color.fromRGB((int)r, (int)g, (int)b);
            ArrayList<Kingdom.Point> shape = new ArrayList<Kingdom.Point>();
            Pattern pointPattern = Pattern.compile("\\{\\s*x:\\s*(-?\\d+),\\s*z:\\s*(-?\\d+)\\s*\\}");
            Matcher pointMatcher = pointPattern.matcher(block);
            while (pointMatcher.find()) {
                double px = Double.parseDouble(pointMatcher.group(1));
                double pz = Double.parseDouble(pointMatcher.group(2));
                shape.add(new Kingdom.Point(px, pz));
            }
            if (shape.isEmpty()) continue;
            this.kingdoms.add(new Kingdom(label, color, shape));
        }
    }

    private int extractInt(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text);
        return m.find() ? Integer.parseInt(m.group(1)) : 0;
    }

    public List<Kingdom> getKingdoms() {
        return this.kingdoms;
    }

    public Kingdom getKingdomAt(double x, double z) {
        for (Kingdom k : this.kingdoms) {
            if (!k.contains(x, z)) continue;
            return k;
        }
        return null;
    }
}

