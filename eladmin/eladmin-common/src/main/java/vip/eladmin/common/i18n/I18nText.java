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

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a read-only text field that HTTP responses translate for the request language
 * (see {@link I18nTextFilter}). The stored value and other serializations (Redis) are untouched,
 * so use it only on fields no form edits and saves back.
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface I18nText {

    Kind value() default Kind.MESSAGE;

    enum Kind {
        /** A message as it was produced: log description, login result, error text. */
        MESSAGE,
        /** A whole stored text translated only when known, such as a seed department name. */
        VALUE,
        /** An IP location such as 内网IP or 中国|广东省|深圳市|电信. */
        ADDRESS
    }
}
