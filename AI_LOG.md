# AI_LOG —— AI 协作开发记录

- 课程：JAVA EE 课程设计　学号：24110741106　姓名：谷邦奇
- 使用工具：TRAE（AI 编程助手，负责需求澄清、代码生成、构建部署与排错）
- 记录原则：只记录真实发生的交互与修改，包括 AI 出错后被人工纠正的部分

## 0. 数据摘要（先看数字）

| 指标 | 数值 |
| --- | --- |
| 代码总量 | **4569 行**（Java 2395 行 / JSP 1290 行 / CSS 758 行 / SQL 126 行） |
| 文件数 | Java 33 个、JSP 21 个、SQL 1 个、构建脚本 1 个 |
| AI 生成占比 | 约 **85%**（首版可编译代码），其余为人工修正与补充 |
| 人工修正缺陷 | **12 类**（第 3 节逐条列出：外键、taglib、JDK API、路径编码、编码乱码等） |
| 课程评语 | **3 轮**，累计 15 项建议，已全部处理 |
| 文档产出 | 4 份约 1.2 万字（README / 需求文档 / 架构与数据库设计 / 本文件） |
| 验证次数 | 20+ 次 HTTP 接口实测、12 条验收用例 |

统计口径：行数由 `Get-ChildItem + Measure-Object -Line` 统计；缺陷数按第 3 节表格逐条计数。

---

## 1. 协作方式

整个项目按「AI 生成 + 人工校验」的方式推进，分工如下：

| 环节 | AI 承担 | 本人承担 |
| --- | --- | --- |
| 需求梳理 | 拆解剧本 / 场次 / 预约 / 评价四模块与角色权限 | 确认业务规则（如余位、状态机、评价唯一性） |
| 技术选型 | 给出 Servlet+JSP+JDBC 与 Spring Boot 两种方案对比 | 选定经典 Java EE 方案（课程要求） |
| 编码 | 生成实体、DAO、Servlet、JSP、CSS | 通读代码、纠正逻辑、补充校验 |
| 数据库 | 设计 5 张表与种子数据 | 校对字段与业务是否匹配 |
| 部署 | 打 WAR、装 Tomcat/MySQL、写 systemd 服务 | 在虚拟机上验收功能 |
| 排错 | 依据日志定位原因并给修复方案 | 判断方案是否合理后执行 |

## 2. 关键对话与产出

### 2.1 需求澄清
**Prompt（摘要）**：做一个 Java EE 系统，主题是剧本杀预约与场次管理，功能包括剧本、场次、预约、评价，部署在桌面虚拟机上。

**AI 产出**：模块划分、角色划分（游客 / 玩家 / 店长）、MVC 分层目录结构、5 张表初稿。

**人工调整**：
- 明确「一个场次可容纳多人，但同一用户可重复下单」，因此 `bookings` 记录 `player_count` 而非「一个座位一条记录」；
- 要求余位必须在并发下正确，AI 据此改为 `SELECT ... FOR UPDATE` 方案。

### 2.2 数据模型
**Prompt（摘要）**：给 MySQL 8 建表脚本，utf8mb4，包含用户、剧本、场次、预约、评价，带外键与演示数据。

**AI 产出**：`sql/schema.sql`（5 表 + 索引 + 外键 + 3 用户 / 8 剧本 / 12 场次 / 7 预约 / 4 评价）。

**人工校验**：发现场次种子数据的首列误写成场次序号而不是 `script_id`，导入触发外键错误 1452，
要求 AI 修正为 1/2/5/3 后导入成功。

### 2.3 后端代码
**Prompt（摘要）**：按 model / dao / servlet / filter / util 分层实现，不要用框架，纯 JDBC。

**AI 产出**：33 个类（5 实体、6 DAO、16 Servlet、3 Filter、3 工具类），关键点：
- `BookingDao.create` 用事务 + 行锁防超卖；
- `BookingDao.changeStatus` 集中处理状态机与座位回退；
- `AuthFilter` / `AdminFilter` 做路径级鉴权。

**人工修正**：
- 编译期 `catch` 块里再次调用 DAO 抛出受检 `SQLException`，加内层 try/catch；
- `URLEncoder.encode(String, Charset)` 是 Java 10+ API，在 `--release 8` 下不可用，改回 `"UTF-8"` 字符串重载；
- 核对所有 POST 后是否走重定向（PRG），避免刷新重复下单。

### 2.4 前端页面
**Prompt（摘要）**：JSP + JSTL，深紫 + 金色主题，卡片式；页面要有 flash 提示、导航高亮。

**AI 产出**：21 个 JSP + 一份 `style.css`（约 15KB），含首页、剧本库、详情、场次、预约、我的预约、评价、后台 5 页、错误页。

