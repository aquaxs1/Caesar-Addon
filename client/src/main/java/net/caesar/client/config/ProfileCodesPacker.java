/*
 * Decompiled with CFR 0.152.
 */
package net.caesar.client.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.stream.JsonWriter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.zip.CRC32;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;
import net.caesar.client.config.ShareDictionary;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(value=EnvType.CLIENT)
final class ProfileCodesPacker {
    static final String ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz!#$%&()+,-./;<=>?@[]^{}";
    private static final int END = 0;
    private static final int OBJECT = 1;
    private static final int ARRAY = 2;
    private static final int NULL = 3;
    private static final int FALSE = 4;
    private static final int TRUE = 5;
    private static final int STRING = 6;
    private static final int INT = 7;
    private static final int DECIMAL = 8;
    private static final int FLOAT = 9;
    private static final int NUMBER_TEXT = 10;
    private static final int HEX8 = 11;
    private static final int WORD = 12;
    private static final int COLOR_CHANGE = 13;
    private static final int SMALL_INT = 16;
    private static final int SMALL_MIN = -1;
    private static final int SMALL_MAX = 14;
    private static final int SHORT_WORD = 32;
    private static final int SHORT_WORDS = 224;
    private static final int MAX_DEPTH = 64;
    private static final int MAX_SCALE = 400;
    private static final int STORED_FLAG = 32768;
    private static final int[] DIGIT = new int[128];
    private static final String SAMPLE = "{\"format\":2,\"module\":\"esp\",\"settings\":{\"color\":\"FFC8404A\",\"range\":6,\"mode\":\"Box\"},\"caesarProfile\":2,\"name\":\"Profile\",\"data\":{\"modules\":{\"version\":3,\"modules\":{\"esp\":{\"enabled\":true,\"keybind\":82,\"settings\":{\"color\":\"FFC8404A\",\"range\":6}},\"freecam\":{\"keybind\":85,\"holdMode\":true},\"hud\":{\"enabled\":true},\"sprint\":{\"enabled\":true},\"fullbright\":{\"enabled\":true},\"nametags\":{\"enabled\":true,\"settings\":{\"scale\":1.5}}}},\"hud\":{\"layout\":{\"version\":4,\"elements\":[{\"id\":\"info_bar\",\"x\":4,\"y\":4,\"width\":120,\"height\":12,\"visible\":true,\"scale\":1,\"anchorX\":0,\"anchorBottom\":false,\"refScreenW\":960,\"refScreenH\":505,\"autoPlaced\":false,\"placedGuiScale\":2,\"placedUiScale\":1},{\"id\":\"module_list\",\"x\":4,\"y\":4,\"width\":120,\"height\":12,\"visible\":true,\"scale\":1,\"anchorX\":2,\"anchorBottom\":false,\"refScreenW\":960,\"refScreenH\":505,\"autoPlaced\":true,\"placedGuiScale\":2,\"placedUiScale\":1}]},\"theme\":{\"hud_info_bar.color\":{\"r\":0.5,\"g\":0.5,\"b\":0.5,\"a\":1},\"hud_info_bar.opacity\":0.6}},\"theme\":{\"accent\":{\"r\":0.5,\"g\":0.5,\"b\":0.5,\"a\":1},\"panels.background\":\"Flow\"},\"friends\":[]}}";
    private static byte[] dictionary;
    private static Map<String, Integer> wordIndex;

    private ProfileCodesPacker() {
    }

    static boolean isDigit(char c) {
        return c < '\u0080' && DIGIT[c] >= 0;
    }

    static String pack(JsonObject jsonObject) {
        byte[] byArray = ProfileCodesPacker.tokens(jsonObject);
        byte[] byArray2 = ProfileCodesPacker.deflate(byArray);
        boolean bl = byArray2.length >= byArray.length;
        byte[] byArray3 = bl ? byArray : byArray2;
        int n = ProfileCodesPacker.check(byArray) | (bl ? 32768 : 0);
        byte[] byArray4 = Arrays.copyOf(byArray3, byArray3.length + 2);
        byArray4[byArray3.length] = (byte)(n >>> 8);
        byArray4[byArray3.length + 1] = (byte)n;
        return ProfileCodesPacker.base85(byArray4);
    }

