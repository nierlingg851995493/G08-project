# 书循 · 数据库设计

**第八组 G08　｜　T20　｜　MySQL 8 · InnoDB · utf8mb4**

数据库分别记录申请的书目和实际交付的副本。`book` 描述书名和版本，`book_copy` 记录实物及条码。申请时先关联书目，审核通过再关联一册副本，交书时才新增借阅记录。因此，撤销预约不计入借出次数，遗失赔偿结清后也不会增加可借库存。

[建表脚本](../database/schema.sql)　·　[模拟数据](../database/seed.sql)　·　[空库实测元数据](api-test/database-verification.json)　·　[业务状态图](requirements.md)

## 1　实体关系设计

### 1.1　课程选书与图书流通的概念模型

学生按课程选择教材，向图书馆申请某一版书。馆员在审核时分配条码，在现场交付实物时才建立借阅记录。图 1 用矩形表示实体、菱形表示联系，端点的 1、M、N 表示最大关联数量。每个矩形的第二行列出有助于识别业务对象的信息。这里选取与借阅直接相关的七个实体，分类、日志以及课程教材中间表见图 2。

![图 1　课程、书目、读者、预约单、馆藏副本、借阅记录与异常记录的业务关系](figures/er-concept.png)

**图 1　教材选用与借阅业务概念 ER 图**　·　[高清大图](figures/er-concept.png)　·　[矢量源图](figures/er-concept.svg)

课程与教材是多对多关系。一门课程可以指定多本教材，一本教材也可以被多门课程共用。落到数据库后，每一次选用都在 `course_book` 保存一行。关联的是书目，同一书目的不同馆藏条码不用重复选课。

图中的读者是 `sys_user` 中具有学生身份的用户。同一位读者可以先后发起多次申请。申请时只须确定书目，馆员审核通过后才有对应副本。图中预约单与借阅记录两端的 1 表示上限。待领取、取消或过期的申请没有借阅记录，实际办理借出才产生一条。

### 1.2　数据库表与外键关系

图 2 采用乌鸦脚表示法，列出建表脚本中的全部 11 张表和 15 条外键。读图时，从一张表中选定一行，看连线另一端的符号。双竖线表示恰好一条，圆圈与竖线表示零条或一条，圆圈与三叉线表示零条或多条。表内 `PK` 表示主键，`U` 表示单列唯一，`FK` 表示外键，`FK?` 表示可空外键。字段详见第 3 节，完整索引见第 4 节。

![图 2　11 张表及 15 条外键的物理 ER 图](figures/er.png)

