# API Management · API 管理与调用关系扫描平台

一个面向安全研发和接口治理场景的 API 管理平台。  
通过对 Java 后端 Jar 包进行静态分析，自动抽取 Spring MVC 接口的 URL、HTTP 方法、参数类型和参数名，并持久化到 MySQL 和 Neo4j，配套 Vue 前端页面用于检索、打标和导出报表。

适用于以下场景：

- 安全测试前的接口资产盘点
- 存量系统 API 梳理、参数审计
- 基于 Neo4j 的调用链/依赖关系分析

---

## 功能特性

- 系统 / 子系统管理：按系统、子系统维度组织 API 资产
- Jar 包上传与解析：上传业务 Jar 包，自动扫描控制器方法
- 参数识别增强：
  - 读取方法参数类型 + 参数名（尽量还原源码形态）
  - 过滤合成 / bridge 方法，优先选真实业务方法
- API 列表与过滤：
  - 支持按系统、子系统查看接口
  - 支持按 URL、类名、方法名、参数名、标签等进行组合筛选
- 参数结构化展示：
  - 前端表格展示参数序号、参数名、参数类型
- 标签管理：
  - 支持接口自定义标签维护
  - 支持快速添加新标签并保存
- CSV 导出：
  - 一键导出当前筛选条件下的 API 列表（含参数、标签等信息）
- Neo4j 集成（可选）：
  - 将接口及调用关系同步到 Neo4j
  - 便于进行图查询、调用链分析

---

## 技术栈

- 后端
  - Java 17
  - Spring Boot 3 (Web, Validation, JPA)
  - MySQL 8
  - Neo4j Java Driver
  - MapStruct
  - ASM（字节码解析，提取方法签名和参数信息）
- 前端
  - Vue 3 + TypeScript
  - Vite
  - Pinia
  - Vue Router 4
  - Element Plus UI 组件库

---

## 环境要求

- JDK 17+
- Maven 3.8+
- Node.js 18+（自带 npm/yarn）
- MySQL 8（或兼容版本）
- Neo4j 5（可选，用于图查询功能）

---

## 快速开始

### 1. 克隆项目

```bash
git clone https://github.com/your-account/your-repo.git
cd your-repo
```

### 2. 初始化数据库与配置

1. 创建 MySQL 数据库：

   ```sql
   CREATE DATABASE api_management CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```

2. 修改后端配置文件：

   进入 `backend/src/main/resources/`，根据环境调整 `application.yml` 或 `application-dev.yml`：

   ```yaml
   spring:
     datasource:
       url: jdbc:mysql://localhost:3306/api_management?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai
       username: yourusername
       password: yourpassword

   app:
     neo4j:
       uri: bolt://localhost:7687
       username: neo4j
       password: password
   ```

   - 将 `yourusername` / `yourpassword` 替换为实际 MySQL 账号
   - Neo4j 若暂不使用，可先保持默认或留空，本项目主要功能仍可使用

> 提示：`application-dev.yml` 默认端口为 `8082`，`application.yml` 默认端口为 `8080`，可根据需要选择 profile 启动。

### 3. 启动后端服务

```bash
cd backend
mvn spring-boot:run
```

- 默认会启动在 `http://localhost:8080`（或 dev 配置的端口）
- 首次启动会自动建表（JPA `ddl-auto: update`）

### 4. 启动前端

```bash
cd frontend
npm install
npm run dev
```

- 启动后访问：`http://localhost:5173`
- 前端会通过 `/api/**` 访问后端接口（可根据部署情况配置代理）

---

## 使用说明

以下是一个典型的使用流程，涵盖从系统配置到 API 导出：

### 1. 创建系统

- 进入“系统管理”页面
- 点击“新建系统”
- 填写信息：
  - 系统名称（必填）
  - 基础 URL（如 `https://example.com`）
  - 版本号
  - 描述信息（可选）
- 保存后会在列表中看到该系统

### 2. 创建子系统

- 在系统详情或系统列表中，找到目标系统
- 进入“子系统管理”
- 点击“新建子系统”，填写：
  - 子系统名称
  - 版本
  - 描述
  - class 前缀（用于过滤 Jar 中属于该子系统的类，可选，例如 `com.example.xxx`）
- 保存后，该子系统即可以上传 Jar 进行解析

### 3. 上传 Jar 包

- 在子系统列表中，找到目标子系统
- 点击“上传 Jar”按钮
- 选择你要分析的业务 Jar 包
  - 支持较大文件，上传限制可在 `application.yml` 中通过 `spring.servlet.multipart` 调整
- 上传完成后，后台会自动：
  - 解读 Jar 包
  - 使用 ASM 扫描字节码中的控制器类和方法
  - 提取 URL、HTTP 方法、参数类型和参数名等信息
  - 将数据写入数据库

### 4. 配置 Neo4j（可选）

如果你需要在 Neo4j 中进行调用关系分析：

- 在前端中进入 Neo4j 配置页面（或相关功能入口）
- 填写：
  - Neo4j URI（如 `bolt://localhost:7687`）
  - 用户名
  - 密码
