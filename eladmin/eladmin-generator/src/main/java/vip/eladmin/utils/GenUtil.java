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
package vip.eladmin.utils;

import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.template.*;
import cn.hutool.http.HtmlUtil;
import vip.eladmin.domain.GenConfig;
import vip.eladmin.domain.ColumnInfo;
import vip.eladmin.exception.BadRequestException;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.*;

/**
 * Code Generation
 *
 * @author Zheng Jie
 * @date 2019-01-02
 */
@SuppressWarnings({"unchecked", "all"})
public class GenUtil {

    private static final String TIMESTAMP = "Timestamp";

    private static final String BIGDECIMAL = "BigDecimal";

    public static final String PK = "PRI";

    public static final String EXTRA = "auto_increment";

    /**
     * Get the back-end code template names
     *
     * @return List
     */
    private static List<String> getAdminTemplateNames() {
        List<String> templateNames = new ArrayList<>();
        templateNames.add("Entity");
        templateNames.add("Dto");
        templateNames.add("Mapper");
        templateNames.add("Controller");
        templateNames.add("QueryCriteria");
        templateNames.add("Service");
        templateNames.add("ServiceImpl");
        templateNames.add("Repository");
        return templateNames;
    }

    /**
     * Get the front-end code template names
     *
     * @return List
     */
    private static List<String> getFrontTemplateNames() {
        List<String> templateNames = new ArrayList<>();
        templateNames.add("index");
        templateNames.add("api");
        return templateNames;
    }

    private static final TemplateEngine TEMPLATE_ENGINE = TemplateUtil.createEngine(
            new TemplateConfig("template", TemplateConfig.ResourceMode.CLASSPATH));

    /**
     * 预览前后端代码生成内容
     */
    public static List<Map<String, Object>> preview(List<ColumnInfo> columns, GenConfig genConfig) {
        Map<String, Object> genMap = getGenMap(columns, genConfig);
        List<Map<String, Object>> genList = new ArrayList<>();
        // Get the back-end templates
        List<String> templates = getAdminTemplateNames();
        for (String templateName : templates) {
            Map<String, Object> map = new HashMap<>(2);
            Template template = TEMPLATE_ENGINE.getTemplate("admin/" + templateName + ".ftl");
            map.put("content", template.render(genMap));
            map.put("name", templateName);
            genList.add(map);
        }
        // Get the front-end templates
        templates = getFrontTemplateNames();
        for (String templateName : templates) {
            Map<String, Object> map = new HashMap<>(2);
            Template template = TEMPLATE_ENGINE.getTemplate("front/" + templateName + ".ftl");
            map.put("content", template.render(genMap));
            map.put("name", templateName);
            genList.add(map);
        }
        return genList;
    }

    public static void download(List<ColumnInfo> columns, GenConfig genConfig, Path output) throws IOException {
        download(columns, genConfig, output, null);
    }

    public static void download(List<ColumnInfo> columns, GenConfig genConfig, Path output,
                                Map<String, Boolean> archivePaths) throws IOException {
        Path archiveRoot = output.toRealPath();
        writeFiles(columns, genConfig, archiveRoot.resolve("eladmin"), archiveRoot.resolve("eladmin-web"), false, archivePaths);
    }

    public static void generatorCode(List<ColumnInfo> columns, GenConfig genConfig,
                                     String backendDirectory, String frontendDirectory) throws IOException {
        GeneratorPaths.validateConfig(genConfig);
        Path backend = GeneratorPaths.backendRoot(backendDirectory);
        Path frontend = GeneratorPaths.frontendRoot(backend, frontendDirectory);
        if (!Files.isDirectory(backend.resolve(genConfig.getModuleName()), LinkOption.NOFOLLOW_LINKS)) {
            throw new BadRequestException("后端模块不存在或不是实际目录");
        }
        writeFiles(columns, genConfig, backend, frontend, Boolean.TRUE.equals(genConfig.getCover()), null);
    }