    static String unpack(String string, int n) throws IOException {
        byte[] byArray;
        byte[] byArray2 = ProfileCodesPacker.unbase85(string);
        if (byArray2.length < 3) {
            throw new IOException("too short");
        }
        int n2 = (byArray2[byArray2.length - 2] & 0xFF) << 8 | byArray2[byArray2.length - 1] & 0xFF;
        byte[] byArray3 = Arrays.copyOf(byArray2, byArray2.length - 2);
        byte[] byArray4 = byArray = (n2 & 0x8000) != 0 ? byArray3 : ProfileCodesPacker.inflate(byArray3, n);
        if (ProfileCodesPacker.check(byArray) != (n2 & Short.MAX_VALUE)) {
            throw new IOException("checksum");
        }
        return new Reader(byArray, n).document();
    }

    static synchronized byte[] dictionary() {
        if (dictionary == null) {
            dictionary = ProfileCodesPacker.tokens(JsonParser.parseString(SAMPLE).getAsJsonObject());
        }
        return dictionary;
    }

    private static int check(byte[] byArray) {
        CRC32 cRC32 = new CRC32();
        cRC32.update(byArray);
        return (int)cRC32.getValue() & Short.MAX_VALUE;
    }

    private static synchronized Map<String, Integer> words() {
        if (wordIndex == null) {
            List<String> list = ShareDictionary.compactTable();
            HashMap<String, Integer> hashMap = new HashMap<String, Integer>();
            for (int i = 0; i < list.size(); ++i) {
                hashMap.putIfAbsent(list.get(i), i);
            }
            wordIndex = hashMap;
        }
        return wordIndex;
    }

    static byte[] tokens(JsonObject jsonObject) {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream(256);
        ProfileCodesPacker.write(byteArrayOutputStream, jsonObject);
        return byteArrayOutputStream.toByteArray();
    }

    private static void write(ByteArrayOutputStream byteArrayOutputStream, JsonElement jsonElement) {
        if (jsonElement == null || jsonElement.isJsonNull()) {
            byteArrayOutputStream.write(3);
        } else if (jsonElement.isJsonObject()) {
            byteArrayOutputStream.write(1);
            for (Map.Entry<String, JsonElement> entry : jsonElement.getAsJsonObject().entrySet()) {
                ProfileCodesPacker.writeString(byteArrayOutputStream, entry.getKey());
                ProfileCodesPacker.write(byteArrayOutputStream, entry.getValue());
            }
            byteArrayOutputStream.write(0);
        } else if (jsonElement.isJsonArray()) {
            byteArrayOutputStream.write(2);
            for (JsonElement jsonElement2 : jsonElement.getAsJsonArray()) {
                ProfileCodesPacker.write(byteArrayOutputStream, jsonElement2);
            }
            byteArrayOutputStream.write(0);
        } else {
            JsonPrimitive jsonPrimitive = jsonElement.getAsJsonPrimitive();
            if (jsonPrimitive.isBoolean()) {
                byteArrayOutputStream.write(jsonPrimitive.getAsBoolean() ? 5 : 4);
            } else if (jsonPrimitive.isNumber()) {
                ProfileCodesPacker.writeNumber(byteArrayOutputStream, jsonPrimitive.getAsNumber());
            } else {
                ProfileCodesPacker.writeString(byteArrayOutputStream, jsonPrimitive.getAsString());
            }
        }
    }