- 保存配置后，在对应的按钮/菜单中触发“同步到 Neo4j”：
  - 后端会通过 Neo4j 相关服务将接口节点写入图数据库
  - 后续可在 Neo4j Browser 或其他工具中通过 Cypher 查询调用链

### 5. 同步 / 扫描 API

在子系统的操作栏中，触发“同步 API”或“扫描接口”（以实际按钮名称为准）：

- 后端会读取该子系统绑定的 Jar 文件
- 使用 ASM 解析每个 Controller 的方法签名：
  - 提取类名、方法名
  - 提取 URL 映射、HTTP 方法
  - 提取参数类型和参数名（尽可能还原源码名称）
- 过滤合成 / bridge 方法，并优先选择参数更丰富的真实业务方法

### 6. 查看 API 列表

- 打开“API 列表”页面
- 通过顶部的系统、子系统选择框筛选数据
- 每行展示诸如：
  - 类名 / 控制器名
  - 方法名
  - URL 路径
  - HTTP 方法
  - 标签等
- 展开某条记录或在参数列中，可以看到参数列表表格，例如：

  | #  | 参数名 | 参数类型                                     |
  |----|--------|----------------------------------------------|
  | 1  | menu   | com.ruoyi.common.core.domain.entity.SysMenu |

### 7. 条件查询与过滤

在列表上方，你可以使用多种条件组合查询：

- 按 URL 关键字过滤
- 按类名、方法名过滤
- 按参数名过滤：
  - 输入参数名关键字（比如 `menu`），筛选入参中包含该名称的接口
- 按标签过滤：
  - 只查看打上某些标签的接口

前端会将条件组合成查询参数，后端通过分页接口返回匹配结果。

### 8. 管理标签

在 API 列表中，通常可以看到每条接口的标签列：

- 直接编辑标签文本框，可添加、修改、删除标签，以分隔符进行维护（视实际实现为准）
- 自定义标签输入框中：
  - 输入新标签内容
  - 点击 `+` 按钮，或点击保存时系统会自动将当前输入追加到标签串中
- 保存后，后端会将更新后的标签落库，前端同步展示最新标签

标签常见用法包括：

- 标记“敏感参数”
- 标记“需要重点安全评估”的接口
- 按团队、业务线、模块进行归类

### 9. 导出 CSV 报表

当你进行了一轮筛选并得到目标接口集后：

- 点击“导出 CSV”按钮
- 系统会根据当前筛选条件导出接口列表，内容通常包含：
  - 系统/子系统信息
  - 类名、方法名、URL、HTTP 方法
  - 参数名和参数类型
  - 标签等
- 导出的 CSV 可用于后续安全测试、文档整理或汇报材料

### 10. 图查询与调用关系分析（Neo4j）

如果已启用 Neo4j 同步：

- 在 Neo4j 中，你可以使用 Cypher 进行调用链查询，例如：
  - 查找某个敏感接口上游/下游的调用方
  - 按标签筛选图中的关键节点
- 本项目中的 Neo4j 封装主要位于 `backend/src/main/java/com/example/apimgmt/neo4j/` 目录

---

## 项目结构

```text
backend/                      # Spring Boot 后端
  pom.xml                     # Maven 构建配置
  src/main/java/com/example/apimgmt
    ApiManagementApplication.java  # 启动类
    controller/               # REST 控制器
    service/                  # 业务逻辑（Jar 扫描、同步、Neo4j 等）
    analyzer/                 # 使用 ASM 的参数解析和 Jar 扫描
    neo4j/                    # Neo4j 客户端封装
    dto/                      # 接口请求/响应 DTO
    entity/                   # JPA 实体
    repository/               # 数据访问层
  src/main/resources/
    application.yml           # 默认配置
    application-dev.yml       # 开发环境配置

frontend/                     # Vue 3 + Vite 前端
  package.json                # 前端依赖与脚本
  vite.config.ts              # Vite 配置
  src/
    main.ts                   # 应用入口
    App.vue                   # 根组件
    router/                   # 路由定义
    views/                    # 页面组件（系统/子系统/API 列表等）
    stores/                   # Pinia 状态管理
    api/                      # 调用后端的封装
```

---

## 注意事项与建议

- 参数名获取质量与 Jar 的编译参数有关：
  - 建议业务 Jar 在编译时开启 `-parameters` 或保留调试信息，以提高参数名还原的准确度
  - 若字节码中缺失方法参数名信息，项目会尽量通过本地变量表进行恢复，否则可能出现 `arg0` 这类占位名
- 数据库和 Neo4j 的账号、密码仅用于本地开发示例，实际部署时请务必：
  - 修改为安全的生产配置
  - 使用独立的只读账号（若有需要）
- 若要对外开源，请根据实际情况补充：
  - License（如 MIT、Apache-2.0 等）
  - 贡献方式、代码规范等

---

## License

根据实际使用场景自行选择并在仓库中补充 LICENSE 文件。

