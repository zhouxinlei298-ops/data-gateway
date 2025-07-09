package org.apollo.data.gateway.generator;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.NumberUtil;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.generator.FastAutoGenerator;
import com.baomidou.mybatisplus.generator.IFill;
import com.baomidou.mybatisplus.generator.config.DataSourceConfig;
import com.baomidou.mybatisplus.generator.config.InjectionConfig;
import com.baomidou.mybatisplus.generator.config.OutputFile;
import com.baomidou.mybatisplus.generator.config.StrategyConfig;
import com.baomidou.mybatisplus.generator.config.builder.CustomFile;
import com.baomidou.mybatisplus.generator.config.po.TableInfo;
import com.baomidou.mybatisplus.generator.config.rules.DateType;
import com.baomidou.mybatisplus.generator.config.rules.NamingStrategy;
import com.baomidou.mybatisplus.generator.engine.FreemarkerTemplateEngine;
import com.baomidou.mybatisplus.generator.fill.Property;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import org.apache.ibatis.annotations.Mapper;

import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

/**
 * description: 代码生成
 *
 * @author zhouxinlei
 * @since 2022-03-02 18:59:08
 */
public class MybatisPlusGenerator {

    public static Map<String, String> getModuleMap() {
        Map<String, String> moduleMap = Maps.newHashMap();
        moduleMap.put("0", "application");
        moduleMap.put("1", "api");
        moduleMap.put("2", "mapping");
        moduleMap.put("3", "task");
        moduleMap.put("4", "system");
        return moduleMap;
    }

    public static void main(String[] args) {
        extractCodeGenerator("data-gateway-server", "data-gateway-server", "org.apollo.data.gateway");
    }

    private static void extractCodeGenerator(String apiModule, String serverModule, String parentPackage) {
        String projectPath = System.getProperty("user.dir");
        AtomicReference<String> moduleName = new AtomicReference<>("");
        // 代码生成器
        FastAutoGenerator.create(new DataSourceConfig
                        .Builder("jdbc:mysql://172.16.200.248:3306/apollo_data_gateway",
                        "apollo-user",
                        "123456"))
                .globalConfig((scanner, builder) -> builder
                        .outputDir(serverModule.concat("/src/main/java"))
                        .author(scanner.apply("请输入作者名称？"))
                        .enableSwagger()
                        .dateType(DateType.TIME_PACK)
                        .commentDate(DatePattern.NORM_DATE_PATTERN)).packageConfig((scanner, builder) -> {
                    String apply = scanner.apply("请输入模块序号？" +
                            "0.应用 1.接口 2.映射 3.任务 4.系统");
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
                                .pathInfo(outputFileStringMap).build();
                    } else {
                        builder.parent(parentPackage)
                                .entity("infrastructure.entity")
                                .service("domain.repository")
                                .serviceImpl("infrastructure.repository")
                                .mapper("infrastructure.mapper")
                                .xml("mapper.xml")
                                .controller("interfaces.controller")
                                .pathInfo(outputFileStringMap).build();
                    }
                })
                .strategyConfig(MybatisPlusGenerator::getStrategyConfig)
                .injectionConfig((scanner, builder) -> getInjectionConfig(parentPackage, apiModule, serverModule, moduleName.get(), builder))
                .templateEngine(getTemplateEngine())
                .templateConfig((builder) -> builder
                        .controller("/templates/ctx_controller.java")
                        .service("/templates/ctx_service.java")
                        .serviceImpl("/templates/ctx_serviceImpl.java"))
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
     * 注入配置
     *
     * @param parentPackage 父包名
     * @param builder       注入构造
     */
    private static void getInjectionConfig(String parentPackage, String apiModule, String serverModule,
                                           String moduleName,
                                           InjectionConfig.Builder builder) {

        List<CustomFile> customFileList = Lists.newArrayList();
        Map<String, CustomFile> filePathMap = Maps.newHashMap();
        String projectPath = System.getProperty("user.dir");
        String packageName = parentPackage.replaceAll("\\.", "/");
        String apiPath = projectPath.concat("/").concat(apiModule).concat("/src/main/java/").concat(packageName);
        String serverPath = projectPath.concat("/").concat(serverModule).concat("/src/main/java/").concat(packageName);

        // dto模板配置
        CustomFile.Builder dtoFileConfigBuilder = new CustomFile.Builder();
        dtoFileConfigBuilder.fileName("DTO.java");
        dtoFileConfigBuilder.packageName(parentPackage.concat(".domain.model.dto.").concat(moduleName));
        dtoFileConfigBuilder.filePath(apiPath.concat("/domain/model/dto/").concat(moduleName));
        dtoFileConfigBuilder.templatePath("/templates/ctx_dto.java.ftl");
        customFileList.add(dtoFileConfigBuilder.build());
        filePathMap.put("dtoConfig", dtoFileConfigBuilder.build());

        // saveDto模板配置
        CustomFile.Builder saveDtoConfigBuilder = new CustomFile.Builder();
        saveDtoConfigBuilder.fileName("SaveDTO.java");
        saveDtoConfigBuilder.packageName(parentPackage.concat(".domain.model.dto.").concat(moduleName));
        saveDtoConfigBuilder.filePath(apiPath.concat("/domain/model/dto/").concat(moduleName));
        saveDtoConfigBuilder.templatePath("/templates/ctx_save_dto.java.ftl");
        customFileList.add(saveDtoConfigBuilder.build());
        filePathMap.put("saveDtoFileConfig", saveDtoConfigBuilder.build());
        // updateDto模板配置
        CustomFile.Builder updateDtoConfigBuilder = new CustomFile.Builder();
        updateDtoConfigBuilder.fileName("UpdateDTO.java");
        updateDtoConfigBuilder.packageName(parentPackage.concat(".domain.model.dto.").concat(moduleName));
        updateDtoConfigBuilder.filePath(apiPath.concat("/domain/model/dto/").concat(moduleName));
        updateDtoConfigBuilder.templatePath("/templates/ctx_update_dto.java.ftl");
        customFileList.add(updateDtoConfigBuilder.build());
        filePathMap.put("updateDtoFileConfig", saveDtoConfigBuilder.build());
        // VO模板配置
        CustomFile.Builder voFileConfigBuilder = new CustomFile.Builder();
        voFileConfigBuilder.fileName("VO.java");
        voFileConfigBuilder.packageName(parentPackage.concat(".domain.model.vo.").concat(moduleName));
        voFileConfigBuilder.filePath(apiPath.concat("/domain/model/vo/").concat(moduleName));
        voFileConfigBuilder.templatePath("/templates/ctx_vo.java.ftl");
        customFileList.add(voFileConfigBuilder.build());
        filePathMap.put("voConfig", voFileConfigBuilder.build());
        // convert模板配置
        CustomFile.Builder convertFileConfigBuilder = new CustomFile.Builder();
        convertFileConfigBuilder.fileName("Convert.java");
        convertFileConfigBuilder.packageName(parentPackage.concat(".domain.convert.").concat(moduleName));
        convertFileConfigBuilder.filePath(serverPath.concat("/domain/convert/").concat(moduleName));
        convertFileConfigBuilder.templatePath("/templates/ctx_convert.java.ftl");
        customFileList.add(convertFileConfigBuilder.build());
        filePathMap.put("convertConfig", convertFileConfigBuilder.build());

        // insideService模板配置
        CustomFile.Builder insideServiceConfigBuilder = new CustomFile.Builder();
        insideServiceConfigBuilder.fileName("Service.java");
        insideServiceConfigBuilder.packageName(parentPackage.concat(".application.service.").concat(moduleName));
        insideServiceConfigBuilder.filePath(serverPath.concat("/application/service/").concat(moduleName));
        insideServiceConfigBuilder.templatePath("/templates/ctx_inside_service.java.ftl");
        customFileList.add(insideServiceConfigBuilder.build());
        filePathMap.put("insideServiceConfig", insideServiceConfigBuilder.build());

        // insideServiceImpl模板配置
        CustomFile.Builder insideServiceImplConfigBuilder = new CustomFile.Builder();
        insideServiceImplConfigBuilder.fileName("ServiceImpl.java");
        insideServiceImplConfigBuilder.packageName(parentPackage.concat(".domain.service.").concat(moduleName));
        insideServiceImplConfigBuilder.filePath(serverPath.concat("/domain/service/").concat(moduleName));
        insideServiceImplConfigBuilder.templatePath("/templates/ctx_inside_serviceImpl.java.ftl");
        customFileList.add(insideServiceImplConfigBuilder.build());
        filePathMap.put("insideServiceImplConfig", insideServiceImplConfigBuilder.build());

        System.err.println("filePathMap: "+ JSONObject.toJSONString(filePathMap,true));
        InjectionConfig injectionConfig = builder.beforeOutputFile((tableInfo, objectMap) ->
                        objectMap.put("customFileConfig", filePathMap))
                .customFile(customFileList)
                .build();
        System.out.println(injectionConfig);
    }