    private static void writeFiles(List<ColumnInfo> columns, GenConfig genConfig, Path backend, Path frontend,
                                   boolean cover, Map<String, Boolean> archivePaths) throws IOException {
        Map<String, Object> genMap = getGenMap(columns, genConfig);
        String className = genMap.get("className").toString();
        String apiName = genMap.get("changeClassName").toString();
        String views = GeneratorPaths.frontendViewPath(genConfig.getPath());
        Map<Path, String> targets = new LinkedHashMap<>();
        for (String templateName : getAdminTemplateNames()) {
            Path relative = getAdminFilePath(templateName, genConfig, className);
            targets.put(GeneratorPaths.resolveOutput(backend, relative), "admin/" + templateName + ".ftl");
        }
        for (String templateName : getFrontTemplateNames()) {
            Path relative = "api".equals(templateName)
                    ? Paths.get(GeneratorPaths.FRONTEND_API_PATH, apiName + ".js")
                    : Paths.get("src", "views", views, "index.vue");
            targets.put(GeneratorPaths.resolveOutput(frontend, relative), "front/" + templateName + ".ftl");
        }

        if (archivePaths != null) {
            Path archiveRoot = backend.getParent();
            for (Path target : targets.keySet()) {
                reserveArchivePath(archiveRoot.relativize(target), archivePaths);
            }
        }
        TemplateEngine engine = TemplateUtil.createEngine(new TemplateConfig("template", TemplateConfig.ResourceMode.CLASSPATH));
        for (Map.Entry<Path, String> target : targets.entrySet()) {
            genFile(target.getKey(), engine.getTemplate(target.getValue()), genMap, cover);
        }
    }

    private static void reserveArchivePath(Path relative, Map<String, Boolean> archivePaths) {
        // ZIP 可能在不区分大小写的文件系统上解压。true 标记文件，false 标记目录。
        String file = relative.toString().toLowerCase(Locale.ROOT);
        if (archivePaths.putIfAbsent(file, true) != null) {
            throw new BadRequestException("批量下载路径冲突：" + relative);
        }
        for (Path parent = relative.getParent(); parent != null; parent = parent.getParent()) {
            String directory = parent.toString().toLowerCase(Locale.ROOT);
            if (Boolean.TRUE.equals(archivePaths.putIfAbsent(directory, false))) {
                throw new BadRequestException("批量下载路径冲突：" + relative);
            }
        }
    }

