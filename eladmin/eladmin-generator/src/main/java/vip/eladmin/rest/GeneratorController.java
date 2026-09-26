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
package vip.eladmin.rest;

import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import vip.eladmin.domain.ColumnInfo;
import vip.eladmin.domain.GenConfig;
import vip.eladmin.domain.dto.GeneratorCodeDto;
import vip.eladmin.domain.vo.TableInfo;
import vip.eladmin.exception.BadRequestException;
import vip.eladmin.service.GenConfigService;
import vip.eladmin.service.GeneratorService;
import vip.eladmin.utils.PageResult;
import vip.eladmin.utils.PageUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * @author Zheng Jie
 * @date 2019-01-02
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/generator")
@Api(tags = "系统：代码生成管理")
@PreAuthorize("@el.check('generator:manage')")
public class GeneratorController {

    private static final int MAX_BATCH_TABLES = 100;

    private final GeneratorService generatorService;
    private final GenConfigService genConfigService;

    @Value("${generator.enabled}")
    private Boolean generatorEnabled;

    @ApiOperation("Query database data")
    @GetMapping(value = "/tables/all")
    public ResponseEntity<Object> queryAllTables(){
        return new ResponseEntity<>(generatorService.getTables(), HttpStatus.OK);
    }

    @ApiOperation("Query database data")
    @GetMapping(value = "/tables")
    public ResponseEntity<PageResult<TableInfo>> queryTables(@RequestParam(defaultValue = "") String name,
                                                             @RequestParam(defaultValue = "0")Integer page,
                                                             @RequestParam(defaultValue = "10")Integer size){
        int[] startEnd = PageUtil.transToStartEnd(page, size);
        return new ResponseEntity<>(generatorService.getTables(name,startEnd), HttpStatus.OK);
    }

    @ApiOperation("Query field data")
    @GetMapping(value = "/columns")
    public ResponseEntity<PageResult<ColumnInfo>> queryColumns(@RequestParam String tableName){
        List<ColumnInfo> columnInfos = generatorService.getColumns(tableName);
        return new ResponseEntity<>(PageUtil.toPage(columnInfos,columnInfos.size()), HttpStatus.OK);
    }

    @ApiOperation("Save field data")
    @PutMapping
    public ResponseEntity<HttpStatus> saveColumn(@RequestBody List<ColumnInfo> columnInfos){
        generatorService.save(columnInfos);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @ApiOperation("Sync field data")
    @PostMapping(value = "sync")
    public ResponseEntity<HttpStatus> syncColumn(@RequestBody List<String> tables){
        for (String table : tables) {
            generatorService.sync(generatorService.getColumns(table), generatorService.query(table));
        }
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @ApiOperation("批量下载生成代码")
    @PostMapping("/download/batch")
    public void downloadBatch(@RequestBody List<String> tableNames, HttpServletRequest request, HttpServletResponse response) {
        if (tableNames.isEmpty() || tableNames.size() > MAX_BATCH_TABLES) {
            throw new BadRequestException("请选择 1 至 " + MAX_BATCH_TABLES + " 张表");
        }
        List<GenConfig> configs = new ArrayList<>();
        for (String tableName : new LinkedHashSet<>(tableNames)) {
            configs.add(genConfigService.find(tableName));
        }
        generatorService.downloadBatch(configs, request, response);
    }

    @ApiOperation("生成代码")
    @PostMapping
    public ResponseEntity<Object> generatorCode(@Validated @RequestBody GeneratorCodeDto generatorCodeDto, HttpServletRequest request, HttpServletResponse response){
        String tableName = generatorCodeDto.getTableName();
        Integer type = generatorCodeDto.getType();
        if(!generatorEnabled && type == 0){
            throw new BadRequestException("Code generation is not allowed in this environment, please choose preview or download to view!");
        }
        switch (type){
            // 生成代码
            case 0: generatorService.generator(genConfigService.find(tableName));
                    break;
            // 预览
            case 1: return generatorService.preview(genConfigService.find(tableName));
            // 打包
            case 2: generatorService.download(genConfigService.find(tableName), request, response);
                    break;
            default: throw new BadRequestException("No such option");
        }
        return new ResponseEntity<>(HttpStatus.OK);
    }
}
