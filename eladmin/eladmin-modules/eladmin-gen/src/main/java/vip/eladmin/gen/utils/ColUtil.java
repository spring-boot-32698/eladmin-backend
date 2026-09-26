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
package vip.eladmin.gen.utils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/**
 * sql Field conversion java
 *
 * @author Zheng Jie
 * @date 2019-01-03
 */
public class ColUtil {
    private static final Logger log = LoggerFactory.getLogger(ColUtil.class);
    private static final String GEN_PROPERTIES = "gen.properties";
    private static volatile Properties cachedConfig;

    /**
     * Convert MySQL data types to Java data types
     *
     * @param type Database column type
     * @return String
     */
    static String cloToJava(String type) {
        Properties config = getConfig();
        if (config == null || type == null) {
            return null;
        }
        return config.getProperty(type);
    }

    /**
     * Get configuration
     */
    public static Properties getConfig() {
        if (cachedConfig == null) {
            synchronized (ColUtil.class) {
                if (cachedConfig == null) {
                    Properties props = new Properties();
                    try (InputStream is = ColUtil.class.getClassLoader().getResourceAsStream(GEN_PROPERTIES)) {
                        if (is == null) {
                            log.error("未找到代码生成类型映射配置文件: {}", GEN_PROPERTIES);
                            return null;
                        }
                        try (InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
                            props.load(reader);
                        }
                        cachedConfig = props;
                    } catch (IOException e) {
                        log.error(e.getMessage(), e);
                        return null;
                    }
                }
            }
        }
        return cachedConfig;
    }
}
