# 书循 · 接口测试集合与执行结果

第八组 G08　｜　选题 T20　｜　2026 年 12 月 18 日复测

| 想查看的内容 | 打开的文件 | 使用方式 |
|---|---|---|
| 直接查看每一步是否符合预期 | 本页第 3 节 | 对比预期与实测两列，核对请求编号、业务码、断言数 |
| 在 Postman 实际运行 | [导入用集合](shuxun.postman_collection.json) | Import 后选中整个集合，按第 2 节配置并依次运行 |
| 查某一步具体检查了什么 | [Newman 逐项断言](postman-summary.json) | 搜索步骤名，例如 12 另一学生，查看 status 和 assertions |
| 核对数据库的前后变化 | [正常借还、遗失和统计](../business-flow-record.md) · [75 组状态记录](reservation-transitions.json) | 业务记录对应浏览器演示。状态记录中的 pre 与 post 分别表示处理前后的数据 |
| 看单独运行的 Java 测试 | [JUnit 集成测试](junit-summary.json) | 第 4 节列出每个测试方法和相应业务规则 |

## 1　测试结论

本次使用独立的 MySQL 8.3.0 空库，执行 schema.sql 和 seed.sql。应用在 8080 端口运行，Newman 6.2.1 按顺序执行 Postman 集合。全部 88 次请求与预期一致，213 条断言通过，失败 0 条。已覆盖导出文档的 42 个接口操作。

其中 73 次返回 HTTP 200，另有 15 次按预期拒绝。后者包括 400 两次、401 四次、403 五次、404 一次和 409 三次。判断测试是否通过需要对照预期状态和业务数据。例如第 12 项由另一名学生读取预约，预期和实测均为 403。第 15 项尝试跳过审核直接借出，预期和实测均为 409。第 16 项改由馆员正常审核，实测为 200。

| 检查项 | 范围 | 本次实测 |
|---|---|---|
| [脚本导入](database-verification.json) | 空库执行 schema.sql 和 seed.sql | 11 张表，242 行，最小表 10 行 |
| [Maven 打包](build-verification.json) | Java 21，Maven 3.9.9，含集成测试 | BUILD SUCCESS |
| JUnit | 独立 MySQL 库，Spring Boot 与 MockMvc | 26 项通过，失败、错误和跳过均为 0 |
| Newman 6.2.1 | 36 条路径，按方法加路径计 42 个接口 | 88 次请求，213 条断言，失败 0 |
| Chrome / Playwright | 学生、馆员、两张单、两种实物结果 | [明细及库存](browser-flow.json) |
| Chrome / Playwright 维护功能 | 注册与改密、权限、分类、课程、书目、副本，另建独立库 | [9 组验证及库存](management-ui.json) |

浏览器操作及状态组合使用前期保存的独立库记录。它们与本轮接口测试、Java 集成测试分开统计，单据编号只在各自的测试库内有效。

## 2　重复运行

1. 新建专用测试库并依次导入两份 SQL。按[启动说明](../../README.md)让服务连接这一库，用 `DEMO_PASSWORD` 初始化模拟账号。请勿把集合指向日常演示库。运行会注册学生、新建书目、改变副本和模拟账号状态，产生持久化记录。
2. 导入上方集合，在 Postman 本地环境设置 `baseUrl` 和 `demoPassword`。前者为服务地址，例如 `http://127.0.0.1:8080`，末尾不加斜线或 `/api`。后者填该测试库馆员和管理员共用的模拟初始密码，保留在本机。两者都区分大小写。
3. 选择整个集合，按原顺序运行一轮。集合自动生成本轮数据并传递登录凭证、单号和条码。请勿并行或从中间开始。若登录失败，先核对数据库和初始密码，已有账号不会随新的环境变量重置。
4. 查看 Runner 的 Tests 和 Failed。也可在当前目录用 Newman 运行下方命令。`local.postman_environment.json` 是自行保存在提交目录之外的本地环境文件，包含上述两个变量。不要将它或原始 HTTP 转储打包。

```powershell
newman run .\shuxun.postman_collection.json -e ..\..\..\local.postman_environment.json --reporters cli
```

