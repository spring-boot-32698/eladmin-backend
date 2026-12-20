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

import com.alibaba.fastjson2.filter.BeanContext;
import com.alibaba.fastjson2.filter.ContextValueFilter;

import java.lang.reflect.Field;

/**
 * FastJson writer filter for HTTP responses: translates fields marked with {@link I18nText}.
 */
public class I18nTextFilter implements ContextValueFilter {

    @Override
    public Object process(BeanContext context, Object object, String name, Object value) {
        if (!(value instanceof String) || context == null) {
            return value;
        }
        Field field = context.getField();
        if (field == null) {
            // written through a getter: look the field up by name
            field = findField(context.getBeanClass(), context.getName());
        }
        I18nText marker = field == null ? null : field.getAnnotation(I18nText.class);
        if (marker == null) {
            return value;
        }
        String text = (String) value;
        switch (marker.value()) {
            case VALUE:
                return I18nUtils.value(text);
            case ADDRESS:
                return I18nUtils.address(text);
            default:
                return I18nUtils.translate(text);
        }
    }

    private static Field findField(Class<?> type, String name) {
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                return c.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
                // keep looking in the superclass
            }
        }
        return null;
    }
}