    // Get template data
    private static Map<String, Object> getGenMap(List<ColumnInfo> columnInfos, GenConfig genConfig) {
        GeneratorPaths.validateConfig(genConfig);
        if (columnInfos.stream().filter(column -> PK.equals(column.getKeyType())).count() != 1) {
            throw new BadRequestException("表 " + genConfig.getTableName() + " 必须有且仅有一个主键字段");
        }
        // 存储模版字段数据
        Map<String, Object> genMap = new HashMap<>(16);
        // 接口别名
        genMap.put("apiAlias", StringUtils.defaultString(genConfig.getApiAlias()));
        // 包名称
        genMap.put("package", genConfig.getPack());
        // Module name
        genMap.put("moduleName", genConfig.getModuleName());
        // 作者
        genMap.put("author", escapeAuthorComment(genConfig.getAuthor()));
        // 创建日期
        genMap.put("date", LocalDate.now().toString());
        // Table name
        genMap.put("tableName", genConfig.getTableName());
        // Class name starting with an uppercase letter
        String className = StringUtils.toCapitalizeCamelCase(genConfig.getTableName());
        // Class name starting with a lowercase letter
        String changeClassName = StringUtils.toCamelCase(genConfig.getTableName());
        // Check whether to remove the table prefix
        if (StringUtils.isNotEmpty(genConfig.getPrefix())) {
            className = StringUtils.toCapitalizeCamelCase(StrUtil.removePrefix(genConfig.getTableName(), genConfig.getPrefix()));
            changeClassName = StringUtils.toCamelCase(StrUtil.removePrefix(genConfig.getTableName(), genConfig.getPrefix()));
            changeClassName = StringUtils.uncapitalize(changeClassName);
        }
        GeneratorPaths.validateIdentifier(className, "去表前缀后的类名不合法");
        GeneratorPaths.validateIdentifier(changeClassName, "去表前缀后的接口文件名不合法");
        // 保存类名
        genMap.put("className", className);
        // Save the class name starting with a lowercase letter
        genMap.put("changeClassName", changeClassName);
        // Has a Timestamp field
        genMap.put("hasTimestamp", false);
        // The query class has a Timestamp field
        genMap.put("queryHasTimestamp", false);
        // Has a BigDecimal field
        genMap.put("hasBigDecimal", false);
        // The query class has a BigDecimal field
        genMap.put("queryHasBigDecimal", false);
        // Whether a query needs to be created
        genMap.put("hasQuery", false);
        // Auto-increment primary key
        genMap.put("auto", false);
        // Has dictionary
        genMap.put("hasDict", false);
        // Has a date annotation
        genMap.put("hasDateAnnotation", false);
        // Save field info
        List<Map<String, Object>> columns = new ArrayList<>();
        // Save the query field info
        List<Map<String, Object>> queryColumns = new ArrayList<>();
        // Store dictionary info
        List<String> dicts = new ArrayList<>();
        // Store between info
        List<Map<String, Object>> betweens = new ArrayList<>();
        // Store non-null field info
        List<Map<String, Object>> isNotNullColumns = new ArrayList<>();

        for (ColumnInfo column : columnInfos) {
            String columnName = column.getColumnName();
            GeneratorPaths.validateIdentifier(columnName, "字段名只能使用字母、数字和下划线，且不能以数字开头");
            String dictName = StringUtils.isBlank(column.getDictName()) ? "" : column.getDictName();
            Map<String, Object> listMap = new HashMap<>(16);
            // 字段描述
            listMap.put("remark", StringUtils.defaultString(column.getRemark()));
            // 字段类型
            listMap.put("columnKey", column.getKeyType());
            // Primary key type
            String colType = ColUtil.cloToJava(column.getColumnType());
            if (colType == null) {
                throw new BadRequestException("字段 " + columnName + " 的数据库类型不受支持：" + column.getColumnType());
            }
            // 小写开头的字段名
            String changeColumnName = StringUtils.toCamelCase(columnName);
            // 大写开头的字段名
            String capitalColumnName = StringUtils.toCapitalizeCamelCase(columnName);
            GeneratorPaths.validateIdentifier(changeColumnName, "生成的字段名不合法");
            GeneratorPaths.validateIdentifier(capitalColumnName, "生成的字段名不合法");
            if (PK.equals(column.getKeyType())) {
                // Store primary key type
                genMap.put("pkColumnType", colType);
                // Store the field name starting with a lowercase letter
                genMap.put("pkChangeColName", changeColumnName);
                // Store the field name starting with an uppercase letter
                genMap.put("pkCapitalColName", capitalColumnName);
            }
            // Whether a Timestamp field exists
            if (TIMESTAMP.equals(colType)) {
                genMap.put("hasTimestamp", true);
            }
            // Whether a BigDecimal field exists
            if (BIGDECIMAL.equals(colType)) {
                genMap.put("hasBigDecimal", true);
            }
            // Whether the primary key auto-increments
            if (EXTRA.equals(column.getExtra())) {
                genMap.put("auto", true);
            }
            // 主键存在字典
            if (!dictName.isEmpty()) {
                genMap.put("hasDict", true);
                if (!dicts.contains(dictName)) {
                    dicts.add(dictName);
                }
            }

            // Store field type
            listMap.put("columnType", colType);
            // 存储字原始段名称
            listMap.put("columnName", columnName);
            // 不为空
            listMap.put("istNotNull", column.getNotNull());
            // Field list display
            listMap.put("columnShow", column.getListShow());
            // Form display
            listMap.put("formShow", column.getFormShow());
            // Form component type
            listMap.put("formType", StringUtils.isNotBlank(column.getFormType()) ? column.getFormType() : "Input");
            // Field name starting with a lowercase letter
            listMap.put("changeColumnName", changeColumnName);
            //Field name starting with an uppercase letter
            listMap.put("capitalColumnName", capitalColumnName);
            // 字典名称
            listMap.put("dictName", dictName);
            // 日期注解
            listMap.put("dateAnnotation", column.getDateAnnotation());
            if (StringUtils.isNotBlank(column.getDateAnnotation())) {
                genMap.put("hasDateAnnotation", true);
            }
            // Add non-null field info
            if (column.getNotNull()) {
                isNotNullColumns.add(listMap);
            }
            // Check whether there is a query; if so, set the query fields into columnQuery
            if (!StringUtils.isBlank(column.getQueryType())) {
                // Query type
                listMap.put("queryType", column.getQueryType());
                // Whether a query exists
                genMap.put("hasQuery", true);
                if (TIMESTAMP.equals(colType)) {
                    // Store Timestamp type in the query
                    genMap.put("queryHasTimestamp", true);
                }
                if (BIGDECIMAL.equals(colType)) {
                    // Store BigDecimal type in the query
                    genMap.put("queryHasBigDecimal", true);
                }
                if ("between".equalsIgnoreCase(column.getQueryType())) {
                    betweens.add(listMap);
                } else {
                    // Add to the query list
                    queryColumns.add(listMap);
                }
            }
            // Add to the field list
            columns.add(listMap);
        }
        // Save field list
        genMap.put("columns", columns);
        // Save query list
        genMap.put("queryColumns", queryColumns);
        // Save field list
        genMap.put("dicts", dicts);
        // Save query list
        genMap.put("betweens", betweens);
        // Save non-null field info
        genMap.put("isNotNullColumns", isNotNullColumns);
        return genMap;
    }

