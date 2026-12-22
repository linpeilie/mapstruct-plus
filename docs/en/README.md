---
home: true
modules:
  - BannerBrand
  - Features
  - MdContent
  - Footer
bannerBrand:
  bgImage: '/bg.svg'
  title: MapStructPlus
  description: Probably the simplest and most powerful Java Bean transformation tool
  tagline: MapStructPlus is an enhancement tool of MapStruct. On the basis of MapStruct, it realizes the function of automatically generating Mapper interface, and strengthens some functions, making Java type conversion more convenient and elegant.
  buttons:
    - { text: Quick Start, link: '/en/introduction/quick-start.html' }
    - { text: 'FAQ', link: '/en/guide/faq.html', type: 'plain' }
  socialLinks:
    - { icon: 'LogoGithub', link: 'https://github.com/vuepress-reco/vuepress-theme-reco' }
isShowTitleInHome: true
actionText: About
actionLink: /views/other/about
features:
  - title: Quick
    icon: launch
    details:  The conversion between Java classes requires only additional annotation, reducing the tedious and error-prone development task

  - title: Efficiency
    icon: light
    details: Based on the annotation processors, all of the generation is done at compile time

  - title: Conversion
    icon: change
    details: Property conversions are based on getter/setter methods in the class

  - title: Compatibility
    icon: any
    details: Support JDK8~17、SpringBoot2~4

  - title: Multi-class conversion
    icon: structure
    details: Support for a single class to configure multiple type conversions

  - title: Conversion between Map and Object
    icon: type
    details: More powerful map-to-object functionality
fotter:
  startYear: 2023
---

## Other Open Source Project

