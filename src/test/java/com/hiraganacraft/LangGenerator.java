package com.hiraganacraft;

import com.atilika.kuromoji.ipadic.Token;
import com.atilika.kuromoji.ipadic.Tokenizer;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LangGenerator {
    // Hash for Minecraft 1.21.5 minecraft/lang/ja_jp.json
    private static final String JA_JP_HASH = "6a8392479bed44671fe068c2a258313d83a8d5d4";

    // Output folder inside your Fabric mod
    private static final Path OUTPUT_DIR =
            Path.of("src/main/resources/resourcepacks/hiragana_lang/assets/minecraft/lang");

    // Minecraft color codes:
    // §c = Red (§4 = Dark Red), §9 = Blue (§b = Light Blue / Aqua), §f = White, §r = Reset
    private static final String KANJI_COLOR = "§c";
    private static final String KATAKANA_COLOR = "§9";
    private static final String HIRAGANA_COLOR = "§f";
    private static final String RESET_COLOR = "§r";

    // Protects placeholders (%s, %1$s, %d, %.1f, %%), existing color codes (§a), and newlines
    private static final Pattern TOKEN_PATTERN =
            Pattern.compile("%(?:\\d+\\$)?[-+# 0,(]*\\d*(?:\\.\\d+)?[a-zA-Z%]|§[0-9a-fk-orA-FK-OR]|\\n");

    private static final String NO_SPACE_BEFORE = ".,!?;:)]}」』】）》。、！？：；・ー";
    private static final String NO_SPACE_AFTER = "([{「『【（";

    private static final Tokenizer TOKENIZER = new Tokenizer();

    private enum Mode {
        HIRAGANA,
        KANJI_FURIGANA,
        ROMAJI
    }

    private static final Map<String, String> DIGRAPHS = Map.ofEntries(
            Map.entry("きゃ", "kya"), Map.entry("きゅ", "kyu"), Map.entry("きょ", "kyo"),
            Map.entry("しゃ", "sha"), Map.entry("しゅ", "shu"), Map.entry("しょ", "sho"),
            Map.entry("ちゃ", "cha"), Map.entry("ちゅ", "chu"), Map.entry("ちょ", "cho"),
            Map.entry("にゃ", "nya"), Map.entry("にゅ", "nyu"), Map.entry("にょ", "nyo"),
            Map.entry("ひゃ", "hya"), Map.entry("ひゅ", "hyu"), Map.entry("ひょ", "hyo"),
            Map.entry("みゃ", "mya"), Map.entry("みゅ", "myu"), Map.entry("みょ", "myo"),
            Map.entry("りゃ", "rya"), Map.entry("りゅ", "ryu"), Map.entry("りょ", "ryo"),
            Map.entry("ぎゃ", "gya"), Map.entry("ぎゅ", "gyu"), Map.entry("ぎょ", "gyo"),
            Map.entry("じゃ", "ja"),  Map.entry("じゅ", "ju"),  Map.entry("じょ", "jo"),
            Map.entry("ぢゃ", "ja"),  Map.entry("ぢゅ", "ju"),  Map.entry("ぢょ", "jo"),
            Map.entry("びゃ", "bya"), Map.entry("びゅ", "byu"), Map.entry("びょ", "byo"),
            Map.entry("ぴゃ", "pya"), Map.entry("ぴゅ", "pyu"), Map.entry("ぴょ", "pyo"),
            Map.entry("ふぁ", "fa"),  Map.entry("ふぃ", "fi"),  Map.entry("ふぇ", "fe"),  Map.entry("ふぉ", "fo"),  Map.entry("ふゅ", "fyu"),
            Map.entry("てぃ", "ti"),  Map.entry("でぃ", "di"),  Map.entry("てゅ", "tyu"), Map.entry("でゅ", "dyu"),
            Map.entry("とぅ", "tu"),  Map.entry("どぅ", "du"),
            Map.entry("ちぇ", "che"), Map.entry("しぇ", "she"), Map.entry("じぇ", "je"),  Map.entry("いぇ", "ye"),
            Map.entry("うぃ", "wi"),  Map.entry("うぇ", "we"),  Map.entry("うぉ", "wo"),
            Map.entry("ゔぁ", "va"),  Map.entry("ゔぃ", "vi"),  Map.entry("ゔぇ", "ve"),  Map.entry("ゔぉ", "vo"),  Map.entry("ゔゅ", "vyu"),
            Map.entry("くぁ", "kwa"), Map.entry("くぃ", "kwi"), Map.entry("くぇ", "kwe"), Map.entry("くぉ", "kwo"),
            Map.entry("つぁ", "tsa"), Map.entry("つぃ", "tsi"), Map.entry("つぇ", "tse"), Map.entry("つぉ", "tso")
    );

    private static final Map<Character, String> MONOGRAPHS = Map.ofEntries(
            Map.entry('あ', "a"),  Map.entry('い', "i"),   Map.entry('う', "u"),   Map.entry('え', "e"),  Map.entry('お', "o"),
            Map.entry('か', "ka"), Map.entry('き', "ki"),  Map.entry('く', "ku"),  Map.entry('け', "ke"), Map.entry('こ', "ko"),
            Map.entry('さ', "sa"), Map.entry('し', "shi"), Map.entry('す', "su"),  Map.entry('せ', "se"), Map.entry('そ', "so"),
            Map.entry('た', "ta"), Map.entry('ち', "chi"), Map.entry('つ', "tsu"), Map.entry('て', "te"), Map.entry('と', "to"),
            Map.entry('な', "na"), Map.entry('に', "ni"),  Map.entry('ぬ', "nu"),  Map.entry('ね', "ne"), Map.entry('の', "no"),
            Map.entry('は', "ha"), Map.entry('ひ', "hi"),  Map.entry('ふ', "fu"),  Map.entry('へ', "he"), Map.entry('ほ', "ho"),
            Map.entry('ま', "ma"), Map.entry('み', "mi"),  Map.entry('む', "mu"),  Map.entry('め', "me"), Map.entry('も', "mo"),
            Map.entry('や', "ya"), Map.entry('ゆ', "yu"),  Map.entry('よ', "yo"),
            Map.entry('ら', "ra"), Map.entry('り', "ri"),  Map.entry('る', "ru"),  Map.entry('れ', "re"), Map.entry('ろ', "ro"),
            Map.entry('わ', "wa"), Map.entry('ゐ', "wi"),  Map.entry('ゑ', "we"),  Map.entry('を', "o"),  Map.entry('ん', "n"),
            Map.entry('が', "ga"), Map.entry('ぎ', "gi"),  Map.entry('ぐ', "gu"),  Map.entry('げ', "ge"), Map.entry('ご', "go"),
            Map.entry('ざ', "za"), Map.entry('じ', "ji"),  Map.entry('ず', "zu"),  Map.entry('ぜ', "ze"), Map.entry('ぞ', "zo"),
            Map.entry('だ', "da"), Map.entry('ぢ', "ji"),  Map.entry('づ', "zu"),  Map.entry('で', "de"), Map.entry('ど', "do"),
            Map.entry('ば', "ba"), Map.entry('び', "bi"),  Map.entry('ぶ', "bu"),  Map.entry('べ', "be"), Map.entry('ぼ', "bo"),
            Map.entry('ぱ', "pa"), Map.entry('ぴ', "pi"),  Map.entry('ぷ', "pu"),  Map.entry('ぺ', "pe"), Map.entry('ぽ', "po"),
            Map.entry('ゔ', "vu"),
            Map.entry('ぁ', "a"),  Map.entry('ぃ', "i"),   Map.entry('ぅ', "u"),   Map.entry('ぇ', "e"),  Map.entry('ぉ', "o"),
            Map.entry('ゃ', "ya"), Map.entry('ゅ', "yu"),  Map.entry('ょ', "yo"),  Map.entry('ゎ', "wa")
    );

    public static void main(String[] args) throws Exception {
        Path srcPath = (args.length > 0) ? Path.of(args[0]) : findJaJpObject();
        if (!Files.exists(srcPath)) {
            System.err.println("ERROR: Could not find ja_jp.json object at:\n  " + srcPath);
            System.exit(1);
        }

        Gson gson = new GsonBuilder()
                .setPrettyPrinting()
                .disableHtmlEscaping()
                .create();

        Type mapType = TypeToken.getParameterized(LinkedHashMap.class, String.class, String.class).getType();
        Map<String, String> jaData;
        try (Reader reader = Files.newBufferedReader(srcPath, StandardCharsets.UTF_8)) {
            jaData = gson.fromJson(reader, mapType);
        }

        Map<String, String> hiraData = new LinkedHashMap<>();
        Map<String, String> kanjiHiraData = new LinkedHashMap<>();
        Map<String, String> romaData = new LinkedHashMap<>();

        for (Map.Entry<String, String> entry : jaData.entrySet()) {
            String key = entry.getKey();
            String val = entry.getValue();
            hiraData.put(key, transformValue(val, Mode.HIRAGANA));
            kanjiHiraData.put(key, transformValue(val, Mode.KANJI_FURIGANA));
            romaData.put(key, transformValue(val, Mode.ROMAJI));
        }

        // Plain metadata keys (must stay uncolored)
        hiraData.put("language.name", "にほんご (ひらがな)");
        hiraData.put("language.region", "にほん");
        hiraData.put("language.code", "ja_hira");

        kanjiHiraData.put("language.name", "日本語 (かんじ + ひらがな)");
        kanjiHiraData.put("language.region", "にほん");
        kanjiHiraData.put("language.code", "ja_kanji_hira");

        romaData.put("language.name", "Nihongo (Romaji)");
        romaData.put("language.region", "Nihon");
        romaData.put("language.code", "ja_roma");

        Files.createDirectories(OUTPUT_DIR);
        writeJson(gson, OUTPUT_DIR.resolve("ja_hira.json"), hiraData);
        writeJson(gson, OUTPUT_DIR.resolve("ja_kanji_hira.json"), kanjiHiraData);
        writeJson(gson, OUTPUT_DIR.resolve("ja_roma.json"), romaData);

        System.out.println("Generated " + hiraData.size() + " entries for all 3 languages in:");
        System.out.println("  -> " + OUTPUT_DIR.toAbsolutePath());

        for (String sample : List.of(
                "item.minecraft.iron_sword",
                "item.minecraft.diamond_sword",
                "entity.minecraft.creeper",
                "item.minecraft.redstone",
                "death.attack.mob"
        )) {
            if (jaData.containsKey(sample)) {
                System.out.printf("  [%s]%n    JP   : %s%n    Hira : %s%n    Kanji: %s%n    Roma : %s%n",
                        sample,
                        jaData.get(sample),
                        hiraData.get(sample),
                        kanjiHiraData.get(sample),
                        romaData.get(sample));
            }
        }
    }

    private static void writeJson(Gson gson, Path path, Map<String, String> data) throws Exception {
        try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            gson.toJson(data, writer);
        }
    }

    private static Path findJaJpObject() {
        String os = System.getProperty("os.name").toLowerCase();
        Path base;
        if (os.contains("win")) {
            String appData = System.getenv("APPDATA");
            base = Path.of(appData != null ? appData : System.getProperty("user.home"), ".minecraft");
        } else if (os.contains("mac")) {
            base = Path.of(System.getProperty("user.home"), "Library", "Application Support", "minecraft");
        } else {
            base = Path.of(System.getProperty("user.home"), ".minecraft");
        }
        return base.resolve("assets").resolve("objects").resolve(JA_JP_HASH.substring(0, 2)).resolve(JA_JP_HASH);
    }

    private static String transformValue(String text, Mode mode) {
        Matcher matcher = TOKEN_PATTERN.matcher(text);
        StringBuilder result = new StringBuilder(text.length());
        int lastEnd = 0;

        while (matcher.find()) {
            if (matcher.start() > lastEnd) {
                result.append(convertChunk(text.substring(lastEnd, matcher.start()), mode));
            }
            result.append(matcher.group());
            lastEnd = matcher.end();
        }

        if (lastEnd < text.length()) {
            result.append(convertChunk(text.substring(lastEnd), mode));
        }
        return result.toString();
    }

    private static String convertChunk(String chunk, Mode mode) {
        return switch (mode) {
            case HIRAGANA -> colorizeChunk(convertChunkToHiragana(chunk));
            case KANJI_FURIGANA -> colorizeChunk(convertChunkToKanjiAndKatakanaFurigana(chunk));
            case ROMAJI -> convertChunkToRomaji(chunk);
        };
    }

    /**
     * Colors kanji red (§c), katakana blue (§9), and hiragana (+ furigana brackets) white (§f).
     * Examples:
     *   鉄(てつ)の剣(けん) -> §c鉄§f(てつ)の§c剣§f(けん)§r
     *   ダイヤモンド(だいやもんど)の剣(けん) -> §9ダイヤモンド§f(だいやもんど)の§c剣§f(けん)§r
     */
    private static String colorizeChunk(String text) {
        StringBuilder sb = new StringBuilder(text.length() + 16);
        String activeColor = null;
        int len = text.length();

        for (int i = 0; i < len; i++) {
            char c = text.charAt(i);
            String targetColor = null;

            if (isKanji(c)) {
                targetColor = KANJI_COLOR;
            } else if (isKatakana(c)) {
                targetColor = KATAKANA_COLOR;
            } else if (isHiragana(c)) {
                targetColor = HIRAGANA_COLOR;
            } else if (c == 'ー') {
                // Keep the long-vowel mark blue inside katakana and white inside hiragana
                if (KATAKANA_COLOR.equals(activeColor) || HIRAGANA_COLOR.equals(activeColor)) {
                    targetColor = activeColor;
                }
            } else if (c == '(' && i + 1 < len && isHiragana(text.charAt(i + 1))) {
                targetColor = HIRAGANA_COLOR;
            } else if (c == ')' && i > 0 && (isHiragana(text.charAt(i - 1)) || text.charAt(i - 1) == 'ー')) {
                targetColor = HIRAGANA_COLOR;
            }

            if (targetColor != null) {
                if (!targetColor.equals(activeColor)) {
                    sb.append(targetColor);
                    activeColor = targetColor;
                }
            } else if (activeColor != null) {
                sb.append(RESET_COLOR);
                activeColor = null;
            }

            sb.append(c);
        }

        if (activeColor != null) {
            sb.append(RESET_COLOR);
        }
        return sb.toString();
    }

    private static String convertChunkToHiragana(String chunk) {
        StringBuilder sb = new StringBuilder(chunk.length());
        for (Token token : TOKENIZER.tokenize(chunk)) {
            String reading = token.getReading();
            String base = (reading == null || reading.equals("*")) ? token.getSurface() : reading;
            sb.append(katakanaToHiragana(base));
        }
        return sb.toString();
    }

    private static String convertChunkToKanjiAndKatakanaFurigana(String chunk) {
        StringBuilder sb = new StringBuilder(chunk.length() * 2);
        StringBuilder katakanaBuf = new StringBuilder();

        for (Token token : TOKENIZER.tokenize(chunk)) {
            String surface = token.getSurface();

            // Merge consecutive katakana tokens (e.g. レッド + ストーン -> レッドストーン(れっどすとーん))
            if (isPureKatakanaToken(surface, !katakanaBuf.isEmpty())) {
                katakanaBuf.append(surface);
                continue;
            }

            flushKatakanaBuffer(sb, katakanaBuf);

            if (containsKanji(surface)) {
                String reading = token.getReading();
                if (reading == null || reading.equals("*")) {
                    sb.append(surface);
                } else {
                    String hiraReading = katakanaToHiragana(reading);
                    sb.append(annotateTokenWithFurigana(surface, hiraReading));
                }
            } else if (containsKatakana(surface)) {
                // Handles mixed tokens like サボる -> サボ(さぼ)る
                sb.append(annotateKatakanaRuns(surface));
            } else {
                sb.append(surface);
            }
        }

        flushKatakanaBuffer(sb, katakanaBuf);
        return sb.toString();
    }

    private static boolean isPureKatakanaToken(String text, boolean hasBuffer) {
        if (text.isEmpty()) {
            return false;
        }
        boolean hasKatakanaChar = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (isKatakana(c)) {
                hasKatakanaChar = true;
            } else if (c != 'ー') {
                return false;
            }
        }
        return hasKatakanaChar || hasBuffer;
    }

    private static void flushKatakanaBuffer(StringBuilder sb, StringBuilder katakanaBuf) {
        if (katakanaBuf.isEmpty()) {
            return;
        }
        String kata = katakanaBuf.toString();
        sb.append(kata).append('(').append(katakanaToHiragana(kata)).append(')');
        katakanaBuf.setLength(0);
    }

    private static String annotateKatakanaRuns(String text) {
        StringBuilder sb = new StringBuilder(text.length() * 2);
        StringBuilder run = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (isKatakana(c) || (c == 'ー' && !run.isEmpty())) {
                run.append(c);
            } else {
                flushKatakanaBuffer(sb, run);
                sb.append(c);
            }
        }
        flushKatakanaBuffer(sb, run);
        return sb.toString();
    }

    private static String annotateTokenWithFurigana(String surface, String hiraReading) {
        if (hiraReading.isEmpty() || surface.equals(hiraReading)) {
            return surface;
        }

        int prefix = 0;
        while (prefix < surface.length()
                && prefix < hiraReading.length()
                && !isKanji(surface.charAt(prefix))
                && !isKatakana(surface.charAt(prefix))
                && surface.charAt(prefix) == hiraReading.charAt(prefix)) {
            prefix++;
        }

        int surfEnd = surface.length();
        int readEnd = hiraReading.length();
        while (surfEnd > prefix
                && readEnd > prefix
                && !isKanji(surface.charAt(surfEnd - 1))
                && !isKatakana(surface.charAt(surfEnd - 1))
                && surface.charAt(surfEnd - 1) == hiraReading.charAt(readEnd - 1)) {
            surfEnd--;
            readEnd--;
        }

        String lead = surface.substring(0, prefix);
        String kanjiCore = surface.substring(prefix, surfEnd);
        String readingCore = hiraReading.substring(prefix, readEnd);
        String tail = surface.substring(surfEnd);

        if (kanjiCore.isEmpty() || readingCore.isEmpty()) {
            return surface + "(" + hiraReading + ")";
        }

        return lead + kanjiCore + "(" + readingCore + ")" + tail;
    }

    private static boolean containsKanji(String text) {
        for (int i = 0; i < text.length(); i++) {
            if (isKanji(text.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsKatakana(String text) {
        for (int i = 0; i < text.length(); i++) {
            if (isKatakana(text.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    private static boolean isKanji(char c) {
        return (c >= '\u4E00' && c <= '\u9FFF')
                || (c >= '\u3400' && c <= '\u4DBF')
                || c == '\u3005';
    }

    private static boolean isKatakana(char c) {
        return (c >= '\u30A1' && c <= '\u30F6')
                || c == '\u30FD'
                || c == '\u30FE';
    }

    private static boolean isHiragana(char c) {
        return (c >= '\u3041' && c <= '\u3096')
                || (c >= '\u309D' && c <= '\u309E');
    }

    private static String convertChunkToRomaji(String chunk) {
        StringBuilder sb = new StringBuilder(chunk.length());
        for (Token token : TOKENIZER.tokenize(chunk)) {
            String surface = token.getSurface();
            String pos1 = token.getPartOfSpeechLevel1();
            String pos2 = token.getPartOfSpeechLevel2();

            String roma;
            if ("助詞".equals(pos1) && "は".equals(surface)) {
                roma = "wa";
            } else if ("助詞".equals(pos1) && "へ".equals(surface)) {
                roma = "e";
            } else {
                String reading = token.getReading();
                String base = (reading == null || reading.equals("*")) ? surface : reading;
                roma = hiraganaToRomaji(katakanaToHiragana(base));
            }

            if (roma.isEmpty()) {
                continue;
            }

            boolean attachToPrev = "助動詞".equals(pos1) || "接尾".equals(pos2) || "接続助詞".equals(pos2);
            if (!sb.isEmpty() && !attachToPrev) {
                char prevLast = sb.charAt(sb.length() - 1);
                char nextFirst = roma.charAt(0);
                if (prevLast != ' ' && nextFirst != ' '
                        && NO_SPACE_BEFORE.indexOf(nextFirst) == -1
                        && NO_SPACE_AFTER.indexOf(prevLast) == -1) {
                    sb.append(' ');
                }
            }
            sb.append(roma);
        }
        return sb.toString();
    }

    private static String katakanaToHiragana(String input) {
        StringBuilder sb = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if ((c >= '\u30A1' && c <= '\u30F6') || c == '\u30FD' || c == '\u30FE') {
                sb.append((char) (c - 0x60));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static String hiraganaToRomaji(String hira) {
        StringBuilder sb = new StringBuilder(hira.length() * 2);
        int len = hira.length();

        for (int i = 0; i < len; i++) {
            char c = hira.charAt(i);

            if (c == 'っ') {
                String next = peekRomaji(hira, i + 1);
                if (next != null && !next.isEmpty()) {
                    if (next.startsWith("ch")) {
                        sb.append('t');
                    } else if ("bcdfghjklmnpqrstvwxyz".indexOf(next.charAt(0)) >= 0) {
                        sb.append(next.charAt(0));
                    }
                }
                continue;
            }

            if (c == 'ー') {
                if (!sb.isEmpty()) {
                    char last = sb.charAt(sb.length() - 1);
                    if ("aiueo".indexOf(last) >= 0) {
                        sb.append(last);
                    }
                }
                continue;
            }

            if (i + 1 < len) {
                String pair = hira.substring(i, i + 2);
                String mapped = DIGRAPHS.get(pair);
                if (mapped != null) {
                    sb.append(mapped);
                    i++;
                    continue;
                }
            }

            if (c == 'ん') {
                String next = peekRomaji(hira, i + 1);
                if (next != null && !next.isEmpty() && "aiueoy".indexOf(next.charAt(0)) >= 0) {
                    sb.append("n'");
                } else {
                    sb.append('n');
                }
                continue;
            }

            String single = MONOGRAPHS.get(c);
            if (single != null) {
                sb.append(single);
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static String peekRomaji(String hira, int index) {
        if (index >= hira.length()) {
            return null;
        }
        if (index + 1 < hira.length()) {
            String pair = DIGRAPHS.get(hira.substring(index, index + 2));
            if (pair != null) {
                return pair;
            }
        }
        return MONOGRAPHS.get(hira.charAt(index));
    }
}
