package net.caesar.addon.advanced.modules;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.class_1799;
import net.minecraft.class_2561;
import net.minecraft.class_9290;
import net.minecraft.class_9334;

/** Reads server texts (small caps, $ prices) the same way the Anubis DonutSMP macros do. */
final class AhText {
    private static final Pattern FORMATTING = Pattern.compile("§.");
    private static final Pattern MONEY_ANY = Pattern.compile("\\$?[ \\t]*([0-9][0-9,]*(?:\\.[0-9]+)?)[ \\t]*([kmb])?(?![a-z])");
    private static final Pattern DOLLARS = Pattern.compile("\\$[ \\t]*([0-9][0-9,]*(?:\\.[0-9]+)?)[ \\t]*([kmb])?(?![a-z])");
    private static final String SMALL_CAPS = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘʀѕꜱᴛᴜᴠᴡʏᴢ";
    private static final String SMALL_CAPS_PLAIN = "abcdefghijklmnoprsstuvwyz";

    private AhText() {
    }

    static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        String text = FORMATTING.matcher(raw).replaceAll("");
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); ++i) {
            char c = text.charAt(i);
            int small = SMALL_CAPS.indexOf(c);
            if (small >= 0) {
                out.append(SMALL_CAPS_PLAIN.charAt(small));
            } else if (c == '➜' || c == '→') {
                out.append('-');
            } else {
                out.append(c);
            }
        }
        return out.toString().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
    }

    static String key(String raw) {
        String text = normalize(raw);
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); ++i) {
            char c = text.charAt(i);
            if (c >= 'a' && c <= 'z' || c >= '0' && c <= '9') {
                out.append(c);
            }
        }
        return out.toString();
    }

    static boolean isAuctionTitle(class_2561 title) {
        String t = normalize(title == null ? "" : title.getString());
        if (t.contains("order") || t.contains("confirm") || t.contains("sell") || t.contains("your ")) {
            return false;
        }
        return t.contains("auction") || t.contains("market") || t.equals("ah") || t.startsWith("ah ") || t.contains(" ah ");
    }

    static List<String> lore(class_1799 stack) {
        List<String> out = new ArrayList<>();
        class_9290 lore = stack.method_58694(class_9334.field_49632);
        if (lore != null) {
            for (class_2561 line : lore.comp_2400()) {
                out.add(line.getString());
            }
        }
        return out;
    }

    /** Price of the whole listing from its lore, or -1. */
    static double listingPrice(class_1799 stack) {
        List<String> lore = lore(stack);
        for (String line : lore) {
            String clean = withoutBullet(normalize(line));
            if (!clean.startsWith("price")) {
                continue;
            }
            List<Double> values = clean.contains("$") ? find(DOLLARS, clean) : find(MONEY_ANY, clean.substring(5));
            return values.isEmpty() ? -1.0 : values.get(0);
        }
        double found = -1.0;
        for (String line : lore) {
            String clean = normalize(line);
            if (!clean.contains("$") || clean.contains("balance")) {
                continue;
            }
            for (double value : find(DOLLARS, clean)) {
                if (found > 0.0 && Math.abs(found - value) >= 1.0) {
                    return -1.0;
                }
                found = value;
            }
        }
        return found;
    }

    static String money(double value) {
        if (value >= 1.0E9) {
            return "$" + trim(value / 1.0E9) + "b";
        }
        if (value >= 1.0E6) {
            return "$" + trim(value / 1.0E6) + "m";
        }
        if (value >= 1000.0) {
            return "$" + trim(value / 1000.0) + "k";
        }
        return "$" + (value >= 10.0 ? Long.toString(Math.round(value)) : trim(value));
    }

    private static String trim(double value) {
        String text = String.format(Locale.ROOT, "%.2f", value);
        return text.contains(".") ? text.replaceAll("0+$", "").replaceAll("\\.$", "") : text;
    }

    private static List<Double> find(Pattern pattern, String text) {
        List<Double> out = new ArrayList<>();
        Matcher matcher = pattern.matcher(text);
        while (matcher.find()) {
            double value = scale(matcher.group(1), matcher.group(2));
            if (value > 0.0) {
                out.add(value);
            }
        }
        return out;
    }

    private static double scale(String number, String suffix) {
        double value;
        try {
            value = Double.parseDouble(number.replace(",", ""));
        } catch (NumberFormatException e) {
            return -1.0;
        }
        if (suffix == null) {
            return value;
        }
        return switch (suffix) {
            case "k" -> value * 1000.0;
            case "m" -> value * 1000000.0;
            case "b" -> value * 1.0E9;
            default -> value;
        };
    }

    private static String withoutBullet(String text) {
        int start = 0;
        while (start < text.length() && !Character.isLetterOrDigit(text.charAt(start))) {
            ++start;
        }
        return text.substring(start);
    }
}
