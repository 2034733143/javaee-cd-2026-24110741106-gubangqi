# 剧本杀预约场次管理系统 (JavaEE8)

> JavaEE 课程期末大作业 —— 基于 Servlet + JSP + JDBC 的剧本杀预约与场次管理系统。

![系统首页](docs/screenshot_home.png)

## 技术栈

| 项 | 版本 |
|---|---|
| JavaEE | 8（`javax.*`，**不用 `jakarta.*`**） |
| Tomcat | 9.0.x（**不用 10/11**） |
| JDK | 11 / 8+ |
| MySQL | 8.0 |
| 构建 | PowerShell + `javac`（自包含，无需 Maven/Gradle） |

## 默认账号

| 角色 | 用户名 | 密码 |
|---|---|---|
| 管理员 | `admin` | `admin123` |
| 普通用户 | `xiaoming` | `123456` |
| 普通用户 | `tingting` | `123456` |

## 目录结构

```
jubensha/
├── build.ps1                          一键构建脚本（自包含）
├── lib/                               依赖 jar（仓库内自包含）
│   ├── javax.servlet-api-4.0.1.jar    Servlet 4.0（javax.*）
│   ├── jstl-1.2.jar                   JSP 标签库
│   └── mysql-connector-j-8.4.0.jar    MySQL JDBC 驱动
├── reports/                           8 份实验报告（docx）
├── sql/schema.sql                     建库建表 + 种子数据
├── src/
│   ├── main/java                      Java 源码（33 个文件）
│   │   └── com/jubensha/
│   │       ├── dao/                   数据访问层
│   │       ├── filter/                过滤器（登录 / 权限 / 编码）
│   │       ├── model/                 实体类
│   │       ├── servlet/               Servlet 控制器
│   │       └── util/                  工具类
│   ├── main/resources/db.properties   数据库连接配置
│   └── main/webapp                    Web 页面（JSP）
└── .gitignore
```

## 构建

前置条件：本机有 **JDK 8+**（`java` / `javac` 可用）。

```powershell
powershell -ExecutionPolicy Bypass -File .\build.ps1
# 输出: dist\jubensha.war (2.8 MB)
```

## 部署（3 步）

### 第 1 步：初始化数据库

启动 MySQL 8.0，执行：

```bash
mysql -u root -p < sql/schema.sql
```

如果 MySQL 密码不是空，输入自己的 root 密码。脚本会：
- 创建 `jubensha` 数据库（utf8mb4）
- 创建 5 张表：`users` / `scripts` / `game_sessions` / `bookings` / `reviews`
- 插入种子数据：8 个剧本、12 个场次、7 条预约、4 条评价、3 个用户

### 第 2 步：改数据库连接（可选）

打开 `src/main/resources/db.properties`：

```properties
jdbc.driver=com.mysql.cj.jdbc.Driver
jdbc.url=jdbc:mysql://127.0.0.1:3306/jubensha?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
jdbc.username=jubensha
jdbc.password=jubensha123
```

如果你的 MySQL 里没有 `jubensha` 用户，可以：
- 直接改成 `root` 和 root 密码，然后重新 `build.ps1`
- 或者执行 `sql/schema.sql` 顶部注释里的 `CREATE USER` 语句（已注释好）

### 第 3 步：部署到 Tomcat 9

```bash
# 构建
powershell -File .\build.ps1

# 复制 WAR 到 Tomcat webapps
copy dist\jubensha.war "C:\apache-tomcat-9.0.89\webapps\"

# 启动 Tomcat
# 访问
http://localhost:8080/jubensha/
```

用管理员账号 `admin / admin123` 登录后可以进入后台管理。

## 功能

- **用户系统** — 注册 / 登录 / 会话管理（`AuthFilter` 过滤器）
- **剧本浏览** — 分类检索、详情页、封面色块
- **场次管理** — 查看排期、预约 / 取消、容量状态
- **评价系统** — 预约完成后可评价打分
- **管理员后台** — 剧本 CRUD、场次排期、预约管理、评价审核

## 技术亮点

- 三层架构：`servlet`（控制器） → `dao`（数据访问） → `model`（实体）
- 3 个 Filter：`EncodingFilter`（UTF-8）、`AuthFilter`（登录校验）、`AdminFilter`（管理员权限）
- 密码 SHA-256 摘要存储（`Passwords.sha256`）
- 自包含构建：`build.ps1` 无需外部 Tomcat 或 Maven/Gradle
- 纯 JavaEE8：全部 `javax.servlet.*`，零 `jakarta.*` 污染

## 项目文档

| 文档 | 说明 |
|---|---|
| [需求文档](docs/需求文档.md) | 角色、功能需求（F-01～F-26）、非功能需求、业务流程与 12 条验收用例 |
| [架构与数据库设计](docs/架构与数据库设计.md) | MVC 分层与组件职责、Servlet/DAO 清单、ER 关系、5 张表结构、并发占座与状态机实现 |
| [AI_LOG](AI_LOG.md) | AI 协作开发记录：关键 Prompt、人工修正、12 条真实踩坑与解决、结论 |
| [reports](reports/) | 实验一～实验八 课程实验报告（docx） |

## 数据库设计摘要

| 表 | 说明 | 关键约束 |
|---|---|---|
| `users` | 用户 | `username` 唯一；`role` = USER / ADMIN |
| `scripts` | 剧本 | `status` = 1 上架 / 0 下架 |
| `game_sessions` | 场次 | `capacity` 总座位、`booked` 已订座位；`idx_start` 支撑按日期查询 |
| `bookings` | 预约 | `code` 唯一；`status` = PENDING / CONFIRMED / FINISHED / CANCELED |
| `reviews` | 评价 | `booking_id` 唯一（一单一评）；`visible` 控制展示 |

并发下单在事务内对场次行 `SELECT ... FOR UPDATE`，校验余位后再累加 `booked`，保证不超卖。
