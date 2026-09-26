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
package vip.eladmin.system.repository;

import vip.eladmin.system.model.entity.Menu;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * @author Zheng Jie
 * @date 2018-12-17
 */
public interface MenuRepository extends JpaRepository<Menu, Long>, JpaSpecificationExecutor<Menu> {

    /**
     * Query by menu title
     * @param title Menu title
     * @return /
     */
    Menu findByTitle(String title);

    /**
     * Query by component name
     * @param name Component name
     * @return /
     */
    Menu findByComponentName(String name);

    /**
     * Query by the menu's PID
     * @param pid /
     * @return /
     */
    List<Menu> findByPidOrderByMenuSort(long pid);

    /**
     * Query top-level menus
     * @return /
     */
    List<Menu> findByPidIsNullOrderByMenuSort();

    /**
     * Query menus by role ID and menu type
     * @param roleIds roleIDs
     * @param type Type
     * @return /
     */
    @Query(value = "SELECT m.* FROM sys_menu m, sys_roles_menus r WHERE " +
            "m.menu_id = r.menu_id AND r.role_id IN ?1 AND type != ?2 order by m.menu_sort asc",nativeQuery = true)
    LinkedHashSet<Menu> findByRoleIdsAndTypeNot(Set<Long> roleIds, int type);

    /**
     * 查询全部非指定类型的菜单（供超级管理员免角色关联直接构建全部导航菜单）
     *
     * @param type 需排除的菜单类型（如按钮类型 2）
     * @return 按排序号升序排列的菜单列表
     */
    List<Menu> findByTypeNotOrderByMenuSortAsc(int type);

    /**
     * 获取节点数量
     * @param id /
     * @return /
     */
    int countByPid(Long id);

    /**
     * Update node count
     * @param count /
     * @param menuId /
     */
    @Modifying
    @Query(value = " update sys_menu set sub_count = ?1 where menu_id = ?2 ",nativeQuery = true)
    void updateSubCntById(int count, Long menuId);
}
