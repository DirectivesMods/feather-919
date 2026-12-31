package net.minecraft.entity.living.effect;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import net.minecraft.client.util.IntegerBuffer;

public class PotionHelper {
    public static final String NONE = null;
    public static final String SUGAR = "-0+1-2-3&4-4+13";
    public static final String GHAST_TEAR = "+0-1-2-3&4-4+13";
    public static final String SPIDER_EYE = "-0-1+2-3&4-4+13";
    public static final String FERMENTED_SPIDER_EYE = "-0+3-4+13";
    public static final String GLISTERING_MELON = "+0-1+2-3&4-4+13";
    public static final String BLAZE_POWDER = "+0-1-2+3&4-4+13";
    public static final String MAGMA_CREAM = "+0+1-2-3&4-4+13";
    public static final String REDSTONE = "-5+6-7";
    public static final String GLOWSTONE = "+5-6-7";
    public static final String GUNPOWDER = "+14&13-13";
    public static final String GOLDEN_CARROT = "-0+1+2-3+13&4-4";
    public static final String PUFFERFISH = "+0-1+2+3+13&4-4";
    public static final String JUMP_BOOST = "+0+1-2+3&4-4+13";
    private static final Map<Integer, String> DURATION_RECIPES = Maps.newHashMap();
    private static final Map<Integer, String> AMPLIFIER_RECIPES = Maps.newHashMap();
    private static final Map<Integer, Integer> COLOR_CACHE = Maps.newHashMap();
    private static final String[] PREFIXES = new String[]{
        "potion.prefix.mundane",
        "potion.prefix.uninteresting",
        "potion.prefix.bland",
        "potion.prefix.clear",
        "potion.prefix.milky",
        "potion.prefix.diffuse",
        "potion.prefix.artless",
        "potion.prefix.thin",
        "potion.prefix.awkward",
        "potion.prefix.flat",
        "potion.prefix.bulky",
        "potion.prefix.bungling",
        "potion.prefix.buttered",
        "potion.prefix.smooth",
        "potion.prefix.suave",
        "potion.prefix.debonair",
        "potion.prefix.thick",
        "potion.prefix.elegant",
        "potion.prefix.fancy",
        "potion.prefix.charming",
        "potion.prefix.dashing",
        "potion.prefix.refined",
        "potion.prefix.cordial",
        "potion.prefix.sparkling",
        "potion.prefix.potent",
        "potion.prefix.foul",
        "potion.prefix.odorless",
        "potion.prefix.rank",
        "potion.prefix.harsh",
        "potion.prefix.acrid",
        "potion.prefix.gross",
        "potion.prefix.stinky"
    };

    public static boolean isFlagEnabled(int metadata, int flag) {
        return (metadata & 1 << flag) != 0;
    }

    private static int getFlag(int metadata, int flag) {
        return isFlagEnabled(metadata, flag) ? 1 : 0;
    }

    private static int getFlagInverse(int metadata, int flag) {
        return isFlagEnabled(metadata, flag) ? 0 : 1;
    }

    public static int getPrefixIndex(int metadata) {
        return buildPotionId(metadata, 5, 4, 3, 2, 1);
    }

    public static int getColor(Collection<StatusEffectInstance> effects) {
        int i = 3694022;
        if (effects != null && !effects.isEmpty()) {
            float f = 0.0F;
            float g = 0.0F;
            float h = 0.0F;
            float j = 0.0F;

            for (StatusEffectInstance statusEffectInstance : effects) {
                if (statusEffectInstance.hasParticles()) {
                    int k = StatusEffect.BY_ID[statusEffectInstance.getId()].getPotionColor();

                    for (int l = 0; l <= statusEffectInstance.getAmplifier(); l++) {
                        f += (k >> 16 & 0xFF) / 255.0F;
                        g += (k >> 8 & 0xFF) / 255.0F;
                        h += (k >> 0 & 0xFF) / 255.0F;
                        j++;
                    }
                }
            }

            if (j == 0.0F) {
                return 0;
            }

            f = f / j * 255.0F;
            g = g / j * 255.0F;
            h = h / j * 255.0F;
            return (int)f << 16 | (int)g << 8 | (int)h;
        } else {
            return i;
        }
    }

