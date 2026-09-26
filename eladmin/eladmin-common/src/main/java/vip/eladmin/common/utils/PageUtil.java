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
package vip.eladmin.common.utils;

import org.springframework.data.domain.Page;
import java.util.*;
import vip.eladmin.common.model.PageResult;

/**
 * Pagination utility
 * @author Zheng Jie
 * @date 2018-12-10
 */
public class PageUtil extends cn.hutool.core.util.PageUtil {

    /**
     * List Pagination
     */
    public static <T> List<T> paging(int page, int size, List<T> list) {
        long fromIndex = Math.max(0L, page) * size;
        if (size <= 0 || fromIndex >= list.size()) {
            return Collections.emptyList();
        }
        int toIndex = (int) Math.min(fromIndex + size, list.size());
        return list.subList((int) fromIndex, toIndex);
    }

    /**
     * Page Data handling, to prevent Redis deserialization errors
     */
    public static <T> PageResult<T> toPage(Page<T> page) {
        return new PageResult<>(page.getContent(), page.getTotalElements());
    }

    /**
     * Custom pagination
     */
    public static <T> PageResult<T> toPage(List<T> list, long totalElements) {
        return new PageResult<>(list, totalElements);
    }

    /**
     * Return empty data
     */
    public static <T> PageResult<T> noData () {
        return new PageResult<>(Collections.emptyList(), 0);
    }
}
