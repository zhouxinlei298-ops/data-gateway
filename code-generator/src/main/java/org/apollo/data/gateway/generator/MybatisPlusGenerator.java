package org.apollo.data.gateway.generator;

import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;
import java.util.function.Function;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.NumberUtil;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.generator.FastAutoGenerator;
import com.baomidou.mybatisplus.generator.IFill;
import com.baomidou.mybatisplus.generator.config.*;
import com.baomidou.mybatisplus.generator.config.builder.CustomFile;
import com.baomidou.mybatisplus.generator.config.po.TableInfo;
import com.baomidou.mybatisplus.generator.config.rules.DateType;
import com.baomidou.mybatisplus.generator.config.rules.DbColumnType;
import com.baomidou.mybatisplus.generator.config.rules.NamingStrategy;
import com.baomidou.mybatisplus.generator.engine.FreemarkerTemplateEngine;
import com.baomidou.mybatisplus.generator.fill.Property;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.type.JdbcType;

/**
 * 代码生成
 *
 * @author zhouxinlei
 * @since 2022-03-02 18:59:08
 * @see com.baomidou.mybatisplus.generator.FastAutoGenerator
 */
public class MybatisPlusGenerator {

    /**
     * 获取代码生成器支持的业务模块映射。
     *
     * @return 模块序号与业务包名的映射
     */
    public static Map<String, String> getModuleMap() {
        Map<String, String> moduleMap = Maps.newHashMap();
        moduleMap.put("0", "application");
        moduleMap.put("1", "api");
        moduleMap.put("2", "mapping");
        moduleMap.put("3", "task");
        moduleMap.put("4", "system");
        return moduleMap;
    }

    /**
     * 启动本地代码生成器；执行前必须确认目标库已应用表结构。
     *
     * @param args 命令行参数，当前不使用
     */
    public static void main(String[] args) {
        extractCodeGenerator("data-gateway-server", "data-gateway-server", "org.apollo.data.gateway");
    }

    private static void extractCodeGenerator(String apiModule, String serverModule, String parentPackage) {
        String projectPath = System.getProperty("user.dir");
        AtomicReference<String> moduleName = new AtomicReference<>("");

        // 数据源配置；本地库可通过系统属性或环境变量覆盖，避免每个开发者修改源码。
        String databaseUrl = System.getProperty("data.gateway.generator.db.url",
                System.getenv("DATA_GATEWAY_GENERATOR_DB_URL"));
        if (databaseUrl == null || databaseUrl.isBlank()) {
            databaseUrl = "jdbc:mysql://127.0.0.1:3306/apollo_local_data_gateway?serverTimezone=Asia/Shanghai&characterEncoding=UTF-8&useUnicode=true&useSSL=false&tinyInt1isBit=true";
        }
        String databaseUsername = System.getProperty("data.gateway.generator.db.username",
                System.getenv().getOrDefault("DATA_GATEWAY_GENERATOR_DB_USERNAME", "root"));
        String databasePassword = System.getProperty("data.gateway.generator.db.password",
                System.getenv().getOrDefault("DATA_GATEWAY_GENERATOR_DB_PASSWORD", "123456"));
        DataSourceConfig.Builder dataSourceBuilder = new DataSourceConfig.Builder(databaseUrl, databaseUsername,
                databasePassword)
            .typeConvertHandler((globalConfig, typeRegistry, metaInfo) -> {
                // 兼容旧版本转换成Integer
                JdbcType jdbcType = metaInfo.getJdbcType();
                String remarks = metaInfo.getRemarks();
                // 仅数值型状态/删除列按布尔语义处理，VARCHAR 枚举状态保持字符串。
                if (remarks != null && (remarks.contains("状态") || remarks.contains("删除"))
                        && JdbcType.TINYINT == jdbcType) {
                    return DbColumnType.BOOLEAN;
                }
                if (JdbcType.TINYINT == jdbcType) {
                    return DbColumnType.INTEGER;
                }
                else if (JdbcType.SMALLINT == jdbcType) {
                    return DbColumnType.BOOLEAN;
                }
                return typeRegistry.getColumnType(metaInfo);
            });

        // 全局配置
        BiConsumer<Function<String, String>, GlobalConfig.Builder> globalConfigBiConsumer = (scanner,
                builder) -> builder.outputDir(serverModule.concat("/src/main/java"))
                    .author(scanner.apply("请输入作者名称？"))
                    .enableSwagger()
                    .dateType(DateType.TIME_PACK)
                    .commentDate(DatePattern.NORM_DATETIME_PATTERN);

        // 包配置
        BiConsumer<Function<String, String>, PackageConfig.Builder> packageConfigBiConsumer = (scanner, builder) -> {
            String apply = scanner.apply("请输入模块序号？" + "0.应用 1.接口 2.映射 3.任务 4.系统");
            boolean number = NumberUtil.isNumber(apply);
            if (!number) {
                throw new RuntimeException("输入内容不合法");
            }
            moduleName.set(getModuleMap().get(apply));
            String mapperPath = projectPath.concat("/").concat(serverModule).concat("/src/main/resources/mapper");
            Map<OutputFile, String> outputFileStringMap = Maps.newHashMap();
            outputFileStringMap.put(OutputFile.xml, mapperPath);
            if (moduleName.get() != null) {
                builder.parent(parentPackage)
                    .entity("infrastructure.entity.".concat(moduleName.get()))
                    .service("domain.repository.".concat(moduleName.get()))
                    .serviceImpl("infrastructure.repository.".concat(moduleName.get()))
                    .mapper("infrastructure.mapper")
                    .xml("mapper.xml")
                    .controller("interfaces.controller")
                    .pathInfo(outputFileStringMap)
                    .build();
            }
            else {
                builder.parent(parentPackage)
                    .entity("infrastructure.entity")
                    .service("domain.repository")
                    .serviceImpl("infrastructure.repository")
                    .mapper("infrastructure.mapper")
                    .xml("mapper.xml")
                    .controller("interfaces.controller")
                    .pathInfo(outputFileStringMap)
                    .build();
            }
        };

        // 代码生成器
        FastAutoGenerator.create(dataSourceBuilder)
            .globalConfig(globalConfigBiConsumer)
            .packageConfig(packageConfigBiConsumer)
            .strategyConfig(MybatisPlusGenerator::getStrategyConfig)
            .injectionConfig((scanner, builder) -> getInjectionConfig(parentPackage, apiModule, serverModule,
                    moduleName.get(), builder))
            .templateEngine(getTemplateEngine())
            .execute();
    }