    public static boolean isAllAmbient(Collection<StatusEffectInstance> effects) {
        for (StatusEffectInstance statusEffectInstance : effects) {
            if (!statusEffectInstance.isAmbient()) {
                return false;
            }
        }

        return true;
    }

    public static int getColor(int metadata, boolean custom) {
        Integer integer = IntegerBuffer.get(metadata);
        if (!custom) {
            if (COLOR_CACHE.containsKey(integer)) {
                return COLOR_CACHE.get(integer);
            }

            int i = getColor(getStatusEffects(integer, false));
            COLOR_CACHE.put(integer, i);
            return i;
        } else {
            return getColor(getStatusEffects(integer, true));
        }
    }

    public static String getPrefix(int metadata) {
        int i = getPrefixIndex(metadata);
        return PREFIXES[i];
    }

    private static int evaluateMetadata(boolean invert, boolean multiply, boolean negate, int operator, int operand, int multiplier, int metadata) {
        int i = 0;
        if (invert) {
            i = getFlagInverse(metadata, operand);
        } else if (operator != -1) {
            if (operator == 0 && countSetFlags(metadata) == operand) {
                i = 1;
            } else if (operator == 1 && countSetFlags(metadata) > operand) {
                i = 1;
            } else if (operator == 2 && countSetFlags(metadata) < operand) {
                i = 1;
            }
        } else {
            i = getFlag(metadata, operand);
        }

        if (multiply) {
            i *= multiplier;
        }

        if (negate) {
            i *= -1;
        }

        return i;
    }

    private static int countSetFlags(int metadata) {
        int i;
        for (i = 0; metadata > 0; i++) {
            metadata &= metadata - 1;
        }

        return i;
    }

    private static int parseRecipe(String recipe, int from, int to, int metadata) {
        if (from < recipe.length() && to >= 0 && from < to) {
            int i = recipe.indexOf(124, from);
            if (i >= 0 && i < to) {
                int j = parseRecipe(recipe, from, i - 1, metadata);
                if (j > 0) {
                    return j;
                }

                int k = parseRecipe(recipe, i + 1, to, metadata);
                return k > 0 ? k : 0;
            } else {
                int l = recipe.indexOf(38, from);
                if (l >= 0 && l < to) {
                    int m = parseRecipe(recipe, from, l - 1, metadata);
                    if (m <= 0) {
                        return 0;
                    } else {
                        int n = parseRecipe(recipe, l + 1, to, metadata);
                        if (n <= 0) {
                            return 0;
                        } else {
                            return m > n ? m : n;
                        }
                    }
                } else {
                    boolean bl = false;
                    boolean bl2 = false;
                    boolean bl3 = false;
                    boolean bl4 = false;
                    boolean bl5 = false;
                    int o = -1;
                    int p = 0;
                    int q = 0;
                    int r = 0;

                    for (int s = from; s < to; s++) {
                        char c = recipe.charAt(s);
                        if (c >= '0' && c <= '9') {
                            if (bl) {
                                q = c - '0';
                                bl2 = true;
                            } else {
                                p *= 10;
                                p += c - '0';
                                bl3 = true;
                            }
                        } else if (c == '*') {
                            bl = true;
                        } else if (c == '!') {
                            if (bl3) {
                                r += evaluateMetadata(bl4, bl2, bl5, o, p, q, metadata);
                                bl4 = false;
                                bl5 = false;
                                bl = false;
                                bl2 = false;
                                bl3 = false;
                                q = 0;
                                p = 0;
                                o = -1;
                            }

                            bl4 = true;
                        } else if (c == '-') {
                            if (bl3) {
                                r += evaluateMetadata(bl4, bl2, bl5, o, p, q, metadata);
                                bl4 = false;
                                bl5 = false;
                                bl = false;
                                bl2 = false;
                                bl3 = false;
                                q = 0;
                                p = 0;
                                o = -1;
                            }

                            bl5 = true;
                        } else if (c != '=' && c != '<' && c != '>') {
                            if (c == '+' && bl3) {
                                r += evaluateMetadata(bl4, bl2, bl5, o, p, q, metadata);
                                bl4 = false;
                                bl5 = false;
                                bl = false;
                                bl2 = false;
                                bl3 = false;
                                q = 0;
                                p = 0;
                                o = -1;
                            }
                        } else {
                            if (bl3) {
                                r += evaluateMetadata(bl4, bl2, bl5, o, p, q, metadata);
                                bl4 = false;
                                bl5 = false;
                                bl = false;
                                bl2 = false;
                                bl3 = false;
                                q = 0;
                                p = 0;
                                o = -1;
                            }

                            if (c == '=') {
                                o = 0;
                            } else if (c == '<') {
                                o = 2;
                            } else if (c == '>') {
                                o = 1;
                            }
                        }
                    }

                    if (bl3) {
                        r += evaluateMetadata(bl4, bl2, bl5, o, p, q, metadata);
                    }

                    return r;
                }
            }
        } else {
            return 0;
        }
    }