集合与执行记录可以通过 SHA-256 核对。结果文件保留请求名称、方法、路径模板、HTTP 状态、业务码和断言，省去请求头、密码、令牌和原始响应。

## 3　逐项请求与返回

下表的预期值取自集合中的 HTTP 断言，实测值来自 Newman。每一行的断言数包括 HTTP 检查及该请求的其他检查。

### 账号与模拟书目准备

| 运行步骤 | 方法与路径 | 预期 | 实测 | 业务码 | 通过断言数 |
|---|---|---:|---:|---|---:|
| 01 健康检查 | `GET /api/health` | 200 | 200 | `OK` | 3 |
| 02 馆员登录 | `POST /api/auth/login` | 200 | 200 | `OK` | 2 |
| 03 注册学生A | `POST /api/auth/register` | 200 | 200 | `OK` | 3 |
| 04 学生A登录 | `POST /api/auth/login` | 200 | 200 | `OK` | 2 |
| 05 注册学生B | `POST /api/auth/register` | 200 | 200 | `OK` | 2 |
| 06 学生B登录 | `POST /api/auth/login` | 200 | 200 | `OK` | 2 |
| 07 馆员新增教材 | `POST /api/books` | 200 | 200 | `OK` | 2 |
| 08 登记一个实物副本 | `POST /api/books/{id}/copies` | 200 | 200 | `OK` | 2 |

### 预约、权限、领取、归还和统计

| 运行步骤 | 方法与路径 | 预期 | 实测 | 业务码 | 通过断言数 |
|---|---|---:|---:|---|---:|
| 09 学生提交预约 | `POST /api/reservations` | 200 | 200 | `OK` | 2 |
| 10 学生工作台仅计本人申请 | `GET /api/reservations/summary` | 200 | 200 | `OK` | 3 |
| 11 重复请求返回同一单 | `POST /api/reservations` | 200 | 200 | `OK` | 3 |
| 12 另一学生读取他人单据被拒绝 | `GET /api/reservations/{id}` | 403 | 403 | `FORBIDDEN` | 2 |
| 13 其他学生待办不包含该申请 | `GET /api/reservations/summary` | 200 | 200 | `OK` | 3 |
| 14 学生不能审核 | `POST /api/reservations/{id}/approval` | 403 | 403 | `FORBIDDEN` | 2 |
| 15 未审核直接借出被拒绝 | `POST /api/reservations/{id}/checkout` | 409 | 409 | `BUSINESS_CONFLICT` | 2 |
| 16 馆员审核并占用副本 | `POST /api/reservations/{id}/approval` | 200 | 200 | `OK` | 2 |
| 17 按条码和状态定位待领副本 | `GET /api/reservations` | 200 | 200 | `OK` | 3 |
| 18 现场确认借出 | `POST /api/reservations/{id}/checkout` | 200 | 200 | `OK` | 2 |
| 19 重复借出被拒绝 | `POST /api/reservations/{id}/checkout` | 409 | 409 | `BUSINESS_CONFLICT` | 2 |
| 20 验证借阅状态和应还时间 | `GET /api/reservations/{id}` | 200 | 200 | `OK` | 3 |
| 21 归还验收 | `POST /api/reservations/{id}/return` | 200 | 200 | `OK` | 2 |
| 22 完成归档 | `POST /api/reservations/{id}/archive` | 200 | 200 | `OK` | 2 |
| 23 完整五状态时间线 | `GET /api/reservations/{id}` | 200 | 200 | `OK` | 3 |
| 24 借阅周转率统计 | `GET /api/statistics/turnover` | 200 | 200 | `OK` | 4 |
| 25 学生无权查询全馆统计 | `GET /api/statistics/turnover` | 403 | 403 | `FORBIDDEN` | 3 |

### 遗失、凭证失效和参数校验

