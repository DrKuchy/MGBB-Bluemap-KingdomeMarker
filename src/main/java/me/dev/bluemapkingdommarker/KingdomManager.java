package me.dev.bluemapkingdommarker;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.Color;

public class KingdomManager {
    private final BlueMapKingdomMarker plugin;
    private final List<Kingdom> kingdoms = new ArrayList<>();

    public KingdomManager(BlueMapKingdomMarker plugin) {
        this.plugin = plugin;
    }

    public void loadKingdoms() {
        kingdoms.clear();

        String filePath = plugin.getConfig().getString(
                "bluemap-file", "plugins/BlueMap/maps/world_one_normal.conf");
        File file = new File(filePath);

        if (!file.isAbsolute()) {
            file = new File(plugin.getDataFolder().getParentFile().getParentFile(), filePath);
        }

        if (!file.exists()) {
            plugin.getLogger().warning("BlueMap config file not found at: " + file.getAbsolutePath());
            return;
        }

        try {
            String content = Files.readString(file.toPath());
            parseConf(content);
            plugin.getLogger().info(
                    kingdoms.size() + " kingdom markers successfully loaded from BlueMap!");
        } catch (Exception exception) {
            plugin.getLogger().severe("Error reading BlueMap config file: " + exception.getMessage());
        }
    }

    private void parseConf(String content) {
        String[] blocks = content.split("label:\\s*\"");
        for (int i = 1; i < blocks.length; i++) {
            String block = blocks[i];
            String label = block.substring(0, block.indexOf('"'));

            int red = extractInt(block, "r:\\s*(\\d+)");
            int green = extractInt(block, "g:\\s*(\\d+)");
            int blue = extractInt(block, "b:\\s*(\\d+)");
            Color color = Color.fromRGB(red, green, blue);

            ArrayList<Kingdom.Point> shape = new ArrayList<>();
            Pattern pointPattern = Pattern.compile(
                    "\\{\\s*x:\\s*(-?\\d+),\\s*z:\\s*(-?\\d+)\\s*}");
            Matcher pointMatcher = pointPattern.matcher(block);

            while (pointMatcher.find()) {
                double x = Double.parseDouble(pointMatcher.group(1));
                double z = Double.parseDouble(pointMatcher.group(2));
                shape.add(new Kingdom.Point(x, z));
            }

            if (!shape.isEmpty()) {
                kingdoms.add(new Kingdom(label, color, shape));
            }
        }
    }

    private int extractInt(String text, String regex) {
        Matcher matcher = Pattern.compile(regex).matcher(text);
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : 0;
    }

    public List<Kingdom> getKingdoms() {
        return kingdoms;
    }

    public Kingdom getKingdomAt(double x, double z) {
        for (Kingdom kingdom : kingdoms) {
            if (kingdom.contains(x, z)) {
                return kingdom;
            }
        }
        return null;
    }
}