    public static List<StatusEffectInstance> getStatusEffects(int metadata, boolean custom) {
        List<StatusEffectInstance> list = null;

        for (StatusEffect statusEffect : StatusEffect.BY_ID) {
            if (statusEffect != null && (!statusEffect.isUsable() || custom)) {
                String string = DURATION_RECIPES.get(statusEffect.getId());
                if (string != null) {
                    int k = parseRecipe(string, 0, string.length(), metadata);
                    if (k > 0) {
                        int l = 0;
                        String string2 = AMPLIFIER_RECIPES.get(statusEffect.getId());
                        if (string2 != null) {
                            l = parseRecipe(string2, 0, string2.length(), metadata);
                            if (l < 0) {
                                l = 0;
                            }
                        }

                        if (statusEffect.isInstant()) {
                            k = 1;
                        } else {
                            k = 1200 * (k * 3 + (k - 1) * 2);
                            k >>= l;
                            k = (int)Math.round(k * statusEffect.getDurationMultiplier());
                            if ((metadata & 16384) != 0) {
                                k = (int)Math.round(k * 0.75 + 0.5);
                            }
                        }

                        if (list == null) {
                            list = Lists.newArrayList();
                        }

                        StatusEffectInstance statusEffectInstance = new StatusEffectInstance(statusEffect.getId(), k, l);
                        if ((metadata & 16384) != 0) {
                            statusEffectInstance.setSplash(true);
                        }

                        list.add(statusEffectInstance);
                    }
                }
            }
        }

        return list;
    }

    private static int modifyMetadata(int metadata, int flag, boolean disable, boolean toggle, boolean require) {
        if (require) {
            if (!isFlagEnabled(metadata, flag)) {
                return 0;
            }
        } else if (disable) {
            metadata &= ~(1 << flag);
        } else if (toggle) {
            if ((metadata & 1 << flag) == 0) {
                metadata |= 1 << flag;
            } else {
                metadata &= ~(1 << flag);
            }
        } else {
            metadata |= 1 << flag;
        }

        return metadata;
    }

    public static int applyIngredient(int metadata, String ingredient) {
        int i = 0;
        int j = ingredient.length();
        boolean bl = false;
        boolean bl2 = false;
        boolean bl3 = false;
        boolean bl4 = false;
        int k = 0;

        for (int l = i; l < j; l++) {
            char c = ingredient.charAt(l);
            if (c >= '0' && c <= '9') {
                k *= 10;
                k += c - '0';
                bl = true;
            } else if (c == '!') {
                if (bl) {
                    metadata = modifyMetadata(metadata, k, bl3, bl2, bl4);
                    bl4 = false;
                    bl2 = false;
                    bl3 = false;
                    bl = false;
                    k = 0;
                }

                bl2 = true;
            } else if (c == '-') {
                if (bl) {
                    metadata = modifyMetadata(metadata, k, bl3, bl2, bl4);
                    bl4 = false;
                    bl2 = false;
                    bl3 = false;
                    bl = false;
                    k = 0;
                }

                bl3 = true;
            } else if (c == '+') {
                if (bl) {
                    metadata = modifyMetadata(metadata, k, bl3, bl2, bl4);
                    bl4 = false;
                    bl2 = false;
                    bl3 = false;
                    bl = false;
                    k = 0;
                }
            } else if (c == '&') {
                if (bl) {
                    metadata = modifyMetadata(metadata, k, bl3, bl2, bl4);
                    bl4 = false;
                    bl2 = false;
                    bl3 = false;
                    bl = false;
                    k = 0;
                }

                bl4 = true;
            }
        }

        if (bl) {
            metadata = modifyMetadata(metadata, k, bl3, bl2, bl4);
        }

        return metadata & 32767;
    }