| 运行步骤 | 方法与路径 | 预期 | 实测 | 业务码 | 通过断言数 |
|---|---|---:|---:|---|---:|
| 26 再次预约测试异常分支 | `POST /api/reservations` | 200 | 200 | `OK` | 2 |
| 27 异常分支审核 | `POST /api/reservations/{id}/approval` | 200 | 200 | `OK` | 2 |
| 28 异常分支借出 | `POST /api/reservations/{id}/checkout` | 200 | 200 | `OK` | 2 |
| 29 登记遗失 | `POST /api/reservations/{id}/incidents` | 200 | 200 | `OK` | 3 |
| 30 待处理异常出现在工作台 | `GET /api/reservations` | 200 | 200 | `OK` | 3 |
| 31 未处理遗失不能归档 | `POST /api/reservations/{id}/archive` | 409 | 409 | `BUSINESS_CONFLICT` | 2 |
| 32 登记模拟赔偿结果 | `POST /api/incidents/{id}/resolution` | 200 | 200 | `OK` | 2 |
| 33 结清后待办消失 | `GET /api/reservations` | 200 | 200 | `OK` | 3 |
| 34 遗失业务归档 | `POST /api/reservations/{id}/archive` | 200 | 200 | `OK` | 2 |
| 35 赔偿不会恢复遗失库存 | `GET /api/books/{id}/copies` | 200 | 200 | `OK` | 3 |
| 36 无Token不能检索 | `GET /api/books` | 401 | 401 | `UNAUTHENTICATED` | 2 |
| 37 馆员不能管理账号权限 | `GET /api/admin/users` | 403 | 403 | `FORBIDDEN` | 2 |
| 38 馆员无权调阅全局操作日志 | `GET /api/admin/operation-logs` | 403 | 403 | `FORBIDDEN` | 3 |
| 39 无效参数被拒绝 | `POST /api/books` | 400 | 400 | `VALIDATION_ERROR` | 2 |
| 40 缺失统计日期被拒绝 | `GET /api/statistics/trend` | 400 | 400 | `VALIDATION_ERROR` | 2 |
| 41 退出登录 | `POST /api/auth/logout` | 200 | 200 | `OK` | 2 |
| 42 旧Token立即失效 | `GET /api/auth/me` | 401 | 401 | `TOKEN_INVALID` | 2 |

### 分类、课程和馆藏维护

| 运行步骤 | 方法与路径 | 预期 | 实测 | 业务码 | 通过断言数 |
|---|---|---:|---:|---|---:|
| 43 管理员登录 | `POST /api/auth/login` | 200 | 200 | `OK` | 2 |
| 44 查询学生 B 的身份 | `GET /api/auth/me` | 200 | 200 | `OK` | 3 |
| 45 获取借阅规则 | `GET /api/rules` | 200 | 200 | `OK` | 3 |
| 46 管理员新增分类 | `POST /api/categories` | 200 | 200 | `OK` | 2 |
| 47 更新分类名称 | `PUT /api/categories/{id}` | 200 | 200 | `OK` | 2 |
| 48 确认分类更名 | `GET /api/categories` | 200 | 200 | `OK` | 3 |
| 49 新增课程 | `POST /api/courses` | 200 | 200 | `OK` | 2 |
| 50 校验课程列表 | `GET /api/courses` | 200 | 200 | `OK` | 3 |
| 51 修改教材分类与版次 | `PUT /api/books/{id}` | 200 | 200 | `OK` | 3 |
| 52 绑定课程教材 | `POST /api/courses/{id}/books` | 200 | 200 | `OK` | 2 |
| 53 组合筛选课程与分类 | `GET /api/books` | 200 | 200 | `OK` | 3 |
| 54 解除课程教材关联 | `DELETE /api/courses/{id}/books/{bookId}` | 200 | 200 | `OK` | 2 |
| 55 图书下架 | `PATCH /api/books/{id}/availability` | 200 | 200 | `OK` | 2 |
| 56 学生不可见下架书目 | `GET /api/books/{id}` | 404 | 404 | `NOT_FOUND` | 2 |
| 57 图书上架 | `PATCH /api/books/{id}/availability` | 200 | 200 | `OK` | 2 |
| 58 补充维修测试用副本 | `POST /api/books/{id}/copies` | 200 | 200 | `OK` | 2 |
| 59 核对可借副本数量 | `GET /api/books/{id}` | 200 | 200 | `OK` | 3 |

### 驳回、取消、损坏与维修

