# 剧本杀预约场次管理系统 (JavaEE8)

> JavaEE 课程期末大作业 —— 基于 Servlet + JSP + JDBC 的剧本杀预约与场次管理系统。

![系统首页](docs/screenshot_home.png)

## 一句话速览（先看这里）

- **model/**（5 类）：实体与展示辅助方法，`getRemaining()` 算余位、`getStatusText()` 转中文
- **dao/**（6 类）：手写 JDBC，SQL、事务、行锁，`BookingDao.create()` 里 `FOR UPDATE` 防超卖
- **servlet/**（16 个）：控制器，校验参数、编排流程、forward 或 302
- **filter/**（3 个）：`EncodingFilter` 全站 UTF-8、`AuthFilter` 登录、`AdminFilter` 管理员
- **util/**（3 类）：`DBUtil` 连接、`Passwords` SHA-256 与预约码、`WebUtil` 取参与跳转
- **WEB-INF/views/**（21 个 JSP）：视图，放 `WEB-INF` 下不可直接访问
- **sql/schema.sql**：5 表 + 6 外键 + 10 个唯一/普通索引 + 种子数据
- **build.ps1**：一条命令编译并打出 `dist/jubensha.war`

## 技术栈

| 项 | 版本 | 说明 |
|---|---|---|
| JavaEE | 8（`javax.*`） | **不用 `jakarta.*`** |
| Tomcat | 9.0.x | **不用 10/11**，10 起包名改为 `jakarta.*` |
| JDK | 11 / 8+ | 编译用 `javac --release 8`，保证低版本可跑 |
| MySQL | 8.0 | InnoDB，事务与行锁是防超卖的基础 |
| 构建 | PowerShell + `javac` | `build.ps1` 负责：清空 `build/`→ 编译 33 个 Java 文件 → 复制 JSP/CSS/依赖 → `jar` 打出 `dist/jubensha.war`；适合无 Maven 的教学环境，一条命令可复现 |
| 依赖 | `lib/` 自包含 | Servlet API / JSTL / MySQL 驱动随仓库提供，离线可编译 |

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

### 关键配置文件

- **`src/main/resources/db.properties`**：数据库连接四要素。`jdbc.url` 默认
  `jdbc:mysql://127.0.0.1:3306/jubensha?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true`，
  `jdbc.username` / `jdbc.password` 为应用账号（默认 `jubensha / jubensha123`）。
  `DBUtil` 支持用 JVM 参数 `-Djubensha.config=/绝对路径/external.properties` 覆盖，便于同一 WAR 部署到不同环境而无需重新打包。
- **`src/main/webapp/WEB-INF/web.xml`**：Servlet 4.0 描述文件。配置 `welcome-file` 为 `home`、
  Session 超时 60 分钟、`<error-page>` 把 404 指向 `404.jsp`、500 指向 `500.jsp`；
  其余 Servlet / Filter 均用 `@WebServlet`、`@WebFilter` 注解注册，`web.xml` 只保留容器级配置。

### 模块职责

| 目录 / 文件 | 一句话职责 |
|---|---|
| `model/` | 实体与展示辅助方法 |
| `dao/` | SQL、映射、事务与行锁 |
| `servlet/` | 控制器：校验、编排、转发 |
| `filter/` | 编码、登录、角色拦截 |
| `util/` | 连接、摘要、参数工具 |
| `WEB-INF/views/` | JSP 视图（不可直接访问） |
| `assets/css/` | 全站样式 |
| `sql/schema.sql` | 建表 + 约束 + 种子数据 |
| `build.ps1` | 编译并打包 WAR |
| `lib/` | Servlet API、JSTL、MySQL 驱动 |
| `reports/` | 实验一～实验八报告 |

**各模块功能说明**

- **`model/`**：只放实体字段与展示用辅助方法（余位计算 `getRemaining()`、状态中文 `getStatusText()`、时间格式化），不依赖任何框架，方便 JSP 直接用 EL 取值。核心类：`User`、`Script`、`GameSession`、`Booking`、`Review`。
- **`dao/`**：手写 JDBC，负责拼 `PreparedStatement`、映射 `ResultSet`、以及事务与行锁的起止边界；业务判断一律不放这里。核心类：`UserDao`、`ScriptDao`、`SessionDao`、`BookingDao`、`ReviewDao`、`StatsDao`。
- **`servlet/`**：接收请求、校验参数、调用 DAO、把结果放进 request/session，最后 forward 到 JSP 或 redirect 回列表页（PRG）。共 16 个：前台 11 个（`Home`、`ScriptList`、`ScriptDetail`、`SessionList`、`Booking`、`MyBooking`、`MyBookingAction`、`Review`、`Login`、`Register`、`Logout`）+ 后台 5 个（`AdminHome`、`AdminScript`、`AdminSession`、`AdminBooking`、`AdminReview`）。
- **`filter/`**：横切逻辑集中处。`EncodingFilter` 统一 UTF-8；`AuthFilter` 拦 `/my/*`、`/booking`、`/review` 做登录校验并记住回跳地址；`AdminFilter` 拦 `/admin/*` 做管理员鉴权。
- **`util/`**：`DBUtil` 读 `db.properties` 管理连接；`Passwords` 做 SHA-256 与预约码生成；`WebUtil` 封装取参、转数字、forward、flash、登录跳转。
- **`WEB-INF/views/`**：21 个 JSP，放在 `WEB-INF` 下无法被浏览器直接请求，只能由 Servlet forward；统一由 `common/header.jsp`、`common/footer.jsp` 提供导航与页脚。
- **`assets/css/style.css`**：单文件样式，深紫 + 金色主题，含卡片、场次条、表格、表单、状态徽章、flash 提示等组件。
- **`sql/schema.sql`**：`DROP/CREATE DATABASE` + 5 张表 + 6 个外键 + 10 个索引/唯一约束（含 `uk_reviews_user_script` 防刷分）+ 种子数据，可直接在 MySQL 8 执行。
- **`build.ps1`**：清理 → `javac --release 8 -encoding UTF-8` 编译 → 复制 JSP/CSS/依赖 → `jar` 打包为 `dist/jubensha.war`。
- **`lib/`**：把 Servlet API、JSTL、MySQL 驱动随仓库提供，保证离线可编译、可部署。
- **`reports/`**：课程实验一至实验八的 docx 报告。

## 构建

前置条件：本机安装 **JDK 8+**，且 `java` / `javac` 在 PATH 中（验证：`java -version`）。

在仓库根目录（`jubensha/`）执行：

```powershell
# 1) 允许本次会话执行脚本
Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass

# 2) 执行构建脚本
.\build.ps1

# 3) 产物
#    dist\jubensha.war
```

若 PowerShell 提示无法加载脚本，改用完整写法：

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\build.ps1
```

构建脚本会依次完成：清理 `build\` → 编译 33 个 Java 源文件（`--release 8 -encoding UTF-8`，
仅以 `lib\javax.servlet-api-4.0.1.jar` 为 classpath）→ 复制 JSP 与静态资源 → 复制依赖 jar 到
`WEB-INF\lib` → 用 `jar` 打包为 `dist\jubensha.war`。无需 Maven / Gradle / 联网下载。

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
# 1) 构建（仓库根目录执行）
powershell -NoProfile -ExecutionPolicy Bypass -File .\build.ps1

# 2) 复制 WAR 到 Tomcat 的 webapps 目录（路径按自己的安装位置修改）
copy dist\jubensha.war "C:\apache-tomcat-9.0.89\webapps\"

# 3) 启动 Tomcat（Windows）
C:\apache-tomcat-9.0.89\bin\startup.bat

#    或 Linux
#    /opt/tomcat9/bin/startup.sh

# 4) 浏览器访问
#    http://localhost:8080/jubensha/
```

Tomcat 会自动解压并部署；日志中出现 `Deployment of web application archive ... jubensha.war has finished`
即为成功。停止服务用 `shutdown.bat`（Linux 为 `shutdown.sh`）。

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

## 界面截图

| 首页 | 剧本库 |
|---|---|
| ![首页](docs/screenshots/home.png) | ![剧本库](docs/screenshots/scripts.png) |

| 剧本详情 | 场次预约 |
|---|---|
| ![剧本详情](docs/screenshots/script_detail.png) | ![场次](docs/screenshots/sessions.png) |

| 预约下单 | 我的预约（支付 / 取消） |
|---|---|
| ![预约表单](docs/screenshots/booking_form.jpg) | ![我的预约](docs/screenshots/my_bookings.jpg) |

| 后台经营看板 | 后台预约管理 |
|---|---|
| ![后台看板](docs/screenshots/admin_dashboard.jpg) | ![后台预约](docs/screenshots/admin_bookings.jpg) |

## 项目文档

| 文档 | 说明 |
|---|---|
| [需求文档](docs/需求文档.md) | 角色、功能需求（F-01～F-26）、非功能需求、业务流程与 12 条验收用例 |
| [架构与数据库设计](docs/架构与数据库设计.md) | MVC 分层与组件职责、Servlet/DAO 清单、ER 关系、5 张表结构、并发占座与状态机实现 |
| [AI_LOG](AI_LOG.md) | AI 协作开发记录：关键 Prompt、人工修正、12 条真实踩坑与解决、结论 |
| [演示脚本](docs/demo_script.md) | 中期/期末演示流程（玩家下单→支付→结算→评价→后台），含常见提问速答 |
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
