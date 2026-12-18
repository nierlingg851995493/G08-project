# 书循 · 教材与图书借阅预约平台

JavaWeb 后端开发技术　第八组 G08　选题 T20

学生按课程或关键词查找书目，馆员审核时保留有独立条码的实物，到馆核验后计入借出。系统记录归还、逾期、遗失、破损、赔偿和归档，可按时间与类别查看借阅周转率。

**日常使用**　在 IDEA 里运行 `ShuxunApplication`，看到 `Started ShuxunApplication` 后打开 [书循首页](http://127.0.0.1:8080/)。**首次换电脑部署**先按第 2 节准备数据库和外部配置。**交付验收**按第 3 节执行 `mvn package` 和 `java -jar`。同一时间只选一种方式监听 8080。

## 1　在 IDEA 中运行与停止

1. 在 IntelliJ IDEA 的文件菜单里选择打开，选中解压后的 `G08-project` 目录。若右侧 Maven 面板尚未显示 `shuxun-library`，右击 [backend/pom.xml](backend/pom.xml)，选择添加为 Maven 项目，等待依赖加载完成。
2. 项目 SDK 和运行 JRE 都选 JDK 21。确认 MySQL 8 已启动，默认使用 `127.0.0.1:3306`。已有业务数据的电脑无需重复导入 SQL。
3. 按两下 Shift，搜索并打开 [ShuxunApplication.java](backend/src/main/java/edu/campus/shuxun/ShuxunApplication.java)。点击 `main` 左侧的绿色三角，选择运行。也可以在右上角选择 `ShuxunApplication` 后运行。
4. 在运行窗口检查 Java 版本和 Tomcat 端口。程序启动后，手动访问 [首页](http://127.0.0.1:8080/)、[数据库连通性检查](http://127.0.0.1:8080/api/health) 或 [Knife4j 接口文档](http://127.0.0.1:8080/doc.html)。健康接口正常返回 HTTP 200，`data.database` 为 `UP`。
5. 在 IDEA 运行窗口点红色方块停止。关闭浏览器后 Java 进程仍可继续提供服务。要切换到命令行运行，先停止 IDEA 中的实例。

| 模拟账号 | 身份 | 演示操作 |
|---|---|---|
| `student01` | 学生 | 查找教材、提交预约，在我的借阅中查看审核进度 |
| `librarian_demo` | 馆员 | 审核、借出、归还、异常处置、归档、借阅统计 |
| `admin_demo` | 管理员 | 维护账号权限、分类与课程，查看操作日志和预约时间线 |

不同身份可使用不同浏览器窗口。首次装载使用第 2 节配置的模拟密码，改密后用新密码。原有库中已经设置的账号密码会保留。

## 2　首次在新电脑部署

### 2.1　环境与数据库

使用 JDK 21、MySQL 8、Maven 3.9.x。构建验证使用 Maven 3.9.9。用 `java -version` 和 `mvn -v` 确认运行时与编译时均为 Java 21。项目所需服务器由 Spring Boot 内置提供。已取得 JAR 时可以省略 Maven 构建。

用 Navicat 或 MySQL 客户端创建专用空库，例如 `shuxun`。选中目标库，先执行 [schema.sql](database/schema.sql)，再执行 [seed.sql](database/seed.sql)，只导入一次。初始数据共 11 张表、242 行。程序默认关闭自动建表。已有完整数据时直接使用现有库。

```sql
CREATE DATABASE shuxun CHARACTER SET utf8mb4;
```

用数据库管理工具创建项目专用账号。建表和导入可由数据库管理员执行，业务账号需具备项目库内 SELECT、INSERT、UPDATE、DELETE 权限。以下示例假设该账号已创建，账号和授权主机应与实际情况一致。

```sql
GRANT SELECT, INSERT, UPDATE, DELETE ON shuxun.* TO 'shuxun_app'@'127.0.0.1';
```

### 2.2　外部配置

[application.yml](backend/src/main/resources/application.yml) 通过 Spring Boot 配置导入读取当前用户主目录下的 `.shuxun/application.properties`。Windows 对应 `%USERPROFILE%\.shuxun\application.properties`。也可以直接设置同名环境变量，进程环境变量优先。IDEA 和 JAR 共用这种方式，配置与项目路径无关。

把 [示例配置](backend/.env.example) 复制到上述位置并改名为 `application.properties`，填写本机值。文件保持在项目外，只允许本机使用者访问。实际连接口令、签名密钥、登录凭据、令牌、日志及未经脱敏的测试报告均不随项目提交。

| 属性 | 填写说明 |
|---|---|
| `DB_URL` | 例如 `jdbc:mysql://127.0.0.1:3306/shuxun?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai`，库名与实际创建的库一致 |
| `DB_USER`、`DB_PASSWORD` | 专用数据库账号和口令 |
| `JWT_SECRET` | 本机生成并保留的随机签名密钥，至少 32 字节。更换后原令牌失效 |
| `DEMO_PASSWORD` | 首次导入种子数据后，为模拟账号指定独立初始密码，10 至 64 个字符且至多 72 个 UTF-8 字节。完成首次启动后可以从业务配置移除 |
| `SERVER_ADDRESS`、`SERVER_PORT` | 默认 `127.0.0.1` 和 `8080` |
| `TOKEN_HOURS`、`PICKUP_HOURS`、`BORROW_DAYS` | 令牌有效期 8 小时，保留 24 小时，借期 30 天 |
| `MAX_ACTIVE`、`OVERDUE_DAILY_FEE` | 每人最多 5 笔有效预约或借阅，模拟逾期日费 0.50 元 |

`DemoBootstrap` 只为 `password_hash` 仍为 `UNINITIALIZED` 的模拟账号设置 BCrypt 哈希。学生注册时单独设置密码。再次启动不会覆盖原密码。

## 3　按课程要求打包、运行和测试

### 3.1　Maven 打包与 JAR 运行

在包含 [pom.xml](backend/pom.xml) 的 `backend` 目录打开终端，依次执行以下两条命令。第一条出现 `BUILD SUCCESS` 后再执行第二条。

```shell
mvn package
java -jar target/shuxun-library-1.0.0.jar
```

终端保持打开。看到 `Started ShuxunApplication` 后访问 [首页](http://127.0.0.1:8080/)。在同一终端按 Ctrl+C 停止。修改源码、前端或应用配置模板后，需重新打包再运行 JAR。仅改用户主目录下的外部配置时，重启服务即可。

### 3.2　独立 MySQL 集成测试

另建 `shuxun_test`，按第 2 节导入两份 SQL，授予项目账号该库的读写权限。测试会写入模拟业务记录，请使用独立测试库，库名必须包含小写 `test`。在 `%USERPROFILE%\.shuxun\test.properties` 填写下列两项，也可以通过环境变量传入。

```properties
TEST_DB_URL=jdbc:mysql://127.0.0.1:3306/shuxun_test?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
DEMO_PASSWORD=<测试库中馆员与管理员的模拟登录密码>
```

测试配置与业务配置共用项目数据库账号和签名密钥。测试类激活 `test` 配置，使用 `TEST_DB_URL` 指定数据源。普通启动只使用 `DB_URL`。运行 `mvn test` 单独测试，或运行 `mvn package` 测试后打包。未配置测试文件和测试环境变量时，集成测试标记为跳过。验收完整测试时应核对控制台的 `Tests run: 26, Failures: 0, Errors: 0, Skipped: 0`，并查看[构建实测](docs/api-test/build-verification.json)。

Postman 集合需要单独运行测试用的应用实例。启动该实例时将进程的 `DB_URL` 指向独立测试库，按[接口测试说明](docs/api-test/README.md)执行。

### 3.3　常见问题

| 现象 | 检查办法 |
|---|---|
| 数据源地址报错 | 检查用户主目录、文件名及 `DB_URL` 的 `jdbc:mysql://` 前缀，确认文件后缀没有多出 .txt |
| 8080 已被占用 | 停止已有书循实例。切换运行方式时避免同时启动两个后端 |
| 找不到 Maven 或提示不支持发行版本 21 | 确认 JDK 21、`JAVA_HOME` 和 Maven 的 bin 目录，重新打开终端后检查 `mvn -v` |
| 登录出现 401 | 核对账号、密码、启用状态和种子账号是否完成初始化。成功登录后用 `/api/auth/me` 核对身份 |
| 浏览器首页或脚本找不到 | 在 IDEA 重新加载 Maven 项目，检查 `target/classes/static` 是否包含网页资源，再启动主类 |

## 4　材料目录

前端位于 [backend/frontend](backend/frontend/index.html)，通过 JSON 接口与 Java 后端通信。构建时由 Maven 将网页复制到应用的 `static` 目录。数据库访问使用 MyBatis-Plus，认证使用 JJWT、BCrypt 和拦截器，接口契约由 Springdoc 和 Knife4j 提供。

| 文件或目录 | 查阅内容 |
|---|---|
| [backend](backend/pom.xml) | 源码、测试、前端、Maven 项目，执行打包后生成 `target/shuxun-library-1.0.0.jar` |
| [schema.sql](database/schema.sql) · [seed.sql](database/seed.sql) | 按顺序执行，11 张表共 242 行初始数据 |
| [requirements.md](docs/requirements.md) | 三种角色、功能验收、主流程及异常流转 |
| [database-design.md](docs/database-design.md) | ER 图、外键基数、字段与索引 |
| [api-doc](docs/api-doc/README.md) · [api-test](docs/api-test/README.md) | Knife4j 离线文档、Postman 集合、逐项断言及复测方法 |
| [business-flow-record.md](docs/business-flow-record.md) | 单号、时间线、赔偿、越权、回滚与周转率 |

课程提交包另附个人贡献表、AI 使用说明、课程设计报告、答辩 PPT 和演示视频。公开源码不包含个人资料、运行密钥、IDE 配置和编译产物。

## 5　代码许可与第三方资源

本项目原创程序代码按 [MIT 许可证](LICENSE) 发布。页面使用的 Lucide 图标遵循[原图标许可](backend/frontend/assets/lucide-LICENSE.txt)。第三方依赖和图形素材各自保留原有权利。项目插画与书封由 OpenAI ImageGen 生成。