- **EasyRelation**：[GitHub](https://github.com/linpeilie/easy-relation) | [Gitee](https://gitee.com/easii/easy-relation) | [Document](https://easy-relation.easii.cn)

## Latest Version

- maven

```xml
<dependency>
    <groupId>io.github.linpeilie</groupId>
    <artifactId>mapstruct-plus-spring-boot-starter</artifactId>
    <version>1.5.6</version>
</dependency>
```

- gradle

```groovy
implementation group: 'io.github.linpeilie', name: 'mapstruct-plus-spring-boot-starter', version: '1.5.6'
```

Spring Boot 4 (JDK 17 or newer) uses `mapstruct-plus-spring-boot4-starter` at the same version. Do not combine it with the starter above. See [Install](/en/introduction/install.html).

## Change Log

### 1.5.6

- The release workflow now builds with JDK 17 and publishes `mapstruct-plus-spring-boot4-starter` to Maven Central with the release;

### 1.5.5

- fix [#182](https://github.com/linpeilie/mapstruct-plus/issues/182) : Fixed duplicate target-property mappings when `@AutoMapping` is used on record components whose names start with `set`, `is`, or `get`. Record accessors now keep the component name instead of stripping JavaBean prefixes, so MapStruct compilation succeeds;

### 1.5.4

- [pr181](https://github.com/linpeilie/mapstruct-plus/pull/181) : Added `mapstruct-plus-spring-boot4-starter` for Spring Boot 4 on JDK 17 or newer. The existing `mapstruct-plus-spring-boot-starter` remains for Boot 2 and Boot 3; do not use both starters together. Shared Spring integration now lives in `mapstruct-plus-spring`;
- [pr179](https://github.com/linpeilie/mapstruct-plus/pull/179) : Fixed collator output being resolved from a project-relative name under Eclipse JDT (VS Code, Eclipse, and similar compilers). The processor now locates the real output file from its URI, so the `module-mappers` manifest is written to the actual class output and converters can be registered at startup;

### 1.5.3

- [pr178](https://github.com/linpeilie/mapstruct-plus/pull/178) : **Breaking Change**: Reworked how converters are registered in Spring environments — registration no longer relies on the application's component scanning (`@ComponentScan`); converters are recorded automatically at compile time and registered by the framework at startup, so whether mapper packages are covered by component scanning no longer matters;
  - Upgrade notes: **all modules using mapstruct-plus must be upgraded to 1.5.3 and rebuilt together** — converters compiled with older versions will no longer be registered;
  - Using `@ConditionalOnBean(XxxMapper.class)` in configuration classes to check for a converter no longer works; use `@ConditionalOnClass` or similar conditions instead;
  - Shade-style merged packaging and plain Spring applications without Spring Boot require a small amount of extra configuration — see the [Library / Starter Integration Guide](/guide/library-integration.md);
- Libraries / starters built on mapstruct-plus now work out of the box: their built-in converters register correctly in any consuming application, completely eliminating the runtime "cannot find converter" failures caused by scan coverage;
- Nested (inner) classes are now supported as mapping targets;
- Faster startup when used in plain Java mode (non-Spring), and fixed an issue where some converters could not be found after the application was packaged as a Spring Boot fat jar;
- Improved robustness: abnormal registration entries of individual converters are skipped with a warning instead of breaking application startup;

### 1.5.2

- Refactored `MapObjectConvert` static utility class into `MapObjectConverter` interface + `HutoolMapObjectConverter` default implementation, making the type converter customizable;
- Added `use` property to `@AutoMapMapper` for class-level converter override;
- Added `mapObjectConverter` property to `@MapperConfig` for global converter configuration;
- Added compiler argument `-Amapstruct.plus.mapObjectConverter` as an equivalent option;
- **Breaking Change**: Removed `MapObjectConvert` class. Migration: `MapObjectConverter.getInstance(HutoolMapObjectConverter.class).objToString(value)`.

### 1.5.1

- fix [#172](https://github.com/linpeilie/mapstruct-plus/issues/172) : Fixed MapStruct compilation failures caused by duplicate target-property mappings when `@AutoMapping` or `@ReverseAutoMapping` is configured on records.

### 1.5.0

- Upgrade MapStruct version to 1.6.3
    - Upgrade Notice: MapStruct 1.6 introduced breaking changes. Upgrading may cause compatibility issues. Refer to the MapStruct [Release Notes for details.] (https://github.com/mapstruct/mapstruct/releases)
      > In MapStruct 1.6, support for presence checks on source parameters was added. This means that even if you want to map a source parameter directly to a target property, you must now define the presence check method using the new `@SourceParameterCondition` annotation or `@Condition(appliesTo = ConditionStrategy.SOURCE_PARAMETERS)`.
- Converter now supports the Consumer functional interface
- [pr133](https://github.com/linpeilie/mapstruct-plus/pull/133) : AutoMapper, AutoMapping, and ReverseAutoMapping now support repeated configurations.
- [pr141](https://github.com/linpeilie/mapstruct-plus/pull/141) : Added the uses property to MapperConfig for configuring globally shared custom converter classes.

### 1.4.8

- Fixed the issue where the generated conversion implementation class conflicted when using the default `Eclipse jdt.core` environment in Vscode;
- Repackaged `javapoet` to prevent conflicts with other projects.
- Upgraded spring-boot-autoconfigure version from 2.7.9 to 2.7.18. 

### 1.4.6

- Modify the `SpringContextUtils` class name to prevent conflicts with other project class names;
- fix [#108](https://github.com/linpeilie/mapstruct-plus/issues/108) :  SpringContextUtils#getBeanFactory method changes to static;
- [PR](https://github.com/linpeilie/mapstruct-plus/pull/114) : increase annotation batch `AutoMapping`、`AutoMappings`、`ReverseAutoMapping`、`ReverseAutoMappings` features.

……

## Code Warehouse

- [Github](https://github.com/linpeilie/mapstruct-plus)
- [Gitee](https://gitee.com/linpeilie/mapstruct-plus)

## Participate and contribute

- Contribution Code: You are welcome to submit an issue or pull requests
- Maintain Documents: Docs directory under the project directory, welcome to participate in the translation and revision

## Links

- [RuoYi-Vue-Plus](https://gitee.com/JavaLionLi/RuoYi-Vue-Plus/wikis/pages)
- [RuoYi-Cloud-Plus](https://gitee.com/JavaLionLi/RuoYi-Cloud-Plus/wikis/pages)