| 运行步骤 | 方法与路径 | 预期 | 实测 | 业务码 | 通过断言数 |
|---|---|---:|---:|---|---:|
| 60 学生 B 提交待驳回申请 | `POST /api/reservations` | 200 | 200 | `OK` | 3 |
| 61 馆员填写理由并驳回 | `POST /api/reservations/{id}/rejection` | 200 | 200 | `OK` | 2 |
| 62 检查驳回理由 | `GET /api/reservations/{id}` | 200 | 200 | `OK` | 3 |
| 63 学生 B 提交待取消申请 | `POST /api/reservations` | 200 | 200 | `OK` | 3 |
| 64 取消前保留副本 | `POST /api/reservations/{id}/approval` | 200 | 200 | `OK` | 2 |
| 65 学生本人取消待领单 | `POST /api/reservations/{id}/cancellation` | 200 | 200 | `OK` | 2 |
| 66 取消后释放副本 | `GET /api/books/{id}` | 200 | 200 | `OK` | 3 |
| 67 学生 B 提交损坏分支申请 | `POST /api/reservations` | 200 | 200 | `OK` | 3 |
| 68 损坏分支审核 | `POST /api/reservations/{id}/approval` | 200 | 200 | `OK` | 2 |
| 69 损坏分支借出 | `POST /api/reservations/{id}/checkout` | 200 | 200 | `OK` | 2 |
| 70 登记损坏并计算定价的 20% | `POST /api/reservations/{id}/incidents` | 200 | 200 | `OK` | 3 |
| 71 归还时送修 | `POST /api/reservations/{id}/return` | 200 | 200 | `OK` | 2 |
| 72 登记损坏赔偿处理结果 | `POST /api/incidents/{id}/resolution` | 200 | 200 | `OK` | 2 |
| 73 损坏业务归档 | `POST /api/reservations/{id}/archive` | 200 | 200 | `OK` | 2 |
| 74 赔偿结清后仍处于维修状态 | `GET /api/books/{id}/copies` | 200 | 200 | `OK` | 3 |
| 75 维修完成 | `POST /api/copies/{id}/repair-completion` | 200 | 200 | `OK` | 2 |
| 76 维修后可借 | `GET /api/books/{id}` | 200 | 200 | `OK` | 3 |
| 77 报废空闲副本 | `POST /api/copies/{id}/retire` | 200 | 200 | `OK` | 2 |
| 78 核对报废状态 | `GET /api/books/{id}/copies` | 200 | 200 | `OK` | 3 |

### 统计、管理权限和审计

| 运行步骤 | 方法与路径 | 预期 | 实测 | 业务码 | 通过断言数 |
|---|---|---:|---:|---|---:|
| 79 借阅概览 | `GET /api/statistics/overview` | 200 | 200 | `OK` | 3 |
| 80 当日借出趋势 | `GET /api/statistics/trend` | 200 | 200 | `OK` | 3 |
| 81 当日热门排行 | `GET /api/statistics/popular` | 200 | 200 | `OK` | 3 |
| 82 管理员查询本轮学生 | `GET /api/admin/users` | 200 | 200 | `OK` | 3 |
| 83 学生 B 修改密码 | `PUT /api/auth/password` | 200 | 200 | `OK` | 2 |
| 84 改密后旧令牌失效 | `GET /api/auth/me` | 401 | 401 | `TOKEN_INVALID` | 2 |
| 85 用新密码登录 | `POST /api/auth/login` | 200 | 200 | `OK` | 2 |
| 86 管理员停用本轮学生 | `PATCH /api/admin/users/{id}/access` | 200 | 200 | `OK` | 2 |
| 87 停用后拒绝访问 | `GET /api/auth/me` | 401 | 401 | `TOKEN_INVALID` | 2 |
| 88 核对管理审计记录 | `GET /api/admin/operation-logs` | 200 | 200 | `OK` | 3 |

## 4　Java 集成测试

[LibraryIntegrationTest.java](../../backend/src/test/java/edu/campus/shuxun/LibraryIntegrationTest.java) 直接检查 HTTP 行为与数据库结果。并发、事务故障和逾期时间调整在专用测试库完成。本次执行 26 项，全部通过。构建版本及应用启动记录见[构建记录](build-verification.json)。

