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
package vip.eladmin.system.service;

import vip.eladmin.system.model.entity.Dept;
import vip.eladmin.system.model.resp.DeptDto;
import vip.eladmin.system.model.query.DeptQueryCriteria;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Set;

/**
* @author Zheng Jie
* @date 2019-03-25
*/
public interface DeptService {

    /**
     * Query all data
     * @param criteria Condition
     * @param isQuery /
     * @throws Exception /
     * @return /
     */
    List<DeptDto> queryAll(DeptQueryCriteria criteria, Boolean isQuery) throws Exception;

    /**
     * 按当前操作人数据范围查询部门全量树（支持按查询条件过滤并组装可见层级）
     *
     * @param criteria 查询条件
     * @return 部门树根节点 DTO 列表
     * @throws Exception 反射检查查询条件字段时可能抛出
     */
    List<DeptDto> queryTree(DeptQueryCriteria criteria) throws Exception;

    /**
     * 根据ID查询
     * @param id /
     * @return /
     */
    DeptDto findById(Long id);

    /**
     * Create
     * @param resources /
     */
    void create(Dept resources);

    /**
     * Edit
     * @param resources /
     */
    void update(Dept resources);

    /**
     * Delete
     * @param deptDtos /
     *
     */
    void delete(Set<DeptDto> deptDtos);

    /**
     * 按部门 ID 集合校验数据权限与关联关系后级联删除部门
     *
     * @param ids 待删除的部门 ID 集合
     */
    void deleteByIds(Set<Long> ids);

    /**
     * 根据PID查询
     * @param pid /
     * @return /
     */
    List<Dept> findByPid(long pid);

    /**
     * Query by role ID
     * @param id /
     * @return /
     */
    Set<Dept> findByRoleId(Long id);

    /**
     * Export data
     * @param queryAll Data to export
     * @param response /
     * @throws IOException /
     */
    void download(List<DeptDto> queryAll, HttpServletResponse response) throws IOException;

    /**
     * Get the departments to delete
     * @param deptList /
     * @param deptDtos /
     * @return /
     */
    Set<DeptDto> getDeleteDepts(List<Dept> deptList, Set<DeptDto> deptDtos);

    /**
     * Get sibling and parent data by ID
     * @param deptDto /
     * @param depts /
     * @return /
     */
    List<DeptDto> getSuperior(DeptDto deptDto, List<Dept> depts);

    /**
     * 按当前操作权限范围获取同级与上级部门树
     *
     * @param ids        当前选中部门 ID 列表
     * @param exclude    是否排除自身及下级
     * @param permission 权限场景（如 user:edit / dept:list）
     * @return 树形结果
     */
    Object getSuperiorTree(List<Long> ids, Boolean exclude, String permission);

    /**
     * 构建树形数据
     * @param deptDtos /
     * @return /
     */
    Object buildTree(List<DeptDto> deptDtos);

    /**
     * 验证是否被角色或用户关联
     * @param deptDtos /
     */
    void verification(Set<DeptDto> deptDtos);
}