    private static FreemarkerTemplateEngine getTemplateEngine() {
        return new FreemarkerTemplateEngine() {
            @Override
            protected void outputCustomFile(@org.jetbrains.annotations.NotNull List<CustomFile> customFiles,
                    @org.jetbrains.annotations.NotNull TableInfo tableInfo,
                    @org.jetbrains.annotations.NotNull Map<String, Object> objectMap) {
                String entityName = tableInfo.getEntityName();
                String parentPath = getPathInfo(OutputFile.parent);
                customFiles.forEach(file -> {
                    String filePath = StringUtils.isNotBlank(file.getFilePath()) ? file.getFilePath() : parentPath;
                    String fileName = filePath + File.separator + entityName + file.getFileName();
                    outputFile(new File(fileName), objectMap, file.getTemplatePath(), file.isFileOverride());
                });
            }
        };
    }

    /**
     * 构建自定义代码生成文件配置。
     *
     * @param fileName 生成文件名称
     * @param packageName 生成代码的包名
     * @param filePath 生成文件的目标路径
     * @param templatePath 代码模板路径
     * @return 自定义生成文件配置
     */
    public static CustomFile getFileConfig(String fileName, String packageName, String filePath, String templatePath) {
        CustomFile.Builder fileConfigBuilder = new CustomFile.Builder();
        fileConfigBuilder.fileName(fileName);
        fileConfigBuilder.packageName(packageName);
        fileConfigBuilder.filePath(filePath);
        fileConfigBuilder.templatePath(templatePath);
        fileConfigBuilder.enableFileOverride();
        return fileConfigBuilder.build();
    }