**图 2　书循数据库物理 ER 图**　·　[高清大图](figures/er.png)　·　[两页 PDF 放大与打印](figures/ER-diagrams.pdf)　·　[矢量源图](figures/er.svg)　·　[在线查看完整 ER 图](https://raw.githubusercontent.com/nierlingg851995493/G08-project/docs-updated/docs/figures/er.png)

> 离线阅读时，请先解压整个项目。双击 [离线图文版](阅读需求分析与数据库设计.html) 即可在浏览器里放大三张图。若编辑器未启用链接，可直接打开 `docs/figures/ER-diagrams.pdf`，第一页是业务概念图，第二页是完整数据库图。也可在浏览器中打开同目录的 `er.png`。

**预约单与副本。** 从一张预约单看向副本，申请时可以没有条码，审核通过后至多指向一册。反过来，同一册可以在不同时间先后出现在多张预约单中。实物归还后，原单仍保留条码，后续读者也可以借到这一册。有效占用的唯一性由第 4.3 节的生成列与唯一索引共同保证。

**预约单与借阅记录。** `borrow_record.reservation_id` 同时具有非空、外键和唯一约束。每条借阅记录都必须指向一张存在的预约单，同一张预约单不能形成第二条借阅记录。外键本身没有要求每张预约单都必须发生借出。

**异常及操作记录。** 同一张预约单可能既有逾期又有遗失，两种异常分别保存。异常尚未处理时处理人可以为空。定时任务释放过期副本时也无需填写人工操作人。操作日志的目标可能是用户、书目或预约单，图中只连接数据库实际声明的操作人外键。

### 1.3　外键字段与基数对照

下表从子表字段出发，引用列均为父表的 `id`。数量按物理约束标注，`0..*` 表示允许零行到多行。

| 子表外键 | 父表 | 每条子记录对应父记录 | 每条父记录对应子记录 | 含义 |
|---|---|---|---|---|
| `book.category_id` | `book_category` | 1 | `0..*` | 书目归属分类 |
| `book_copy.book_id` | `book` | 1 | `0..*` | 一个版本的不同实体 |
| `course_book.book_id` | `book` | 1 | `0..*` | 教材被多门课程选用 |
| `course_book.course_id` | `course` | 1 | `0..*` | 课程选择教材 |
| `reservation.book_id` | `book` | 1 | `0..*` | 预约的书目 |
| `reservation.copy_id` | `book_copy` | `0..1` | `0..*` | 通过后才有实物，历史单可重复引用 |
| `reservation.user_id` | `sys_user` | 1 | `0..*` | 申请人 |
| `borrow_record.copy_id` | `book_copy` | 1 | `0..*` | 同一册可先后出借多次 |
| `borrow_record.reservation_id` | `reservation` | 1 | `0..1` | 原单 ID 唯一 |
| `borrow_record.user_id` | `sys_user` | 1 | `0..*` | 实际借阅人 |
| `incident_record.handler_id` | `sys_user` | `0..1` | `0..*` | 结清前允许为空 |
| `incident_record.reservation_id` | `reservation` | 1 | `0..*` | 一张单可有多类异常 |
| `status_log.operator_id` | `sys_user` | `0..1` | `0..*` | 系统任务无需人工账号 |
| `status_log.reservation_id` | `reservation` | 1 | `0..*` | 按单保留多条状态变更 |
| `operation_log.operator_id` | `sys_user` | `0..1` | `0..*` | 关键操作的经办人 |

### 1.4　数据库约束与业务校验

- `course_book` 的双列唯一键防止同一课程重复关联同一教材。`CatalogService.link` 校验书目类型，关联中的教材不能直接改成普通图书。
- `reservation.copy_id` 可以为空。已取消、超时或已归还的单据可能保留历史条码。当前占用关系由 `active_copy` 判定。
- 借阅人与副本均有各自的外键。`CirculationService.checkout` 从已锁定的原预约单取这两个 ID，保证与申请一致，前端不能另行指定。
- `operation_log.target_type` 与 `target_id` 组合定位用户、书目、预约等不同目标，没有指向某个固定表的物理外键。自动释放时两类日志的操作人均可为空。

## 2　空库初始化

先显式选择新建的空库，依次执行 `schema.sql` 和 `seed.sql` 各一次。脚本不删除已有表。首次启动以外部 `DEMO_PASSWORD` 初始化模拟账号，更新条件限定为 `password_hash = 'UNINITIALIZED'`。下列计数取自导入后、运行测试前的空库，后续操作会增加业务记录。

| 数据表 | 内容 | 初始行数 | 字段数 |
|---|---|---:|---:|
| `sys_user` | 用户 | 22 | 8 |
| `book_category` | 图书分类 | 10 | 2 |
| `book` | 图书书目 | 20 | 11 |
| `book_copy` | 馆藏副本 | 60 | 5 |
| `course` | 课程 | 10 | 5 |
| `course_book` | 课程教材关联 | 10 | 3 |
| `reservation` | 预约业务单 | 20 | 12 |
| `borrow_record` | 借阅记录 | 10 | 7 |
| `incident_record` | 异常处理记录 | 10 | 10 |
| `status_log` | 预约状态日志 | 60 | 7 |
| `operation_log` | 操作日志 | 10 | 7 |
| **合计** | **11 张表** | **242** | **77** |

22 个模拟账号包括 20 名学生、1 名馆员和 1 名管理员。20 种书目各有 3 册副本。20 张初始预约包含 10 张历史归档单与 10 张待审核单。初始历史记录只用于展示，实际验收单据见[业务流程记录](business-flow-record.md)。

## 3　表结构与字段字典

字段类型、是否允许空值及默认值来自 MySQL 的 `information_schema.COLUMNS`。表中 `—` 表示没有显式的非空默认值。所有主键均为自增 BIGINT。MySQL 将脚本中的 BOOLEAN 展示为 TINYINT(1)。DATETIME 按上海时间解释，金额采用 DECIMAL，对应 Java 的 BigDecimal。

### 3.1　用户 · `sys_user`

一个账号保存一套身份与凭证版本。注册只能生成学生，登录和请求鉴权均检查启用状态。

| 字段 | 类型 | 可空 | 默认值 | 键或生成方式 | 含义 |
|---|---|---|---|---|---|
| `id` | BIGINT | 否 | — | 主键、自增 | 账号主键 |
| `username` | VARCHAR(32) | 否 | — | 唯一 | 登录名 |
| `password_hash` | VARCHAR(100) | 否 | — | — | BCrypt 密码哈希，模拟用户首次启动前为 UNINITIALIZED |
| `display_name` | VARCHAR(40) | 否 | — | — | 模拟显示名称 |
| `role` | VARCHAR(20) | 否 | — | — | STUDENT、LIBRARIAN、ADMIN 三选一 |
| `enabled` | TINYINT(1) | 否 | 1 | — | 是否允许登录 |
| `token_version` | INT | 否 | 0 | — | 旧令牌失效的版本号 |
| `created_at` | DATETIME | 否 | CURRENT_TIMESTAMP | — | 注册时间 |

### 3.2　图书分类 · `book_category`

分类组织同类书目。管理员维护名称，书目按分类 ID 引用。

| 字段 | 类型 | 可空 | 默认值 | 键或生成方式 | 含义 |
|---|---|---|---|---|---|
| `id` | BIGINT | 否 | — | 主键、自增 | 分类主键 |
| `name` | VARCHAR(40) | 否 | — | 唯一 | 唯一分类名 |

### 3.3　图书书目 · `book`

书目描述某个版本的图书。按记录计种数，按关联副本计册数。

| 字段 | 类型 | 可空 | 默认值 | 键或生成方式 | 含义 |
|---|---|---|---|---|---|
| `id` | BIGINT | 否 | — | 主键、自增 | 书目主键 |
| `category_id` | BIGINT | 否 | — | 关联 `book_category.id` | 所属分类 |
| `isbn` | VARCHAR(20) | 否 | — | 唯一 | 同一书目的唯一标识 |
| `title` | VARCHAR(150) | 否 | — | — | 书名 |
| `author` | VARCHAR(80) | 否 | — | — | 作者或编写组 |
| `publisher` | VARCHAR(80) | 否 | — | — | 出版社 |
| `edition` | VARCHAR(40) | 否 | — | — | 版次 |
| `kind` | VARCHAR(20) | 否 | — | — | TEXTBOOK 教材或 GENERAL 普通图书 |
| `price` | DECIMAL(7,2) | 否 | — | — | 非负定价，单位为元 |
| `description` | VARCHAR(1000) | 是 | — | — | 图书介绍 |
| `enabled` | TINYINT(1) | 否 | 1 | — | 上架标记 |

### 3.4　馆藏副本 · `book_copy`

一本实体书对应一个条码。用状态汇总库存，分配时以实物行为单位加锁。

| 字段 | 类型 | 可空 | 默认值 | 键或生成方式 | 含义 |
|---|---|---|---|---|---|
| `id` | BIGINT | 否 | — | 主键、自增 | 副本主键 |
| `book_id` | BIGINT | 否 | — | 关联 `book.id` | 所属书目 |
| `barcode` | VARCHAR(40) | 否 | — | 唯一 | 唯一实物条码 |
| `location` | VARCHAR(80) | 否 | — | — | 馆藏位置 |
| `status` | VARCHAR(20) | 否 | AVAILABLE | — | 可借、保留、借出、维修、遗失或报废 |

### 3.5　课程 · `course`

课程代码唯一，保留专业与学期供检索。

| 字段 | 类型 | 可空 | 默认值 | 键或生成方式 | 含义 |
|---|---|---|---|---|---|
| `id` | BIGINT | 否 | — | 主键、自增 | 课程主键 |
| `code` | VARCHAR(30) | 否 | — | 唯一 | 唯一课程代码 |
| `name` | VARCHAR(80) | 否 | — | — | 课程名称 |
| `major` | VARCHAR(80) | 否 | — | — | 所属专业 |
| `semester` | VARCHAR(30) | 否 | — | — | 开课学期 |

### 3.6　课程教材关联 · `course_book`

解决课程与教材的多对多关系。每种配对最多一条。

| 字段 | 类型 | 可空 | 默认值 | 键或生成方式 | 含义 |
|---|---|---|---|---|---|
| `id` | BIGINT | 否 | — | 主键、自增 | 关联主键 |
| `course_id` | BIGINT | 否 | — | 关联 `course.id` | 课程 |
| `book_id` | BIGINT | 否 | — | 关联 `book.id` | 课程用书，服务层要求为教材 |

### 3.7　预约业务单 · `reservation`

全流程以预约单为核心。提交时确定学生和书目，通过审核才绑定实物。

| 字段 | 类型 | 可空 | 默认值 | 键或生成方式 | 含义 |
|---|---|---|---|---|---|
| `id` | BIGINT | 否 | — | 主键、自增 | 预约单主键 |
| `user_id` | BIGINT | 否 | — | 关联 `sys_user.id` | 学生账号 |
| `book_id` | BIGINT | 否 | — | 关联 `book.id` | 申请书目 |
| `copy_id` | BIGINT | 是 | — | 关联 `book_copy.id` | 审核分配的实体，历史单可以保留该值 |
| `status` | VARCHAR(20) | 否 | — | — | 当前预约状态，受九值 CHECK 约束 |
| `request_key` | VARCHAR(64) | 否 | — | — | 同一学生的幂等请求键 |
| `note` | VARCHAR(300) | 是 | — | — | 学生填写的预约备注 |
| `pickup_deadline` | DATETIME | 是 | — | — | 审核后生成的取书截止时间 |
| `created_at` | DATETIME | 否 | CURRENT_TIMESTAMP | — | 申请时间 |
| `updated_at` | DATETIME | 否 | CURRENT_TIMESTAMP | — | 业务层在流转时写入的更新时间 |
| `active_book` | BIGINT | 是 | — | 存储生成列 | 有效业务的书目 ID，其他状态为 NULL |
| `active_copy` | BIGINT | 是 | — | 唯一、存储生成列 | 占用中的副本 ID，其他状态为 NULL |

### 3.8　借阅记录 · `borrow_record`

只有现场交书才建立这一行。以预约单 ID 唯一约束防止同一单重复借出。

| 字段 | 类型 | 可空 | 默认值 | 键或生成方式 | 含义 |
|---|---|---|---|---|---|
| `id` | BIGINT | 否 | — | 主键、自增 | 借阅记录主键 |
| `reservation_id` | BIGINT | 否 | — | 唯一、关联 `reservation.id` | 原预约单 |
| `copy_id` | BIGINT | 否 | — | 关联 `book_copy.id` | 实际交付的副本 |
| `user_id` | BIGINT | 否 | — | 关联 `sys_user.id` | 实际借阅人 |
| `borrowed_at` | DATETIME | 否 | — | — | 交书时间 |
| `due_at` | DATETIME | 否 | — | — | 应还时间，必须晚于借出 |
| `returned_at` | DATETIME | 是 | — | — | 实际归还时间，未归还或遗失时为空 |

### 3.9　异常处理记录 · `incident_record`

一张单可同时涉及多类异常，每类最多一条。记录金额与结清结果。

| 字段 | 类型 | 可空 | 默认值 | 键或生成方式 | 含义 |
|---|---|---|---|---|---|
| `id` | BIGINT | 否 | — | 主键、自增 | 异常主键 |
| `reservation_id` | BIGINT | 否 | — | 关联 `reservation.id` | 关联的预约单 |
| `type` | VARCHAR(20) | 否 | — | — | OVERDUE、LOST 或 DAMAGE |
| `status` | VARCHAR(20) | 否 | OPEN | — | OPEN 待处理，RESOLVED 已处理 |
| `amount` | DECIMAL(9,2) | 否 | — | — | 非负模拟金额，单位为元 |
| `reason` | VARCHAR(300) | 否 | — | — | 异常说明 |
| `handler_id` | BIGINT | 是 | — | 关联 `sys_user.id` | 结清异常的处理人 |
| `resolution` | VARCHAR(300) | 是 | — | — | 处理意见 |
| `created_at` | DATETIME | 否 | CURRENT_TIMESTAMP | — | 异常登记时间 |
| `resolved_at` | DATETIME | 是 | — | — | 结清时间 |

### 3.10　预约状态日志 · `status_log`

保存每次从旧状态到新状态的变更。按单号和日志 ID 重建时间线。

| 字段 | 类型 | 可空 | 默认值 | 键或生成方式 | 含义 |
|---|---|---|---|---|---|
| `id` | BIGINT | 否 | — | 主键、自增 | 日志主键 |
| `reservation_id` | BIGINT | 否 | — | 关联 `reservation.id` | 发生流转的预约单 |
| `from_status` | VARCHAR(20) | 是 | — | — | 初次建单为空，之后记录原状态 |
| `to_status` | VARCHAR(20) | 否 | — | — | 本次到达的状态 |
| `operator_id` | BIGINT | 是 | — | 关联 `sys_user.id` | 经办人，自动失效时为空 |
| `remark` | VARCHAR(300) | 否 | — | — | 变更备注或原因 |
| `created_at` | DATETIME | 否 | CURRENT_TIMESTAMP | — | 记录时间 |

### 3.11　操作日志 · `operation_log`

记录不同模块的关键动作。管理员可沿预约类操作追查对应单据。

| 字段 | 类型 | 可空 | 默认值 | 键或生成方式 | 含义 |
|---|---|---|---|---|---|
| `id` | BIGINT | 否 | — | 主键、自增 | 操作主键 |
| `operator_id` | BIGINT | 是 | — | 关联 `sys_user.id` | 经办人，系统任务可为空 |
| `action` | VARCHAR(40) | 否 | — | — | 动作标识 |
| `target_type` | VARCHAR(40) | 否 | — | — | 目标实体类型 |
| `target_id` | BIGINT | 是 | — | — | 目标记录 ID，按类型解释 |
| `remark` | VARCHAR(300) | 否 | — | — | 操作摘要 |
| `created_at` | DATETIME | 否 | CURRENT_TIMESTAMP | — | 操作时间 |

## 4　索引与完整性

本次空库实测共 41 个索引，包含 11 个主键、11 个非主键唯一索引和 19 个普通索引。主键均为各表的 `PRIMARY (id)`。下面按业务作用列出其余索引，包括 InnoDB 为外键建立的辅助索引。组合索引字段按实际索引顺序列出。


### 4.1　唯一索引

| 数据表 | 索引名 | 字段顺序 | 用途 |
|---|---|---|---|
| `sys_user` | `username` | `username` | 登录定位并防止重名账号 |
| `book_category` | `name` | `name` | 分类名称去重 |
| `book` | `isbn` | `isbn` | 书目标识去重、精确检索 |
| `book_copy` | `barcode` | `barcode` | 每册实物的唯一身份 |
| `course` | `code` | `code` | 课程编码去重 |
| `course_book` | `uk_course_book` | `course_id, book_id` | 防止同一门课重复关联同一本教材 |
| `reservation` | `uk_active_copy` | `active_copy` | 一册实物至多被一张有效占用单绑定 |
| `reservation` | `uk_request` | `user_id, request_key` | 同一学生同一幂等请求只创建一单 |
| `reservation` | `uk_user_active_book` | `user_id, active_book` | 同一学生同一书目至多存在一笔有效预约或借阅 |
| `borrow_record` | `reservation_id` | `reservation_id` | 同一预约最多生成一条实际借出记录 |
| `incident_record` | `uk_incident_type` | `reservation_id, type` | 每单每种异常只登记一次 |

### 4.2　普通索引

| 数据表 | 索引名 | 字段顺序 | 用途 |
|---|---|---|---|
| `book` | `category_id` | `category_id` | 支持关联 `book_category.id` 的外键检查和连接查询 |
| `book` | `idx_book_filter` | `kind, enabled, category_id` | 按类型、上架标记、分类组合筛选 |
| `book` | `idx_book_title` | `title` | 可支持标题等值或前缀匹配。当前包含匹配带前置通配符，不保证用此索引定位 |
| `book_copy` | `idx_copy_allocate` | `book_id, status, id` | 按书目和 AVAILABLE 状态选择 ID 最小的可分配副本 |
| `course_book` | `book_id` | `book_id` | 支持关联 `book.id` 的外键检查和连接查询 |
| `reservation` | `book_id` | `book_id` | 支持关联 `book.id` 的外键检查和连接查询 |
| `reservation` | `copy_id` | `copy_id` | 支持关联 `book_copy.id` 的外键检查和连接查询 |
| `reservation` | `idx_reservation_expire` | `status, pickup_deadline` | 按 READY 和截止时间筛选待释放单 |
| `reservation` | `idx_reservation_owner` | `user_id, status, created_at` | 按读者、状态筛选并支持时间范围查询 |
| `borrow_record` | `copy_id` | `copy_id` | 支持关联 `book_copy.id` 的外键检查和连接查询 |
| `borrow_record` | `idx_borrow_due` | `returned_at, due_at` | 辅助查询仍未归还且已超过应还时间的记录 |
| `borrow_record` | `idx_borrow_period` | `borrowed_at` | 按实际借出时间筛选统计周期 |
| `borrow_record` | `user_id` | `user_id` | 支持关联 `sys_user.id` 的外键检查和连接查询 |
| `incident_record` | `handler_id` | `handler_id` | 支持关联 `sys_user.id` 的外键检查和连接查询 |
| `incident_record` | `idx_incident_status` | `status, created_at` | 筛选待处理异常及时间范围 |
| `status_log` | `idx_timeline` | `reservation_id, id` | 单据详情按日志 ID 顺序读取 |
| `status_log` | `operator_id` | `operator_id` | 支持关联 `sys_user.id` 的外键检查和连接查询 |
| `operation_log` | `idx_operation` | `created_at, id` | 按时间和 ID 定位操作记录 |
| `operation_log` | `operator_id` | `operator_id` | 支持关联 `sys_user.id` 的外键检查和连接查询 |

### 4.3　有效业务唯一约束与历史记录保留

| 预约状态 | active_book | active_copy |
|---|---|---|
| PENDING | book_id | NULL |
| READY、BORROWED、LOST_PENDING | book_id | copy_id |
| RETURNED、ARCHIVED、REJECTED、CANCELLED、EXPIRED | NULL | NULL |

两列由 MySQL 通过 `CASE WHEN` 计算并存储，应用不直接写入。唯一索引允许多行带 NULL 的键。当一张单归还后，原来的 `book_id` 与 `copy_id` 仍可用于追溯，两个有效占用列却变为空，所以同一学生可以再次预约该书目。对于遗失单，归档会解除唯一占用限制，但副本状态仍为 LOST，分配查询只选择 AVAILABLE。

### 4.4　查询与写入中的约束应用

1. **分配最后一册。** 审核时先锁预约、读者和书目，再以 `FOR UPDATE SKIP LOCKED` 选择一册可借书。更新副本同时核对旧状态和受影响行数，唯一索引再限制重复占用。
2. **处理多表写入。** 现场借出时，副本更新、借阅记录插入、预约状态更新、两类日志写入在同一事务内完成。事务回滚测试在写状态日志时模拟故障。
3. **查单不重复。** SQL 先按 `reservation_id` 汇总待处理异常，再关联读者、书目、副本和借阅记录。同一笔申请即使有多项异常，分页列表仍保留一行。可选的副本与借阅记录采用左连接。
4. **统计不重复。** 期间借出量先按 `copy_id` 汇总，再关联实物。某一册两次借出，分子增加两次，分母只计一册。分母为查询时的有效库存。
5. **区分约束层次。** `CHECK` 限制状态取值、价格、金额及应还时间等。允许从哪个旧状态进入新状态，由服务层校验，再以旧状态作为更新条件。

[查询与聚合 SQL](../backend/src/main/resources/mapper/BusinessMapper.xml)　·　[行锁及条件更新](../backend/src/main/java/edu/campus/shuxun/mapper/BusinessMapper.java)　·　[借阅服务](../backend/src/main/java/edu/campus/shuxun/service/CirculationService.java)