    private static String escapeAuthorComment(String author) {
        // 防止注释结束符、Javadoc 内联标签和 Java Unicode 转义改变生成源码。
        return HtmlUtil.escape(StringUtils.defaultString(author))
                .replace("\\", "&#92;")
                .replace("*/", "*&#47;")
                .replace("{", "&#123;")
                .replaceAll("[\\p{Cntrl}\\u2028\\u2029]+", " ");
    }

    private static Path getAdminFilePath(String templateName, GenConfig genConfig, String className) {
        Path packagePath = Paths.get(genConfig.getModuleName(), "src", "main", "java", genConfig.getPack().replace('.', '/'));
        switch (templateName) {
            case "Entity":
                return packagePath.resolve(Paths.get("domain", className + ".java"));
            case "Controller":
                return packagePath.resolve(Paths.get("rest", className + "Controller.java"));
            case "Service":
                return packagePath.resolve(Paths.get("service", className + "Service.java"));
            case "ServiceImpl":
                return packagePath.resolve(Paths.get("service", "impl", className + "ServiceImpl.java"));
            case "Dto":
                return packagePath.resolve(Paths.get("service", "dto", className + "Dto.java"));
            case "QueryCriteria":
                return packagePath.resolve(Paths.get("service", "dto", className + "QueryCriteria.java"));
            case "Mapper":
                return packagePath.resolve(Paths.get("service", "mapstruct", className + "Mapper.java"));
            case "Repository":
                return packagePath.resolve(Paths.get("repository", className + "Repository.java"));
            default:
                throw new IllegalArgumentException("未知后端模板：" + templateName);
        }
    }

    private static void genFile(Path output, Template template, Map<String, Object> map, boolean cover) throws IOException {
        if (!cover && Files.exists(output, LinkOption.NOFOLLOW_LINKS)) {
            return;
        }
        Path directory = Files.createDirectories(output.getParent());
        Path temporary = Files.createTempFile(directory, "eladmin-gen-", ".tmp");
        try {
            try (Writer writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
                template.render(map, writer);
            }
            if (cover) {
                Files.move(temporary, output, StandardCopyOption.REPLACE_EXISTING);
            } else {
                Files.move(temporary, output);
            }
        } catch (FileAlreadyExistsException e) {
            if (cover) {
                throw e;
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
