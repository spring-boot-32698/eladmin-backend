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

import vip.eladmin.system.model.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * @author Zheng Jie
 * @date 2018-11-22
 */
public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {

    /**
     * Query by username
     * @param username Username
     * @return /
     */
    User findByUsername(String username);

    /**
     * 按用户名轻量查询账号 ID 与规范用户名（避免加载 EAGER 角色与岗位关联）
     *
     * @param username 用户名
     * @return 结果行，每行依次为 user_id、username
     */
    @Query(value = "select user_id, username from sys_user where username = ?1", nativeQuery = true)
    List<Object[]> findBasicByUsername(String username);

    /**
     * 根据邮箱查询
     * @param email 邮箱
     * @return /
     */
    User findByEmail(String email);

    /**
     * Query by phone number
     * @param phone Phone number
     * @return /
     */
    User findByPhone(String phone);

    /**
     * Change password
     * @param username Username
     * @param pass Password
     * @param lastPasswordResetTime /
     */
    @Modifying
    @Query(value = "update sys_user set password = ?2 , pwd_reset_time = ?3 where username = ?1",nativeQuery = true)
    void updatePass(String username, String pass, Date lastPasswordResetTime);

    /**
     * Change email
     * @param username Username
     * @param email Email
     */
    @Modifying
    @Query(value = "update sys_user set email = ?2 where username = ?1",nativeQuery = true)
    void updateEmail(String username, String email);

    /**
     * Query users by role
     * @param roleId /
     * @return /
     */
    @Query(value = "SELECT u.* FROM sys_user u, sys_users_roles r WHERE" +
            " u.user_id = r.user_id AND r.role_id = ?1", nativeQuery = true)
    List<User> findByRoleId(Long roleId);

    /**
     * 根据菜单查询
     * @param id 菜单ID
     * @return /
     */
    @Query(value = "SELECT u.* FROM sys_user u, sys_users_roles ur, sys_roles_menus rm WHERE\n" +
            "u.user_id = ur.user_id AND ur.role_id = rm.role_id AND rm.menu_id = ?1 group by u.user_id", nativeQuery = true)
    List<User> findByMenuId(Long id);

    /**
     * 根据岗位查询
     * @param ids /
     * @return /
     */
    @Query(value = "SELECT count(1) FROM sys_user u, sys_users_jobs j WHERE u.user_id = j.user_id AND j.job_id IN ?1", nativeQuery = true)
    int countByJobs(Set<Long> ids);

    /**
     * Query by department
     * @param deptIds /
     * @return /
     */
    @Query(value = "SELECT count(1) FROM sys_user u WHERE u.dept_id IN ?1", nativeQuery = true)
    int countByDepts(Set<Long> deptIds);

    /**
     * Query by role
     * @param ids /
     * @return /
     */
    @Query(value = "SELECT count(1) FROM sys_user u, sys_users_roles r WHERE " +
            "u.user_id = r.user_id AND r.role_id in ?1", nativeQuery = true)
    int countByRoles(Set<Long> ids);

    /**
     * Reset password
     * @param ids , 
     * @param pwd , 
     */
    @Modifying
    @Query(value = "update sys_user set password = ?2, pwd_reset_time = ?3 where user_id = ?1", nativeQuery = true)
    int resetPwd(Long id, String password, Date resetTime);

    /**
     * 统计持有指定角色编码且处于启用状态的用户数量（用于禁止禁用或移除最后一个超级管理员）
     *
     * @param roleCode 角色编码
     * @return 启用用户数量
     */
    @Query(value = "SELECT COUNT(DISTINCT u.user_id) FROM sys_user u " +
            "JOIN sys_users_roles ur ON u.user_id = ur.user_id " +
            "JOIN sys_role r ON ur.role_id = r.role_id " +
            "WHERE r.code = ?1 AND u.enabled = b'1'", nativeQuery = true)
    int countEnabledByRoleCode(String roleCode);

    /**
     * 按角色编码查询关联的用户 ID 列表（用于超管菜单缓存清理）
     *
     * @param roleCode 角色编码
     * @return 用户 ID 列表
     */
    @Query(value = "SELECT DISTINCT u.user_id FROM sys_user u " +
            "JOIN sys_users_roles ur ON u.user_id = ur.user_id " +
            "JOIN sys_role r ON ur.role_id = r.role_id " +
            "WHERE r.code = ?1", nativeQuery = true)
    List<Long> findIdsByRoleCode(String roleCode);
}