    private static void writeString(ByteArrayOutputStream byteArrayOutputStream, String string) {
        Integer n = ProfileCodesPacker.words().get(string);
        if (n != null) {
            if (n < 224) {
                byteArrayOutputStream.write(32 + n);
            } else {
                byteArrayOutputStream.write(12);
                ProfileCodesPacker.varint(byteArrayOutputStream, n - 224);
            }
            return;
        }
        if (ProfileCodesPacker.isHex8(string)) {
            byteArrayOutputStream.write(11);
            ProfileCodesPacker.writeHex(byteArrayOutputStream, string);
            return;
        }
        if (ProfileCodesPacker.isColorChange(string)) {
            int n2 = string.charAt(0) - 48;
            if (string.length() > 1) {
                n2 |= 2;
            }
            if (string.length() > 10) {
                n2 |= 4 | string.charAt(11) - 48 << 3;
            }
            byteArrayOutputStream.write(13);
            byteArrayOutputStream.write(n2);
            if (string.length() > 1) {
                ProfileCodesPacker.writeHex(byteArrayOutputStream, string.substring(2, 10));
            }
            if (string.length() > 10) {
                ProfileCodesPacker.writeHex(byteArrayOutputStream, string.substring(13, 21));
            }
            return;
        }
        byte[] byArray = string.getBytes(StandardCharsets.UTF_8);
        byteArrayOutputStream.write(6);
        ProfileCodesPacker.varint(byteArrayOutputStream, byArray.length);
        byteArrayOutputStream.write(byArray, 0, byArray.length);
    }

    private static void writeHex(ByteArrayOutputStream byteArrayOutputStream, String string) {
        long l = Long.parseLong(string, 16);
        for (int i = 24; i >= 0; i -= 8) {
            byteArrayOutputStream.write((int)(l >>> i) & 0xFF);
        }
    }

    private static boolean isColorChange(String string) {
        int n = string.length();
        if (n != 1 && n != 10 && n != 21 || string.charAt(0) != '0' && string.charAt(0) != '1') {
            return false;
        }
        if (!(n < 10 || string.charAt(1) == ' ' && ProfileCodesPacker.isHex8(string.substring(2, 10)))) {
            return false;
        }
        return n != 21 || string.charAt(10) == ' ' && (string.charAt(11) == '0' || string.charAt(11) == '1') && string.charAt(12) == ' ' && ProfileCodesPacker.isHex8(string.substring(13, 21));
    }

    private static boolean isHex8(String string) {
        if (string.length() != 8) {
            return false;
        }
        for (int i = 0; i < 8; ++i) {
            char c = string.charAt(i);
            if (c >= '0' && c <= '9' || c >= 'A' && c <= 'F') continue;
            return false;
        }
        return true;
    }

    private static void writeNumber(ByteArrayOutputStream byteArrayOutputStream, Number number) {
        BigDecimal bigDecimal;
        String string = number.toString();
        if (number instanceof Long || number instanceof Integer || number instanceof Short || number instanceof Byte) {
            ProfileCodesPacker.writeLong(byteArrayOutputStream, number.longValue());
            return;
        }
        try {
            bigDecimal = new BigDecimal(string);
        }
        catch (NumberFormatException numberFormatException) {
            ProfileCodesPacker.writeText(byteArrayOutputStream, string);
            return;
        }
        if (bigDecimal.scale() <= 0 && bigDecimal.compareTo(BigDecimal.valueOf(Long.MAX_VALUE)) <= 0 && bigDecimal.compareTo(BigDecimal.valueOf(Long.MIN_VALUE)) >= 0 && bigDecimal.precision() - bigDecimal.scale() < 19) {
            ProfileCodesPacker.writeLong(byteArrayOutputStream, bigDecimal.longValueExact());
            return;
        }
        ByteArrayOutputStream byteArrayOutputStream2 = null;
        BigInteger bigInteger = bigDecimal.unscaledValue();
        if (bigInteger.bitLength() < 63 && Math.abs(bigDecimal.scale()) <= 400) {
            byteArrayOutputStream2 = new ByteArrayOutputStream(12);
            byteArrayOutputStream2.write(8);
            ProfileCodesPacker.varint(byteArrayOutputStream2, ProfileCodesPacker.zigzag(bigInteger.longValue()));
            ProfileCodesPacker.varint(byteArrayOutputStream2, ProfileCodesPacker.zigzag(bigDecimal.scale()));
        }
        try {
            float f = Float.parseFloat(string);
            if (Float.isFinite(f) && Float.toString(f).equals(string) && (byteArrayOutputStream2 == null || byteArrayOutputStream2.size() > 5)) {
                int n = Float.floatToRawIntBits(f);
                byteArrayOutputStream2 = new ByteArrayOutputStream(5);
                byteArrayOutputStream2.write(9);
                for (int i = 24; i >= 0; i -= 8) {
                    byteArrayOutputStream2.write(n >>> i & 0xFF);
                }
            }
        }
        catch (NumberFormatException numberFormatException) {
            // empty catch block
        }
        if (byteArrayOutputStream2 == null) {
            ProfileCodesPacker.writeText(byteArrayOutputStream, string);
            return;
        }
        byteArrayOutputStream.write(byteArrayOutputStream2.toByteArray(), 0, byteArrayOutputStream2.size());
    }

