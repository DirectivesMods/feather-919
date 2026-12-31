package net.minecraft.world.gen.chunk;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.biome.Biome;

public class FlatWorldGeneratorSettings {
    private final List<FlatWorldLayer> layers = Lists.newArrayList();
    private final Map<String, Map<String, String>> features = Maps.newHashMap();
    private int biome;

    public int getBiome() {
        return this.biome;
    }

    public void setBiome(int biome) {
        this.biome = biome;
    }

    public Map<String, Map<String, String>> getFeatures() {
        return this.features;
    }

    public List<FlatWorldLayer> getLayers() {
        return this.layers;
    }

    public void processLayers() {
        int i = 0;

        for (FlatWorldLayer flatWorldLayer : this.layers) {
            flatWorldLayer.setY(i);
            i += flatWorldLayer.getSize();
        }
    }

    @Override
    public String toString() {
        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder.append(3);
        stringBuilder.append(";");

        for (int i = 0; i < this.layers.size(); i++) {
            if (i > 0) {
                stringBuilder.append(",");
            }

            stringBuilder.append(this.layers.get(i).toString());
        }

        stringBuilder.append(";");
        stringBuilder.append(this.biome);
        if (!this.features.isEmpty()) {
            stringBuilder.append(";");
            int j = 0;

            for (Entry<String, Map<String, String>> entry : this.features.entrySet()) {
                if (j++ > 0) {
                    stringBuilder.append(",");
                }

                stringBuilder.append(entry.getKey().toLowerCase());
                Map<String, String> map = entry.getValue();
                if (!map.isEmpty()) {
                    stringBuilder.append("(");
                    int k = 0;

                    for (Entry<String, String> entry2 : map.entrySet()) {
                        if (k++ > 0) {
                            stringBuilder.append(" ");
                        }

                        stringBuilder.append(entry2.getKey());
                        stringBuilder.append("=");
                        stringBuilder.append(entry2.getValue());
                    }

                    stringBuilder.append(")");
                }
            }
        } else {
            stringBuilder.append(";");
        }

        return stringBuilder.toString();
    }

    private static FlatWorldLayer parseLayer(int biomeId, String preset, int y) {
        String[] strings = biomeId >= 3 ? preset.split("\\*", 2) : preset.split("x", 2);
        int i = 1;
        int j = 0;
        if (strings.length == 2) {
            try {
                i = Integer.parseInt(strings[0]);
                if (y + i >= 256) {
                    i = 256 - y;
                }

                if (i < 0) {
                    i = 0;
                }
            } catch (Throwable throwable) {
                return null;
            }
        }

        Block block = null;

        try {
            String string = strings[strings.length - 1];
            if (biomeId < 3) {
                strings = string.split(":", 2);
                if (strings.length > 1) {
                    j = Integer.parseInt(strings[1]);
                }

                block = Block.byId(Integer.parseInt(strings[0]));
            } else {
                strings = string.split(":", 3);
                block = strings.length > 1 ? Block.byKey(strings[0] + ":" + strings[1]) : null;
                if (block != null) {
                    j = strings.length > 2 ? Integer.parseInt(strings[2]) : 0;
                } else {
                    block = Block.byKey(strings[0]);
                    if (block != null) {
                        j = strings.length > 1 ? Integer.parseInt(strings[1]) : 0;
                    }
                }

                if (block == null) {
                    return null;
                }
            }

            if (block == Blocks.AIR) {
                j = 0;
            }

            if (j < 0 || j > 15) {
                j = 0;
            }
        } catch (Throwable throwable2) {
            return null;
        }

        FlatWorldLayer flatWorldLayer = new FlatWorldLayer(biomeId, i, block, j);
        flatWorldLayer.setY(y);
        return flatWorldLayer;
    }

    private static List<FlatWorldLayer> getLayers(int biomeId, String preset) {
        if (preset != null && preset.length() >= 1) {
            List<FlatWorldLayer> list = Lists.newArrayList();
            String[] strings = preset.split(",");
            int i = 0;

            for (String string : strings) {
                FlatWorldLayer flatWorldLayer = parseLayer(biomeId, string, i);
                if (flatWorldLayer == null) {
                    return null;
                }

                list.add(flatWorldLayer);
                i += flatWorldLayer.getSize();
            }

            return list;
        } else {
            return null;
        }
    }

    public static FlatWorldGeneratorSettings of(String s) {
        if (s == null) {
            return ofDefault();
        }

        String[] strings = s.split(";", -1);
        int i = strings.length == 1 ? 0 : MathHelper.parseInt(strings[0], 0);
        if (i >= 0 && i <= 3) {
            FlatWorldGeneratorSettings flatWorldGeneratorSettings = new FlatWorldGeneratorSettings();
            int j = strings.length == 1 ? 0 : 1;
            List<FlatWorldLayer> list = getLayers(i, strings[j++]);
            if (list != null && !list.isEmpty()) {
                flatWorldGeneratorSettings.getLayers().addAll(list);
                flatWorldGeneratorSettings.processLayers();
                int k = Biome.PLAINS.id;
                if (i > 0 && strings.length > j) {
                    k = MathHelper.parseInt(strings[j++], k);
                }

                flatWorldGeneratorSettings.setBiome(k);
                if (i > 0 && strings.length > j) {
                    String[] strings2 = strings[j++].toLowerCase().split(",");

                    for (String string : strings2) {
                        String[] strings4 = string.split("\\(", 2);
                        Map<String, String> map = Maps.newHashMap();
                        if (strings4[0].length() > 0) {
                            flatWorldGeneratorSettings.getFeatures().put(strings4[0], map);
                            if (strings4.length > 1 && strings4[1].endsWith(")") && strings4[1].length() > 1) {
                                String[] strings5 = strings4[1].substring(0, strings4[1].length() - 1).split(" ");

                                for (int n = 0; n < strings5.length; n++) {
                                    String[] strings6 = strings5[n].split("=", 2);
                                    if (strings6.length == 2) {
                                        map.put(strings6[0], strings6[1]);
                                    }
                                }
                            }
                        }
                    }
                } else {
                    flatWorldGeneratorSettings.getFeatures().put("village", Maps.newHashMap());
                }

                return flatWorldGeneratorSettings;
            } else {
                return ofDefault();
            }
        } else {
            return ofDefault();
        }
    }

    public static FlatWorldGeneratorSettings ofDefault() {
        FlatWorldGeneratorSettings flatWorldGeneratorSettings = new FlatWorldGeneratorSettings();
        flatWorldGeneratorSettings.setBiome(Biome.PLAINS.id);
        flatWorldGeneratorSettings.getLayers().add(new FlatWorldLayer(1, Blocks.BEDROCK));
        flatWorldGeneratorSettings.getLayers().add(new FlatWorldLayer(2, Blocks.DIRT));
        flatWorldGeneratorSettings.getLayers().add(new FlatWorldLayer(1, Blocks.GRASS));
        flatWorldGeneratorSettings.processLayers();
        flatWorldGeneratorSettings.getFeatures().put("village", Maps.newHashMap());
        return flatWorldGeneratorSettings;
    }
}