    /**
     * 策略配置
     *
     * @param scanner 输入
     * @param builder 策略构造
     */
    private static void getStrategyConfig(Function<String, String> scanner, StrategyConfig.Builder builder) {
        List<IFill> propertyList = Lists.newArrayList();
        Property tenantIdProperty = new Property("tenantId", FieldFill.INSERT);
        propertyList.add(tenantIdProperty);
        Property createDateTimeProperty = new Property("createdAt", FieldFill.INSERT);
        propertyList.add(createDateTimeProperty);
        Property createNameProperty = new Property("createdBy", FieldFill.INSERT);
        propertyList.add(createNameProperty);
        Property modifyDateTimeProperty = new Property("updateTime", FieldFill.INSERT_UPDATE);
        propertyList.add(modifyDateTimeProperty);
        Property modifyNameProperty = new Property("updateUser", FieldFill.INSERT_UPDATE);
        propertyList.add(modifyNameProperty);
        builder.addInclude(getTables(scanner.apply("请输入表名，多个英文逗号分隔？所有输入 all")))
                .addTablePrefix("sys_")
                .entityBuilder()
                .enableFileOverride()
                .idType(IdType.ASSIGN_ID)
                .enableLombok()
                .enableChainModel()
                .enableTableFieldAnnotation()
                .logicDeleteColumnName("is_delete")
                .logicDeletePropertyName("isDelete")
                .addTableFills(propertyList)
                .naming(NamingStrategy.underline_to_camel)
                .columnNaming(NamingStrategy.underline_to_camel)
                .idType(IdType.ASSIGN_ID)
                .mapperBuilder()
                .mapperAnnotation(Mapper.class)
                .enableFileOverride()
                .serviceBuilder()
                .enableFileOverride()
                .formatServiceFileName("%sRepository")
                .formatServiceImplFileName("%sRepositoryImpl")
                .build()
                .controllerBuilder()
                .enableRestStyle()
                .enableHyphenStyle()
                .enableFileOverride()
                .build();
    }

    protected static List<String> getTables(String tables) {
        return "all".equals(tables) ? Collections.emptyList() : Arrays.asList(tables.split(","));
    }
}
