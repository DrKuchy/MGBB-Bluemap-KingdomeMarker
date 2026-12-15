/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.bukkit.Color
 */
package de.deinserver.bluemapkingdommarker;

import de.deinserver.bluemapkingdommarker.BlueMapKingdomMarker;
import de.deinserver.bluemapkingdommarker.Kingdom;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.Color;

public class KingdomManager {
    private final BlueMapKingdomMarker plugin;
    private final List<Kingdom> kingdoms = new ArrayList<Kingdom>();

    public KingdomManager(BlueMapKingdomMarker plugin) {
        this.plugin = plugin;
    }

    public void loadKingdoms() {
        this.kingdoms.clear();
        String filePath = this.plugin.getConfig().getString("bluemap-file", "/home/container/plugins/BlueMap/maps/world_one_normal.conf");
        File file = new File(filePath);
        if (!file.isFile()) {
            this.plugin.getLogger().warning("BlueMap-Datei nicht gefunden: " + filePath);
            return;
        }
        try {
            String content = Files.readString(file.toPath());
            this.parseConf(content);
            this.plugin.getLogger().info(this.kingdoms.size() + " K\u00f6nigreiche erfolgreich aus BlueMap geladen!");
        }
        catch (Exception e) {
            this.plugin.getLogger().severe("Fehler beim Lesen der BlueMap-Datei: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void parseConf(String content) {
        Pattern markerPattern = Pattern.compile("(?m)^[ \\t]*[A-Za-z0-9_-]+[ \\t]*:[ \\t]*\\{\\s*type\\s*:\\s*\"extrude\"");
        Matcher matcher = markerPattern.matcher(content);
        while (matcher.find()) {
            List<Kingdom.Point> shape;
            int open = content.indexOf(123, matcher.start());
            int close = this.findMatchingBrace(content, open);
            if (close < 0) {
                this.plugin.getLogger().warning("Ein Extrude-Marker ist nicht korrekt geschlossen.");
                continue;
            }
            String block = content.substring(open + 1, close);
            String label = this.extractString(block, "label");
            if (label == null || label.isBlank() || (shape = this.extractShape(block)).size() < 3) continue;
            Color color = this.extractColor(block, "line-color");
            if (color == null) {
                color = this.extractColor(block, "fill-color");
            }
            if (color == null) {
                color = Color.fromRGB((int)200, (int)200, (int)200);
            }
            this.kingdoms.add(new Kingdom(label, color, shape));
        }
    }

    private List<Kingdom.Point> extractShape(String block) {
        ArrayList<Kingdom.Point> shape = new ArrayList<Kingdom.Point>();
        Matcher shapeMatcher = Pattern.compile("\\bshape\\s*:\\s*\\[(.*?)]", 32).matcher(block);
        if (!shapeMatcher.find()) {
            return shape;
        }
        String shapeContent = shapeMatcher.group(1);
        Matcher pointMatcher = Pattern.compile("\\{\\s*x\\s*:\\s*(-?\\d+(?:\\.\\d+)?)\\s*,\\s*z\\s*:\\s*(-?\\d+(?:\\.\\d+)?)\\s*}").matcher(shapeContent);
        while (pointMatcher.find()) {
            double x = Double.parseDouble(pointMatcher.group(1));
            double z = Double.parseDouble(pointMatcher.group(2));
            shape.add(new Kingdom.Point(x, z));
        }
        return shape;
    }

    private String extractString(String block, String key) {
        Matcher matcher = Pattern.compile("\\b" + Pattern.quote(key) + "\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"").matcher(block);
        if (!matcher.find()) {
            return null;
        }
        return matcher.group(1).replace("\\\"", "\"").replace("\\\\", "\\");
    }

    private Color extractColor(String block, String key) {
        Matcher colorMatcher = Pattern.compile("\\b" + Pattern.quote(key) + "\\s*:\\s*\\{([^}]*)}").matcher(block);
        if (!colorMatcher.find()) {
            return null;
        }
        String colorBlock = colorMatcher.group(1);
        Integer r = this.extractInt(colorBlock, "r");
        Integer g = this.extractInt(colorBlock, "g");
        Integer b = this.extractInt(colorBlock, "b");
        if (r == null || g == null || b == null) {
            return null;
        }
        return Color.fromRGB((int)this.clamp(r), (int)this.clamp(g), (int)this.clamp(b));
    }

    private Integer extractInt(String text, String key) {
        Matcher matcher = Pattern.compile("\\b" + Pattern.quote(key) + "\\s*:\\s*(\\d+)").matcher(text);
        return matcher.find() ? Integer.valueOf(Integer.parseInt(matcher.group(1))) : null;
    }

    private int clamp(int value) {
        return Math.max(0, Math.min(255, value));
    }

    private int findMatchingBrace(String text, int openIndex) {
        if (openIndex < 0 || text.charAt(openIndex) != '{') {
            return -1;
        }
        int depth = 0;
        boolean inString = false;
        boolean escaped = false;
        boolean inComment = false;
        for (int i = openIndex; i < text.length(); ++i) {
            char c = text.charAt(i);
            if (inComment) {
                if (c != '\n') continue;
                inComment = false;
                continue;
            }
            if (inString) {
                if (escaped) {
                    escaped = false;
                    continue;
                }
                if (c == '\\') {
                    escaped = true;
                    continue;
                }
                if (c != '\"') continue;
                inString = false;
                continue;
            }
            if (c == '\"') {
                inString = true;
                continue;
            }
            if (c == '#') {
                inComment = true;
                continue;
            }
            if (c == '{') {
                ++depth;
                continue;
            }
            if (c != '}' || --depth != 0) continue;
            return i;
        }
        return -1;
    }

    public List<Kingdom> getKingdoms() {
        return this.kingdoms;
    }

    public Kingdom getKingdomAt(double x, double z) {
        for (Kingdom kingdom : this.kingdoms) {
            if (!kingdom.contains(x, z)) continue;
            return kingdom;
        }
        return null;
    }
}

