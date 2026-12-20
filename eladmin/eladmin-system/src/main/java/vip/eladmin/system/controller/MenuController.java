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
package vip.eladmin.system.controller;

import vip.eladmin.common.i18n.I18nUtils;
import cn.hutool.core.collection.CollectionUtil;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import vip.eladmin.common.annotation.Log;
import vip.eladmin.system.model.entity.Menu;
import vip.eladmin.common.exception.BadRequestException;
import vip.eladmin.system.model.resp.MenuVo;
import vip.eladmin.system.service.AuthorizationService;
import vip.eladmin.system.service.MenuService;
import vip.eladmin.system.model.resp.MenuDto;
import vip.eladmin.system.model.query.MenuQueryCriteria;
import vip.eladmin.system.convert.MenuMapper;
import vip.eladmin.common.model.PageResult;
import vip.eladmin.common.utils.PageUtil;
import vip.eladmin.common.utils.SecurityUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import javax.servlet.http.HttpServletResponse;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author Zheng Jie
 * @date 2018-12-03
 */
@RestController
@RequiredArgsConstructor
@Api(tags = "System: menu management")
@RequestMapping("/api/menus")
public class MenuController {

    private final MenuService menuService;
    private final MenuMapper menuMapper;
    private final AuthorizationService authorizationService;
    private static final String ENTITY_NAME = "菜单";

    @ApiOperation("Export menu data")
    @GetMapping(value = "/download")
    @PreAuthorize("@el.check('menu:list')")
    public void exportMenu(HttpServletResponse response, MenuQueryCriteria criteria) throws Exception {
        menuService.download(menuService.queryAll(criteria, false), response);
    }

    @GetMapping(value = "/build")
    @ApiOperation("Get the menus needed by the front end")
    public ResponseEntity<List<MenuVo>> buildMenus(){
        List<MenuDto> menuDtoList = menuService.findByUser(SecurityUtils.getCurrentUserId());
        List<MenuDto> menus = menuService.buildTree(menuDtoList);
        List<MenuVo> menuVos = menuService.buildMenus(menus);
        localizeMenuVos(menuVos);
        return new ResponseEntity<>(menuVos,HttpStatus.OK);
    }

    @ApiOperation("返回全部菜单树")
    @GetMapping(value = "/tree")
    @PreAuthorize("@el.check('menu:list','roles:list')")
    public ResponseEntity<List<MenuDto>> queryMenuTree() throws Exception {
        List<MenuDto> menuDtoList = menuService.queryAll(new MenuQueryCriteria(), false);
        List<MenuDto> tree = menuService.buildTree(menuDtoList);
        // read-only tree (role permissions, parent picker): show titles in the request language
        localizeMenuDtos(tree);
        return new ResponseEntity<>(tree, HttpStatus.OK);
    }

    @ApiOperation("返回全部的菜单")
    @GetMapping(value = "/lazy")
    @PreAuthorize("@el.check('menu:list','roles:list')")
    public ResponseEntity<List<MenuDto>> queryAllMenu(@RequestParam Long pid){
        return new ResponseEntity<>(menuService.getMenus(pid),HttpStatus.OK);
    }

    @ApiOperation("Return all child node IDs by menu ID, including itself ID")
    @GetMapping(value = "/child")
    @PreAuthorize("@el.check('menu:list','roles:list')")
    public ResponseEntity<Object> childMenu(@RequestParam Long id){
        Set<Menu> menuSet = new HashSet<>();
        List<MenuDto> menuList = menuService.getMenus(id);
        Menu current = menuService.findOne(id);
        if (current != null && current.getId() != null) {
            menuSet.add(current);
        }
        menuSet = menuService.getChildMenus(menuMapper.toEntity(menuList), menuSet);
        Set<Long> ids = menuSet.stream().map(Menu::getId).collect(Collectors.toSet());
        return new ResponseEntity<>(ids,HttpStatus.OK);
    }

    @GetMapping
    @ApiOperation("Query menus")
    @PreAuthorize("@el.check('menu:list')")
    public ResponseEntity<PageResult<MenuDto>> queryMenu(MenuQueryCriteria criteria) throws Exception {
        List<MenuDto> menuDtoList = menuService.queryAll(criteria, false);
        if (criteria.getPid() != null) {
            return new ResponseEntity<>(PageUtil.toPage(menuDtoList, menuDtoList.size()), HttpStatus.OK);
        }
        List<MenuDto> treeList = menuService.buildTree(menuDtoList);
        return new ResponseEntity<>(PageUtil.toPage(treeList, treeList.size()), HttpStatus.OK);
    }