    public static int buildPotionId(int metadata, int flag1, int flag2, int flag3, int flag4, int flag5) {
        return (isFlagEnabled(metadata, flag1) ? 16 : 0)
            | (isFlagEnabled(metadata, flag2) ? 8 : 0)
            | (isFlagEnabled(metadata, flag3) ? 4 : 0)
            | (isFlagEnabled(metadata, flag4) ? 2 : 0)
            | (isFlagEnabled(metadata, flag5) ? 1 : 0);
    }

    static {
        DURATION_RECIPES.put(StatusEffect.REGENERATION.getId(), "0 & !1 & !2 & !3 & 0+6");
        DURATION_RECIPES.put(StatusEffect.SPEED.getId(), "!0 & 1 & !2 & !3 & 1+6");
        DURATION_RECIPES.put(StatusEffect.FIRE_RESISTANCE.getId(), "0 & 1 & !2 & !3 & 0+6");
        DURATION_RECIPES.put(StatusEffect.INSTANT_HEALTH.getId(), "0 & !1 & 2 & !3");
        DURATION_RECIPES.put(StatusEffect.POISON.getId(), "!0 & !1 & 2 & !3 & 2+6");
        DURATION_RECIPES.put(StatusEffect.WEAKNESS.getId(), "!0 & !1 & !2 & 3 & 3+6");
        DURATION_RECIPES.put(StatusEffect.INSTANT_DAMAGE.getId(), "!0 & !1 & 2 & 3");
        DURATION_RECIPES.put(StatusEffect.SLOWNESS.getId(), "!0 & 1 & !2 & 3 & 3+6");
        DURATION_RECIPES.put(StatusEffect.STRENGTH.getId(), "0 & !1 & !2 & 3 & 3+6");
        DURATION_RECIPES.put(StatusEffect.NIGHTVISION.getId(), "!0 & 1 & 2 & !3 & 2+6");
        DURATION_RECIPES.put(StatusEffect.INVISIBILITY.getId(), "!0 & 1 & 2 & 3 & 2+6");
        DURATION_RECIPES.put(StatusEffect.WATER_BREATHING.getId(), "0 & !1 & 2 & 3 & 2+6");
        DURATION_RECIPES.put(StatusEffect.JUMP_BOOST.getId(), "0 & 1 & !2 & 3 & 3+6");
        AMPLIFIER_RECIPES.put(StatusEffect.SPEED.getId(), "5");
        AMPLIFIER_RECIPES.put(StatusEffect.HASTE.getId(), "5");
        AMPLIFIER_RECIPES.put(StatusEffect.STRENGTH.getId(), "5");
        AMPLIFIER_RECIPES.put(StatusEffect.REGENERATION.getId(), "5");
        AMPLIFIER_RECIPES.put(StatusEffect.INSTANT_DAMAGE.getId(), "5");
        AMPLIFIER_RECIPES.put(StatusEffect.INSTANT_HEALTH.getId(), "5");
        AMPLIFIER_RECIPES.put(StatusEffect.RESISTANCE.getId(), "5");
        AMPLIFIER_RECIPES.put(StatusEffect.POISON.getId(), "5");
        AMPLIFIER_RECIPES.put(StatusEffect.JUMP_BOOST.getId(), "5");
    }
}
