package com.purecopy.reader.core.text;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;

/** Offline longest-match conversion using the OpenCC dictionaries in resources/opencc. */
public final class Traditional {
    private Traditional() {}
    private static final class Dict {
        final HashMap<String, String> entries = new HashMap<>();
        final int[] longest = new int[65536];
        Dict(String... names) {
            for (String name : names) {
                InputStream input = Traditional.class.getResourceAsStream("/opencc/" + name + ".txt");
                if (input == null) throw new IllegalStateException("Missing dictionary " + name);
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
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
                } catch (IOException e) { throw new UncheckedIOException(e); }
            }
        }
        String apply(String s) {
            StringBuilder out = new StringBuilder(s.length());
            for (int i = 0; i < s.length();) {
                char first = s.charAt(i);
                int n = Math.min(longest[first], s.length() - i);
                for (; n > 0; --n) {
                    String value = entries.get(s.substring(i, i+n));
                    if (value != null) { out.append(value); i += n; break; }
                }
                if (n == 0) { out.append(first); ++i; }
            }
            return out.toString();
        }
    }
    private static final Dict ST = new Dict("STCharacters", "STPhrases");
    private static final class Taiwan {
        static final Dict TERMS = new Dict("TWPhrasesIT", "TWPhrasesName", "TWPhrasesOther");
        static final Dict FORMS = new Dict("TWVariants");
    }
    public static String convert(String s, boolean taiwan) {
        String t = ST.apply(s);
        return taiwan ? Taiwan.FORMS.apply(Taiwan.TERMS.apply(t)) : t;
    }
}
