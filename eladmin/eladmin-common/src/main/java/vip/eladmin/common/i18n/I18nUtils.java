/*
 *  Copyright 2019-2025 Zheng Jie
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *  http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */
package vip.eladmin.common.i18n;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.servlet.http.HttpServletRequest;

/**
 * Translates server-side texts (written in Chinese in the code and seed data) for the
 * language the client asked for with the {@code Accept-Language} header.
 * <p>
 * Chinese is the source language, so only English catalogs exist:
 * <ul>
 *   <li>{@code i18n/messages_en.properties}: Chinese message → English. Keys containing
 *   {@code {0}}, {@code {1}}… are templates for messages built by concatenation.</li>
 *   <li>{@code i18n/data_en.properties}: keyed texts of seed data, e.g. {@code menu.系统管理}
 *   or {@code dict.user_status.true}; {@code value.<text>} for seed records shown as stored
 *   (department, job and role names…) and {@code geo.<text>} for IP location words.</li>
 * </ul>
 * Anything without a translation is returned unchanged.
 */
@Slf4j
public final class I18nUtils {

    private static final Pattern CJK = Pattern.compile("[\\u4e00-\\u9fff]");
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{(\\d+)}");

    private static final Map<String, String> MESSAGES = new HashMap<>();
    private static final Map<String, String> DATA = new HashMap<>();
    private static final List<Template> TEMPLATES = new ArrayList<>();
    /** Chinese fragments (longest first) used when a composed message matches no entry exactly. */
    private static final List<Map.Entry<String, String>> FRAGMENTS = new ArrayList<>();
    /** IP location words (country, provinces, carriers), longest first. */
    private static final List<Map.Entry<String, String>> GEO = new ArrayList<>();
    private static final String GEO_PREFIX = "geo.";
    private static final String VALUE_PREFIX = "value.";

    static {
        Properties messages = load("i18n/messages_en.properties");
        for (String key : messages.stringPropertyNames()) {
            String value = messages.getProperty(key);
            if (PLACEHOLDER.matcher(key).find()) {
                TEMPLATES.add(new Template(key, value));
            } else {
                MESSAGES.put(key, value);
                if (countCjk(key) >= 2) {
                    FRAGMENTS.add(new HashMap.SimpleEntry<>(key, value));
                }
            }
        }
        // the most specific template (most literal text) wins
        TEMPLATES.sort(Comparator.comparingInt((Template t) -> t.literalLength).reversed());
        FRAGMENTS.sort(Comparator.comparingInt((Map.Entry<String, String> e) -> e.getKey().length()).reversed());
        Properties data = load("i18n/data_en.properties");
        for (String key : data.stringPropertyNames()) {
            DATA.put(key, data.getProperty(key));
            if (key.startsWith(GEO_PREFIX)) {
                GEO.add(new HashMap.SimpleEntry<>(key.substring(GEO_PREFIX.length()), data.getProperty(key)));
            }
        }
        GEO.sort(Comparator.comparingInt((Map.Entry<String, String> e) -> e.getKey().length()).reversed());
    }

    private I18nUtils() {
    }