    /**
     * 注入配置
     *
     * @param parentPackage 父包名
     * @param builder 注入构造
     * @param apiModule 接口模块目录名
     * @param serverModule 服务模块目录名
     * @param moduleName 生成代码所属的业务模块名
     */
    private static void getInjectionConfig(String parentPackage, String apiModule, String serverModule,
            String moduleName, InjectionConfig.Builder builder) {

        List<CustomFile> customFileList = Lists.newArrayList();
        Map<String, CustomFile> filePathMap = Maps.newHashMap();
        String projectPath = System.getProperty("user.dir");
        String packageName = parentPackage.replaceAll("\\.", "/");
        String apiPath = projectPath.concat("/").concat(apiModule).concat("/src/main/java/").concat(packageName);
        String serverPath = projectPath.concat("/").concat(serverModule).concat("/src/main/java/").concat(packageName);

        // dto模板配置
        String dtoPackage = parentPackage.concat(".domain.model.dto.".concat(moduleName));
        String dtoDir = apiPath.concat("/domain/model/dto/".concat(moduleName));
        CustomFile dtoFileConfig = getFileConfig("DTO.java", dtoPackage, dtoDir, "/templates/ctx_dto.java.ftl");
        customFileList.add(dtoFileConfig);
        filePathMap.put("dtoConfig", dtoFileConfig);

        // saveDto模板配置
        CustomFile saveDtoConfig = getFileConfig("SaveDTO.java", dtoPackage, dtoDir,
                "/templates/ctx_save_dto.java.ftl");

        customFileList.add(saveDtoConfig);
        filePathMap.put("saveDtoConfig", saveDtoConfig);

        // updateDto模板配置
        CustomFile updateDtoConfig = getFileConfig("UpdateDTO.java", dtoPackage, dtoDir,
                "/templates/ctx_update_dto.java.ftl");

        customFileList.add(updateDtoConfig);
        filePathMap.put("updateDtoConfig", updateDtoConfig);
        // VO模板配置
        CustomFile voFileConfig = getFileConfig("VO.java", parentPackage.concat(".domain.model.vo.".concat(moduleName)),
                apiPath.concat("/domain/model/vo/".concat(moduleName)), "/templates/ctx_vo.java.ftl");
        customFileList.add(voFileConfig);
        filePathMap.put("voConfig", voFileConfig);

        // convert模板配置
        CustomFile convertFileConfig = getFileConfig("Convert.java", parentPackage.concat(".domain.convert"),
                serverPath.concat("/domain/convert"), "/templates/ctx_convert.java.ftl");

        customFileList.add(convertFileConfig);
        filePathMap.put("convertConfig", convertFileConfig);

        // insideService模板配置
        CustomFile insideServiceConfig = getFileConfig("Service.java",
                parentPackage.concat(".application.service.".concat(moduleName)),
                serverPath.concat("/application/service/".concat(moduleName)),
                "/templates/ctx_inside_service.java.ftl");

        customFileList.add(insideServiceConfig);
        filePathMap.put("insideServiceConfig", insideServiceConfig);

        // insideServiceImpl模板配置
        CustomFile insideServiceImplConfig = getFileConfig("ServiceImpl.java",
                parentPackage.concat(".domain.service.".concat(moduleName)),
                serverPath.concat("/domain/service/".concat(moduleName)), "/templates/ctx_inside_serviceImpl.java.ftl");

        customFileList.add(insideServiceImplConfig);
        filePathMap.put("insideServiceImplConfig", insideServiceImplConfig);
        InjectionConfig injectionConfig = builder.beforeOutputFile((tableInfo, objectMap) -> {
            objectMap.put("customizeConfig", filePathMap);
        }).customFile(customFileList).build();
        System.out.println(injectionConfig);
    }

    /**
     * 策略配置
     *
     * @param scanner 输入
     * @param builder 策略构造
     */
    private static void getStrategyConfig(Function<String, String> scanner, StrategyConfig.Builder builder) {
        builder.addInclude(getTables(scanner.apply("请输入表名，多个英文逗号分隔？所有输入 all")))
            .addTablePrefix("sys_")
            .entityBuilder()
            .javaTemplate("/templates/ctx_entity.java")
            .enableFileOverride()
            .idType(IdType.ASSIGN_ID)
            .enableLombok()
            .enableChainModel()
            .enableTableFieldAnnotation()
            .logicDeleteColumnName("is_delete")
            .logicDeletePropertyName("isDelete")
            .addTableFills(getTableFillList())
            .naming(NamingStrategy.underline_to_camel)
            .columnNaming(NamingStrategy.underline_to_camel)
            .mapperBuilder()
            .mapperAnnotation(Mapper.class)
            .enableFileOverride()
            .serviceBuilder()
            .serviceTemplate("/templates/ctx_service.java")
            .serviceImplTemplate("/templates/ctx_serviceImpl.java")
            .enableFileOverride()
            .formatServiceFileName("%sRepository")
            .formatServiceImplFileName("%sRepositoryImpl")
            .build()
            .controllerBuilder()
            .template("/templates/ctx_controller.java")
            .enableRestStyle()
            .enableHyphenStyle()
            .enableFileOverride()
            .build();
    }

    private static List<IFill> getTableFillList() {
        List<IFill> propertyList = Lists.newArrayList();
        Property tenantIdProperty = new Property("tenantId", FieldFill.INSERT);
        propertyList.add(tenantIdProperty);
        Property createDateTimeProperty = new Property("createdAt", FieldFill.INSERT);
        propertyList.add(createDateTimeProperty);
        Property createNameProperty = new Property("createdBy", FieldFill.INSERT);
        propertyList.add(createNameProperty);
        Property updateDateTimeProperty = new Property("updatedAt", FieldFill.INSERT_UPDATE);
        propertyList.add(updateDateTimeProperty);
        Property updateNameProperty = new Property("updatedBy", FieldFill.INSERT_UPDATE);
        propertyList.add(updateNameProperty);
        Property modifyDateTimeProperty = new Property("updateTime", FieldFill.INSERT_UPDATE);
        propertyList.add(modifyDateTimeProperty);
        Property modifyUserNameProperty = new Property("updateUser", FieldFill.INSERT_UPDATE);
        propertyList.add(modifyUserNameProperty);
        return propertyList;
    }

    protected static List<String> getTables(String tables) {
        return "all".equals(tables) ? Collections.emptyList() : Arrays.asList(tables.split(","));
    }

}