    @ApiOperation("Query menus:Get sibling and parent data by ID")
    @PostMapping("/superior")
    @PreAuthorize("@el.check('menu:list')")
    public ResponseEntity<List<MenuDto>> getMenuSuperior(@RequestBody List<Long> ids) {
        Set<MenuDto> menuDtos = new LinkedHashSet<>();
        if(CollectionUtil.isNotEmpty(ids)){
            for (Long id : ids) {
                MenuDto menuDto = menuService.findById(id);
                List<MenuDto> menuDtoList = menuService.getSuperior(menuDto, new ArrayList<>());
                for (MenuDto menu : menuDtoList) {
                    if(menu.getId().equals(menuDto.getPid())) {
                        menu.setSubCount(menu.getSubCount() - 1);
                    }
                }
                menuDtos.addAll(menuDtoList);
            }
            // When editing a menu, do not show itself and its descendants, to avoid circular PID data
            menuDtos = menuDtos.stream().filter(i -> !ids.contains(i.getId())).collect(Collectors.toSet());
            return new ResponseEntity<>(menuService.buildTree(new ArrayList<>(menuDtos)),HttpStatus.OK);
        }
        return new ResponseEntity<>(menuService.getMenus(null),HttpStatus.OK);
    }

    @Log("新增菜单")
    @ApiOperation("新增菜单（仅超级管理员维护）")
    @PostMapping
    @PreAuthorize("@el.check('menu:add')")
    public ResponseEntity<Object> createMenu(@Validated @RequestBody Menu resources){
        authorizationService.requireAdmin(authorizationService.getCurrentOperator());
        if (resources.getId() != null) {
            throw new BadRequestException("新增" + ENTITY_NAME + "不能包含 ID");
        }
        menuService.create(resources);
        return new ResponseEntity<>(HttpStatus.CREATED);
    }

    @Log("修改菜单")
    @ApiOperation("修改菜单（仅超级管理员维护）")
    @PutMapping
    @PreAuthorize("@el.check('menu:edit')")
    public ResponseEntity<Object> updateMenu(@Validated(Menu.Update.class) @RequestBody Menu resources){
        authorizationService.requireAdmin(authorizationService.getCurrentOperator());
        menuService.update(resources);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

    @Log("删除菜单")
    @ApiOperation("删除菜单（仅超级管理员维护）")
    @DeleteMapping
    @PreAuthorize("@el.check('menu:del')")
    public ResponseEntity<Object> deleteMenu(@RequestBody Set<Long> ids){
        authorizationService.requireAdmin(authorizationService.getCurrentOperator());
        if (ids == null || ids.isEmpty()) {
            throw new BadRequestException("请选择需要删除的菜单");
        }
        Set<Menu> menuSet = new HashSet<>();
        for (Long id : ids) {
            Menu current = menuService.findOne(id);
            if (current != null && current.getId() != null) {
                List<MenuDto> menuList = menuService.getMenus(id);
                menuSet.add(current);
                menuSet = menuService.getChildMenus(menuMapper.toEntity(menuList), menuSet);
            }
        }
        if (!menuSet.isEmpty()) {
            menuService.delete(menuSet);
        }
        return new ResponseEntity<>(HttpStatus.OK);
    }

    private static void localizeMenuVos(List<MenuVo> menus) {
        if (menus == null || !I18nUtils.isEnglish()) {
            return;
        }
        for (MenuVo menu : menus) {
            if (menu.getMeta() != null) {
                menu.getMeta().setTitle(I18nUtils.data("menu." + menu.getMeta().getTitle(), menu.getMeta().getTitle()));
            }
            localizeMenuVos(menu.getChildren());
        }
    }

    private static void localizeMenuDtos(List<MenuDto> menus) {
        if (menus == null || !I18nUtils.isEnglish()) {
            return;
        }
        for (MenuDto menu : menus) {
            menu.setTitle(I18nUtils.data("menu." + menu.getTitle(), menu.getTitle()));
            localizeMenuDtos(menu.getChildren());
        }
    }
}