| 覆盖情形 | 测试方法 | 结果 |
|---|---|---|
| 取消/超时释放副本，拒绝过期借出 | `cancelAndExpiryReleaseReservedCopies` | 通过 |
| 完整五状态主流程与日志 | `fiveStateHappyPathAndTimeline` | 通过 |
| 并发处理同一异常，保留一次结算记录 | `concurrentIncidentResolutionRecordsOneSettlement` | 通过 |
| 审核后账号停用，拒绝借出且库存未变 | `disabledReaderCannotCollectAnApprovedBook` | 通过 |
| 隐藏密码哈希，注册不能指定管理员 | `userViewsDoNotExposeHashesAndRegistrationCannotGrantAdmin` | 通过 |
| 筛选条件、请求类型和响应类型校验 | `incorrectQueryAndMediaTypesReturnClientErrors` | 通过 |
| 等待取书期间出现逾期，归还前禁止继续领取 | `overdueAfterApprovalBlocksCheckoutUntilReturn` | 通过 |
| 同一册重复借出，分类型周转率与独立 SQL 一致 | `turnoverCountsRepeatLoansOncePerCopyInDenominator` | 通过 |
| 统计与数据库核对，日期规则有效 | `statisticsMatchDatabaseAndRejectInvalidDateRange` | 通过 |
| 逾期处罚阻止归档，处理后可归档 | `overdueFeeBlocksArchiveUntilResolved` | 通过 |
| 写日志失败后多表事务完整回滚 | `failureAfterMultiTableWritesRollsBackEverything` | 通过 |
| 并发重试只生成一笔预约和一次操作日志 | `concurrentRetriesReuseOneRequestAndOneLog` | 通过 |
| 超长密码、缺失日期和错误方法返回客户端错误 | `longUnicodePasswordAndMissingDatesAreClientErrors` | 通过 |
| 改密、退出、停用使旧Token失效 | `passwordLogoutAndDisabledAccountInvalidateTokens` | 通过 |
| 双异常按单去重、学生隔离、组合检索和结清移出待办 | `queueDeduplicatesOpenIncidentsAndRestrictsReaders` | 通过 |
| 认证、角色和单据归属保护 | `authenticationRoleAndOwnershipAreEnforced` | 通过 |
| 幂等重放和有效书目唯一约束 | `idempotencyAndActiveBookUniqueness` | 通过 |
| 遗失赔偿完成不恢复实物库存 | `lostCompensationNeverRestoresPhysicalStock` | 通过 |
| 有效数量上限及下架书目限制 | `activeLimitAndDisabledCatalogAreEnforced` | 通过 |
| 参数校验和多条件分页 | `validationAndPaginationRejectInvalidInput` | 通过 |
| 损坏赔偿与实物维修相互独立 | `damagedBookRequiresSeparatePhysicalRepair` | 通过 |
| 两线程竞争最后一本仅一次分配成功 | `concurrentApprovalsCannotDoubleAllocateLastCopy` | 通过 |
| 驳回记录原因，非法状态流转拒绝 | `rejectionHasReasonAndIllegalTransitionIsRejected` | 通过 |
| 并发借出只产生一条借阅 | `concurrentCheckoutCreatesOneLoan` | 通过 |
| 健康接口、OpenAPI及Knife4j可访问 | `healthAndApiDocumentationAreAvailable` | 通过 |
| 课程关联教材的类型一致性 | `textbookCannotBecomeGeneralWhileLinkedToCourse` | 通过 |

## 5　网页维护操作

[课程与教材](screenshots/management-courses.jpg)　·　[手机端课程管理](screenshots/management-mobile-course.jpg)　·　[借出与空闲副本对照](screenshots/management-copy.jpg)

本组使用另一个空库导入相同脚本。学生注册并改密，管理员修改权限、新增分类与课程、关联教材，馆员编辑书目并登记两册。学生按课程预约，馆员审核、借出后检查两册的操作按钮。对空闲副本先取消报废，再确认报废。数据库核对结果见 [management-ui.json](management-ui.json)。本组结果不计入第 3 节的 Newman 请求数。