    private static void writeLong(ByteArrayOutputStream byteArrayOutputStream, long l) {
        if (l >= -1L && l <= 14L) {
            byteArrayOutputStream.write(16 + (int)(l - -1L));
            return;
        }
        byteArrayOutputStream.write(7);
        ProfileCodesPacker.varint(byteArrayOutputStream, ProfileCodesPacker.zigzag(l));
    }

    private static void writeText(ByteArrayOutputStream byteArrayOutputStream, String string) {
        byte[] byArray = string.getBytes(StandardCharsets.UTF_8);
        byteArrayOutputStream.write(10);
        ProfileCodesPacker.varint(byteArrayOutputStream, byArray.length);
        byteArrayOutputStream.write(byArray, 0, byArray.length);
    }

    private static long zigzag(long l) {
        return l << 1 ^ l >> 63;
    }

    private static long unzigzag(long l) {
        return l >>> 1 ^ -(l & 1L);
    }

    private static void varint(ByteArrayOutputStream byteArrayOutputStream, long l) {
        while ((l & 0xFFFFFFFFFFFFFF80L) != 0L) {
            byteArrayOutputStream.write((int)(l & 0x7FL) | 0x80);
            l >>>= 7;
        }
        byteArrayOutputStream.write((int)l);
    }

    private static String word(int n) throws IOException {
        List<String> list = ShareDictionary.compactTable();
        if (n < 0 || n >= list.size()) {
            throw new NewerFormatException();
        }
        return Objects.requireNonNull(list.get(n));
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static byte[] deflate(byte[] byArray) {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream(byArray.length / 2 + 64);
        Deflater deflater = new Deflater(9, true);
        try {
            deflater.setDictionary(ProfileCodesPacker.dictionary());
            deflater.setInput(byArray);
            deflater.finish();
            byte[] byArray2 = new byte[4096];
            while (!deflater.finished()) {
                byteArrayOutputStream.write(byArray2, 0, deflater.deflate(byArray2));
            }
        }
        finally {
            deflater.end();
        }
        return byteArrayOutputStream.toByteArray();
    }

    private static byte[] inflate(byte[] byArray, int n) throws IOException {
        Inflater inflater = new Inflater(true);
        try {
            inflater.setDictionary(ProfileCodesPacker.dictionary());
            inflater.setInput(Arrays.copyOf(byArray, byArray.length + 1));
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream(byArray.length * 4 + 64);
            byte[] byArray2 = new byte[4096];
            while (!inflater.finished()) {
                int n2 = inflater.inflate(byArray2);
                if (n2 == 0 && (inflater.needsInput() || inflater.needsDictionary())) {
                    throw new IOException("truncated");
                }
                byteArrayOutputStream.write(byArray2, 0, n2);
                if (byteArrayOutputStream.size() <= n) continue;
                throw new IOException("too large");
            }
            if (inflater.getRemaining() > 1) {
                throw new IOException("trailing bytes");
            }
            byte[] byArray3 = byteArrayOutputStream.toByteArray();
            return byArray3;
        }
        catch (DataFormatException dataFormatException) {
            throw new IOException("damaged", dataFormatException);
        }
        finally {
            inflater.end();
        }
    }

    static String base85(byte[] byArray) {
        StringBuilder stringBuilder = new StringBuilder((byArray.length * 5 + 3) / 4);
        char[] cArray = new char[5];
        for (int i = 0; i < byArray.length; i += 4) {
            int n;
            int n2 = Math.min(4, byArray.length - i);
            long l = 0L;
            for (n = 0; n < 4; ++n) {
                l = l << 8 | (long)(n < n2 ? byArray[i + n] & 0xFF : 0);
            }
            for (n = 4; n >= 0; --n) {
                cArray[n] = ALPHABET.charAt((int)(l % 85L));
                l /= 85L;
            }
            stringBuilder.append(cArray, 0, n2 + 1);
        }
        return stringBuilder.toString();
    }

    static byte[] unbase85(String string) throws IOException {
        int n = string.length();
        if (n % 5 == 1) {
            throw new IOException("bad length");
        }
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream(n * 4 / 5 + 4);
        for (int i = 0; i < n; i += 5) {
            int n2;
            int n3 = Math.min(5, n - i);
            long l = 0L;
            for (n2 = 0; n2 < 5; ++n2) {
                int n4;
                if (n2 < n3) {
                    char c = string.charAt(i + n2);
                    int n5 = n4 = c < '\u0080' ? DIGIT[c] : -1;
                    if (n4 < 0) {
                        throw new IOException("bad character");
                    }
                } else {
                    n4 = 84;
                }
                l = l * 85L + (long)n4;
            }
            if (l > 0xFFFFFFFFL) {
                throw new IOException("bad group");
            }
            for (n2 = 0; n2 < n3 - 1; ++n2) {
                byteArrayOutputStream.write((int)(l >>> 24 - 8 * n2) & 0xFF);
            }
        }
        return byteArrayOutputStream.toByteArray();
    }

    static {
        Arrays.fill(DIGIT, -1);
        for (int i = 0; i < ALPHABET.length(); ++i) {
            ProfileCodesPacker.DIGIT[ALPHABET.charAt((int)i)] = i;
        }
    }

    private static final class Reader {
        private final byte[] in;
        private final int maxChars;
        private int at;
        private StringWriter text;
        private JsonWriter json;

        Reader(byte[] byArray, int n) {
            this.in = byArray;
            this.maxChars = n;
        }

        String document() throws IOException {
            this.text = new StringWriter(Math.min(this.maxChars, this.in.length * 4 + 16));
            this.json = new JsonWriter(this.text);
            this.json.setSerializeNulls(true);
            if (this.next() != 1) {
                throw new IOException("not an object");
            }
            this.value(1, 0);
            if (this.at != this.in.length) {
                throw new IOException("trailing bytes");
            }
            this.json.flush();
            return this.text.toString();
        }

        private int next() throws IOException {
            if (this.at >= this.in.length) {
                throw new IOException("truncated");
            }
            return this.in[this.at++] & 0xFF;
        }

        private void value(int n, int n2) throws IOException {
            if (n2 > 64) {
                throw new IOException("too deep");
            }
            if (this.text.getBuffer().length() > this.maxChars) {
                throw new IOException("too large");
            }
            switch (n) {
                case 1: {
                    int n3;
                    this.json.beginObject();
                    while ((n3 = this.next()) != 0) {
                        this.json.name(this.string(n3));
                        this.value(this.next(), n2 + 1);
                    }
                    this.json.endObject();
                    return;
                }
                case 2: {
                    int n4;
                    this.json.beginArray();
                    while ((n4 = this.next()) != 0) {
                        this.value(n4, n2 + 1);
                    }
                    this.json.endArray();
                    return;
                }
                case 3: {
                    this.json.nullValue();
                    return;
                }
                case 4: {
                    this.json.value(false);
                    return;
                }
                case 5: {
                    this.json.value(true);
                    return;
                }
                case 7: {
                    this.json.jsonValue(Long.toString(ProfileCodesPacker.unzigzag(this.varint())));
                    return;
                }
                case 8: {
                    long l = ProfileCodesPacker.unzigzag(this.varint());
                    long l2 = ProfileCodesPacker.unzigzag(this.varint());
                    if (Math.abs(l2) > 400L) {
                        throw new IOException("bad scale");
                    }
                    this.json.jsonValue(new BigDecimal(BigInteger.valueOf(l), (int)l2).toString());
                    return;
                }
                case 9: {
                    int n5 = 0;
                    for (int i = 0; i < 4; ++i) {
                        n5 = n5 << 8 | this.next();
                    }
                    float f = Float.intBitsToFloat(n5);
                    if (!Float.isFinite(f)) {
                        throw new IOException("bad float");
                    }
                    this.json.jsonValue(Float.toString(f));
                    return;
                }
                case 10: {
                    String string = this.utf8();
                    try {
                        new BigDecimal(string);
                    }
                    catch (NumberFormatException numberFormatException) {
                        throw new IOException("bad number");
                    }
                    this.json.jsonValue(string);
                    return;
                }
            }
            if (n >= 16 && n <= 31) {
                this.json.jsonValue(Integer.toString(n - 16 + -1));
                return;
            }
            this.json.value(this.string(n));
        }

        private String string(int n) throws IOException {
            if (n >= 32) {
                return ProfileCodesPacker.word(n - 32);
            }
            switch (n) {
                case 12: {
                    long l = this.varint() + 224L;
                    if (l > Integer.MAX_VALUE) {
                        throw new IOException("bad word");
                    }
                    return ProfileCodesPacker.word((int)l);
                }
                case 11: {
                    return this.hex();
                }
                case 13: {
                    int n2 = this.next();
                    if (n2 > 15 || (n2 & 6) == 4 || (n2 & 8) != 0 && (n2 & 4) == 0) {
                        throw new IOException("bad colour entry");
                    }
                    StringBuilder stringBuilder = new StringBuilder().append((char)(48 + (n2 & 1)));
                    if ((n2 & 2) != 0) {
                        stringBuilder.append(' ').append(this.hex());
                    }
                    if ((n2 & 4) != 0) {
                        stringBuilder.append(' ').append((char)(48 + (n2 >> 3 & 1))).append(' ').append(this.hex());
                    }
                    return stringBuilder.toString();
                }
                case 6: {
                    return this.utf8();
                }
            }
            if (n == 14 || n == 15) {
                throw new NewerFormatException();
            }
            throw new IOException("unexpected token " + n);
        }

        private String hex() throws IOException {
            long l = 0L;
            for (int i = 0; i < 4; ++i) {
                l = l << 8 | (long)this.next();
            }
            return String.format("%08X", l);
        }

        private String utf8() throws IOException {
            long l = this.varint();
            if (l > (long)(this.in.length - this.at)) {
                throw new IOException("truncated");
            }
            String string = new String(this.in, this.at, (int)l, StandardCharsets.UTF_8);
            this.at += (int)l;
            return string;
        }

        private long varint() throws IOException {
            long l = 0L;
            for (int i = 0; i < 64; i += 7) {
                int n = this.next();
                l |= (long)(n & 0x7F) << i;
                if ((n & 0x80) != 0) continue;
                return l;
            }
            throw new IOException("bad varint");
        }
    }

    static final class NewerFormatException
    extends IOException {
        NewerFormatException() {
            super("made by a newer version");
        }
    }
}