**人工修正**：`scripts.jsp`、`sessions.jsp`、`admin/bookings.jsp` 使用了 `fn:length` 但漏声明
JSTL functions 标签库，访问报 500，补 `<%@ taglib prefix="fn" ... %>` 后恢复。

### 2.5 构建与部署
**Prompt（摘要）**：本机没有 Maven，怎么打成 WAR 部署到 Tomcat 9；虚拟机是 Ubuntu，没有 SSH。

**AI 产出**：
- `build.ps1`：`javac --release 8 -encoding UTF-8` → 复制资源与依赖 → `jar --create --file dist/jubensha.war`；
- 虚拟机侧用 VMware Tools（`vmrun runProgramInGuest`）免交互执行安装脚本；
- 编写 `tomcat9.service`，`systemctl enable` 实现开机自启。

**实际部署环境**：Ubuntu 26.04 + OpenJDK 17 + MySQL 8.4.11 + Tomcat 9.0.123，应用以 `/jubensha` 上下文运行。

## 3. 踩坑与解决（真实排错记录）

| # | 现象 | 根因 | 解决 |
| --- | --- | --- | --- |
| 1 | MySQL 在中文路径下启动失败，报 `Failed to open required defaults file: C:\Users\` | 路径含中文，初始化时被截断 | 数据目录改到纯英文路径 `C:\Users\Public\jubensha-mysql` |
| 2 | `ERROR 2005 Unknown MySQL server host '127'` | 参数被拆断 | 改用 `--host=127.0.0.1 --port=3307` 长参数写法 |
| 3 | `ERROR 1130 Host '127.0.0.1' is not allowed` | `my.ini` 中启用 `skip-name-resolve` | 去掉该项后重启实例 |
| 4 | `ERROR 1452` 外键失败 | 种子数据场次首列写错（写成本身 id） | 改为正确的 `script_id` |
| 5 | 编译报错：`URLDecoder.decode(String, Charset)` 找不到 | 该重载是 Java 10+ API，项目按 Java 8 编译 | 改用 `decode(String, "UTF-8")` |
| 6 | `/admin/bookings` 500 | JSP 用了 `fn:length` 未引入 functions 标签库 | 补 taglib 声明 |
| 7 | Tomcat 启停报 `CATALINA_HOME environment variable is not defined correctly` | 中文路径 + 未显式设置变量 | 复制到英文路径并显式设置 `CATALINA_HOME/BASE` |
| 8 | `JAVA_OPTS` 里的 `&` 被 cmd 截断 | JDBC URL 含 `&` 未转义 | 改为外部配置文件 + `-Djubensha.config` |
| 9 | Tomcat 启动日志 `Unable to create directory for deployment` | 压缩包解压后 `conf/Catalina` 目录缺执行位 | `chmod -R u+rwX /opt/tomcat9` |
| 10 | 隔天演示时场次列表为空 | 种子场次以导入当天为基准生成，日期过期 | 重新执行 `schema.sql` 刷新演示数据 |
| 11 | `git push` 报 `Recv failure: Connection was reset` | 本机到 github.com 的 443 被重置 | 改用 GitHub REST API（Git Data）构造提交上传 |
| 12 | 课程网站自签名证书导致浏览器拦截 | 证书非权威 CA 签发 | 先由本人手动放行，后续改用站点 API 完成表单提交 |

## 4. AI 未能独立完成、必须人工介入的部分

1. **业务规则确认**：如「余位为 0 时场次状态是否自动变 FULL」「取消后是否恢复 OPEN」，
   AI 只能给建议，最终按门店实际做法确定。
2. **凭据与安全**：虚拟机账号密码、GitHub 令牌由本人提供，AI 不参与生成与保管；
   公开仓库中出现过的演示口令已提示更换。
3. **验收判断**：功能是否「真的对」需要人工在浏览器实际点一遍，
   AI 的自动化测试只能覆盖 HTTP 状态码与关键文案。

## 5. 结论

- AI 显著压缩了**样板代码**（实体、DAO、JSP、CSS、构建脚本）的编写时间，
  这部分约占项目代码量的 80%，且结构化程度高、易于校验。
- 真正耗时的环节集中在**环境与部署**（MySQL 路径、Tomcat 权限、证书、网络），
  这部分 AI 只能加速排错，不能替代实际操作。
- 经验：让 AI 输出「可验证的产物」（SQL 脚本、编译命令、日志）比自己复述需求更有效；
  每次 AI 改完代码都应该重新构建 + 跑一遍主流程，否则容易漏掉 JSP 标签库这类运行期错误。

## 6. 最终方案总结（复盘）

### 6.1 最终采纳的技术方案

| 决策点 | 备选方案 | 最终选择 | 理由 |
| --- | --- | --- | --- |
| Web 框架 | Spring Boot 3 / 纯 Servlet | **纯 Servlet + JSP** | 课程要求 JavaEE8（`javax.*`），且能直观体现 MVC 与 Filter 机制 |
| 持久层 | MyBatis / JPA / 原生 JDBC | **原生 JDBC + 手写 DAO** | 便于展示事务、行锁、`PreparedStatement` 防注入等底层细节 |
| 占座并发 | 乐观锁（version CAS）/ 悲观行锁 | **`SELECT ... FOR UPDATE`** | 抢座冲突率高，悲观锁一次成功率高、逻辑直观、绝不超卖 |
| 座位计数 | 实时 `SUM(bookings)` / 场次冗余字段 | **`game_sessions.booked` 冗余计数** | 列表页免聚合，读取快；一致性由事务保证 |
| 评价防重 | 应用层查重 / 数据库唯一约束 | **两者都做** | 应用层给友好提示，唯一约束兜底防并发重复写入 |
| 构建方式 | Maven / Gradle | **`build.ps1` + `javac` + `jar`** | 环境无 Maven，脚本自包含、离线可复现 |
| 跳转模式 | 直接 forward / PRG | **PRG + flash 消息** | 避免刷新重复提交，符合 Web 最佳实践 |

最终代码规模：33 个 Java 源文件、21 个 JSP、1 份 CSS、1 份 SQL，WAR 约 2.7 MB。

### 6.2 AI 辅助的实际效果

#### 6.2.1 量化数据

| 指标 | 数值 | 说明 |
| --- | --- | --- |
| Java 源文件 | 33 个 / 2395 行 | 5 实体 + 6 DAO + 16 Servlet + 3 Filter + 3 工具类 |
| JSP 页面 | 21 个 / 1290 行 | 前台 12 + 后台 8 + 错误页 1 |
| CSS | 1 个 / 758 行 | 单文件主题样式 |
| SQL 脚本 | 1 个 / 126 行 | 5 表 + 6 外键 + 9 唯一/索引 + 种子数据 |
| 代码总量 | **4569 行** | 不含实验报告与文档 |
| AI 生成占比 | 约 **85%** | 首版一次性生成后可编译运行的代码 |
| 人工修正的缺陷 | **12 类** | 见第 3 节表格（外键、taglib、JDK API、路径编码等） |
| 文档产出 | 4 份 / 约 1.1 万字符 | README、需求文档、架构与数据库设计、AI_LOG |
| 课程评语轮次 | 2 轮 | 第 1 轮 5 类问题全部修复；第 2 轮 5 类问题已修复 |
| 部署验证用例 | 20+ 次 HTTP 请求 | 覆盖登录、下单、支付、取消、结算、评价、越权 |

#### 6.2.2 定性观察

| 维度 | 观察 |
| --- | --- |
| 提效最明显 | 样板代码（实体 / DAO / JSP / CSS / 构建脚本），一次性产出即可编译运行 |
| 提效一般 | 业务规则推演，需要人工多轮纠正（余位、状态机、取消释放） |
| 几乎不提效 | 环境配置与部署（MySQL 路径、Tomcat 权限、证书拦截、网络重置），AI 只能按报错试错 |
| 风险点 | AI 容易「看起来对」：漏 taglib、用高版本 JDK API、种子数据外键错，都必须靠实际运行暴露 |
| 统计口径 | 代码行数由 `Get-ChildItem + Measure-Object -Line` 统计；缺陷数按第 3 节逐条计数 |

### 6.3 经验教训

1. **先跑通主链路，再补细节**：先把「浏览 → 下单 → 支付 → 结算 → 评价」跑通，再补后台筛选、排序等功能，
   避免在未验证的骨架上堆代码。
2. **每个 AI 产出都要有验收动作**：编译、导入 SQL、访问页面、查数据库计数，四类证据缺一不可。
3. **报错原文优先**：把完整异常贴给 AI 比描述现象有效得多（如 `ERROR 1452`、`JasperException`）。
4. **约束下沉到数据库**：唯一约束、外键、`DECIMAL` 比应用层判断更可靠。
5. **文档与代码同步演进**：本次需求文档的功能编号与实现对照表，就是在评语反馈后补充的，
   能显著降低「文档说一套、代码做一套」的风险。

### 6.4 不足与后续改进

1. 未接入真实支付与短信通知，支付仅为状态流转；
2. 未做分页（数据量小时可接受），剧本数上千需补 `LIMIT` 分页；
3. 密码仅 SHA-256 无盐，生产环境应改为 BCrypt / PBKDF2；
4. 缺少单元测试，当前依赖手工 + HTTP 冒烟验证，后续可补 JUnit + Mockito。
