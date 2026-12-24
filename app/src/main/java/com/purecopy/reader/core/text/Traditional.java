package com.purecopy.reader.core.text;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.BitSet;
import java.util.HashMap;

/**
 * 離線簡轉繁：用 resources/opencc 的 OpenCC 字典做最長詞組比對。
 *
 * 來源有不少作品本來就是繁體。繁體文字再跑一次簡轉繁會出錯（「萬里」變「萬裡」、「加斗」變「加鬥」），
 * 所以先判斷文字是簡體還是繁體：簡體走完整詞組轉換，繁體只修正混在裡面的簡體字。
 */
public final class Traditional {
    private Traditional() {}

    private static final class Dict {
        final HashMap<String, String> entries = new HashMap<>();
        final int[] longest = new int[65536];

        Dict(String... names) {
            for (String name : names) {
                try (BufferedReader reader = open(name)) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        int tab = line.indexOf('\t');
                        if (tab <= 0 || line.startsWith("#")) continue;
                        String key = line.substring(0, tab);
                        String value = line.substring(tab + 1);
                        int space = value.indexOf(' ');
                        entries.put(key, space < 0 ? value : value.substring(0, space));
                        char first = key.charAt(0);
                        longest[first] = Math.max(longest[first], key.length());
                    }
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            }
        }

        String apply(String s) {
            StringBuilder out = new StringBuilder(s.length());
            for (int i = 0; i < s.length();) {
                char first = s.charAt(i);
                int n = Math.min(longest[first], s.length() - i);
                for (; n > 0; --n) {
                    String value = entries.get(s.substring(i, i + n));
                    if (value != null) {
                        out.append(value);
                        i += n;
                        break;
                    }
                }
                if (n == 0) {
                    out.append(first);
                    ++i;
                }
            }
            return out.toString();
        }
    }

    private static BufferedReader open(String name) {
        InputStream input = Traditional.class.getResourceAsStream("/opencc/" + name + ".txt");
        if (input == null) throw new IllegalStateException("Missing dictionary " + name);
        return new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8));
    }

    private static final Dict PHRASES = new Dict("STCharacters", "STPhrases", "STPhrasesNovel");
    /** 只會出現在簡體文字裡的字。 */
    private static final Dict STRAY = new Dict("SimplifiedOnly");
    /** 只會出現在繁體文字裡的字。 */
    private static final BitSet TRADITIONAL_ONLY = new BitSet(65536);

    static {
        try (BufferedReader reader = open("TraditionalOnly")) {
            String line = reader.readLine();
            for (int i = 0; line != null && i < line.length(); i++) TRADITIONAL_ONLY.set(line.charAt(i));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static final class Taiwan {
        static final Dict TERMS = new Dict("TWPhrasesNovel");
        static final Dict FORMS = new Dict("TWVariantsNovel");
    }

    /** 大於 0 表示偏簡體，小於 0 表示偏繁體，0 表示看不出來。 */
    public static int score(String s) {
        int n = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (STRAY.longest[c] > 0) n++;
            else if (TRADITIONAL_ONLY.get(c)) n--;
        }
        return n;
    }

    /** 先讀進字典，避免第一次開書時才載入。 */
    public static void preload() {
        convert("预热", true);
    }

    public static String convert(String s, boolean taiwan) {
        return convert(s, taiwan, false);
    }

    /**
     * @param fromTraditional 整本書是否本來就是繁體。單看這一段分不出簡繁時才會用到。
     */
    public static String convert(String s, boolean taiwan, boolean fromTraditional) {
        if (s.isEmpty()) return s;
        int score = score(s);
        boolean isTraditional = score < 0 || (score == 0 && fromTraditional);
        String t = isTraditional ? STRAY.apply(s) : PHRASES.apply(s);
        return taiwan ? quotes(Taiwan.FORMS.apply(Taiwan.TERMS.apply(t))) : t;
    }

    /** 彎引號換成台灣用的「」『』；英文縮寫裡的撇號不動。 */
    private static String quotes(String s) {
        if (s.indexOf('\u201C') < 0 && s.indexOf('\u201D') < 0 && s.indexOf('\u2018') < 0 && s.indexOf('\u2019') < 0) return s;
        char[] out = s.toCharArray();
        boolean open = false;
        for (int i = 0; i < out.length; i++) {
            switch (out[i]) {
                case '\u201C': out[i] = '「'; break;
                case '\u201D': out[i] = '」'; break;
                case '\u2018': out[i] = '『'; open = true; break;
                case '\u2019':
                    if (open) {
                        boolean apostrophe = i > 0 && i + 1 < out.length && latin(out[i - 1]) && latin(out[i + 1]);
                        if (!apostrophe) { out[i] = '』'; open = false; }
                    }
                    break;
                default:
            }
        }
        return new String(out);
    }

    private static boolean latin(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');
    }
}