    /**
     * Whether the current request asked for English with its {@code Accept-Language} header.
     * Without a request or without the header the source language (Chinese) is used, regardless
     * of the server's default locale.
     */
    public static boolean isEnglish() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes) {
            return isEnglish(((ServletRequestAttributes) attributes).getRequest());
        }
        return false;
    }

    /**
     * Whether the given request asked for English; for code running outside Spring MVC
     * (security filters, entry points) where no locale context is bound.
     */
    public static boolean isEnglish(HttpServletRequest request) {
        return request != null && request.getHeader("Accept-Language") != null
                && Locale.ENGLISH.getLanguage().equals(request.getLocale().getLanguage());
    }

    /**
     * Choose between two literal texts according to the request language.
     */
    public static String pick(String zh, String en) {
        return isEnglish() ? en : zh;
    }

    /**
     * Choose between two literal texts according to the language of the given request.
     */
    public static String pick(HttpServletRequest request, String zh, String en) {
        return isEnglish(request) ? en : zh;
    }

    /**
     * Translate a (possibly composed) Chinese message for the current request.
     */
    public static String translate(String text) {
        if (text == null || !isEnglish() || !CJK.matcher(text).find()) {
            return text;
        }
        String exact = MESSAGES.get(text);
        if (exact != null) {
            return exact;
        }
        for (Template template : TEMPLATES) {
            String translated = template.apply(text);
            if (translated != null) {
                return translated;
            }
        }
        // a field prefix such as "username: 用户名不能为空" added by the validation handler
        int colon = text.indexOf(": ");
        if (colon > 0 && !CJK.matcher(text.substring(0, colon)).find()) {
            String rest = translate(text.substring(colon + 2));
            return text.substring(0, colon + 2) + rest;
        }
        String result = text;
        for (Map.Entry<String, String> fragment : FRAGMENTS) {
            if (result.contains(fragment.getKey())) {
                result = result.replace(fragment.getKey(), fragment.getValue());
                if (!CJK.matcher(result).find()) {
                    break;
                }
            }
        }
        return result;
    }

    /**
     * Translate a keyed seed-data text (menu title, dictionary label…), falling back to the stored value.
     */
    public static String data(String key, String fallback) {
        if (fallback == null || !isEnglish()) {
            return fallback;
        }
        String value = DATA.get(key);
        return value != null ? value : fallback;
    }

    /**
     * Translate a whole stored value only when it is a known text (a fixed message, a log
     * description or a seed record); anything else, typically user input, is returned unchanged.
     */
    public static String value(String text) {
        if (text == null || !isEnglish()) {
            return text;
        }
        return lookup(text);
    }

    /**
     * Translate the words of an IP location such as {@code 中国|广东省|深圳市|电信}; words
     * without a translation (most city names) stay as they are.
     */
    public static String address(String text) {
        if (text == null || !isEnglish() || !CJK.matcher(text).find()) {
            return text;
        }
        String exact = lookup(text);
        if (!exact.equals(text)) {
            return exact;
        }
        String result = text;
        for (Map.Entry<String, String> word : GEO) {
            if (result.contains(word.getKey())) {
                result = result.replace(word.getKey(), " " + word.getValue() + " ");
            }
        }
        return result.replaceAll(" *\\| *", "|").replaceAll(" {2,}", " ").trim();
    }

    private static String lookup(String text) {
        String found = MESSAGES.get(text);
        if (found == null) {
            found = DATA.get(VALUE_PREFIX + text);
        }
        if (found == null) {
            found = DATA.get("menu." + text);
        }
        return found != null ? found : text;
    }

    private static int countCjk(String s) {
        int n = 0;
        Matcher m = CJK.matcher(s);
        while (m.find()) {
            n++;
        }
        return n;
    }

    private static Properties load(String path) {
        Properties props = new Properties();
        ClassLoader loader = I18nUtils.class.getClassLoader();
        try (InputStream in = loader.getResourceAsStream(path)) {
            if (in == null) {
                log.warn("i18n catalog {} not found", path);
                return props;
            }
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                props.load(reader);
            }
        } catch (Exception e) {
            log.warn("failed to load i18n catalog {}: {}", path, e.getMessage());
        }
        return props;
    }

    /** "用户名 [{0}] 已存在" → regex with one group per placeholder; values are translated too. */
    private static final class Template {
        private final Pattern pattern;
        private final List<Integer> order = new ArrayList<>();
        private final String target;
        private final int literalLength;

        Template(String source, String target) {
            this.target = target;
            StringBuilder regex = new StringBuilder("^");
            Matcher m = PLACEHOLDER.matcher(source);
            int last = 0;
            int literal = 0;
            while (m.find()) {
                String text = source.substring(last, m.start());
                literal += text.length();
                regex.append(Pattern.quote(text)).append("(.+?)");
                order.add(Integer.parseInt(m.group(1)));
                last = m.end();
            }
            String tail = source.substring(last);
            literal += tail.length();
            regex.append(Pattern.quote(tail)).append('$');
            this.pattern = Pattern.compile(regex.toString(), Pattern.DOTALL);
            this.literalLength = literal;
        }

        String apply(String text) {
            Matcher m = pattern.matcher(text);
            if (!m.matches()) {
                return null;
            }
            String result = target;
            for (int i = 0; i < order.size(); i++) {
                String value = m.group(i + 1);
                String translated = lookup(value);
                result = result.replace("{" + order.get(i) + "}", translated);
            }
            return result;
        }
    }
}
