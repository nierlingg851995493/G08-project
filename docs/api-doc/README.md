# 书循 · 接口索引

**G08 · T20　｜　36 条路径　｜　42 个 HTTP 操作**

[阅读 Knife4j 导出文档](Knife4j-接口文档.md)　·　[Word 版](Knife4j-接口文档.doc)　·　[OpenAPI 数据](openapi.json)　·　[测试用例与实测记录](../api-test/README.md)

## 1　查阅与调用

2026 年 12 月 18 日运行项目 JAR，在 [Knife4j](http://127.0.0.1:8080/doc.html) 中选择文档管理、离线文档，分别下载 Word、Markdown 和 OpenAPI 文件。三个文件只调整文件名。Word 导出采用 Knife4j 原生的 HTML 兼容格式，使用 WPS 或 Word 打开。Markdown 版可在仓库中直接阅读。OpenAPI 文件用于导入工具，接口路径和请求方法已与 [Springdoc 在线描述](http://127.0.0.1:8080/v3/api-docs) 逐项比对。

同一路径可提供多个操作，例如 GET /api/books 检索书目，POST /api/books 新增书目。按请求方法和路径合计，查询 17 项、提交 19 项、整体更新 3 项、局部更新 2 项、删除 1 项。

1. 先请求 `GET /api/health`，检查 `code` 为 `OK` 且 `data.database` 为 `UP`。
2. 以 `POST /api/auth/login` 提交 JSON 对象，填写 `username` 和 `password`。后续受保护请求使用 `Authorization: Bearer <登录返回的令牌>`。退出、改密或停用后需重新确认账号权限并登录。
3. 学生可请求 `GET /api/books?q=人工智能&page=1&size=12` 查询书目。选定书目后提交 `POST /api/reservations`。以下请求体使用初始数据中的书目 20，另需请求头 `Idempotency-Key`，每次新申请生成一个新键。键为 8 到 64 位字母、数字、下划线或短横线。

```json
{
  "bookId": 20,
  "note": "课程拓展阅读"
}
```

4. 成功时读取 `data.id` 和 `data.status`。新单初始为 `PENDING`。用同一学生、同一键、同一请求内容重试可取回原单。若同一键的内容不同，返回 409。用管理员或馆员账号处理审核和借出，用原学生查询 `GET /api/reservations/{id}` 查看完整时间线。

## 2　分组接口目录

每张表最后一列可直接定位到 [Postman 请求编号](../api-test/README.md)。路径中的 `{id}` 等均必填。其余参数默认来自查询串，`*` 表示必填，`=` 后为缺省值。JSON 对象名及响应名可在导出文件的 `components.schemas` 中查找。成功响应由 `code`、`message` 和有值时的 `data` 组成。

“在校学生”对应 `STUDENT`，“馆员”对应 `LIBRARIAN`，“管理员”对应 `ADMIN`。登录用户受数据归属限制，学生查询列表、摘要、详情和取消申请时只允许操作本人数据。

### 01 认证与账户

| 功能 | 方法与路径 | 权限 | 参数与请求体 | 成功模型 | 测试编号 |
|---|---|---|---|---|---|
| 登录获取 JWT | `POST /api/auth/login` | 公开 | JSON `Login` | `ResultLoginView` | 02, 04, 06, 43, 85 |
| 退出并使该用户全部旧凭证失效 | `POST /api/auth/logout` | 已登录 | — | `ResultVoid` | 41 |
| 获取当前用户 | `GET /api/auth/me` | 已登录 | — | `ResultUserView` | 42, 44, 84, 87 |
| 修改密码并使旧凭证失效 | `PUT /api/auth/password` | 已登录 | JSON `Password` | `ResultVoid` | 83 |
| 注册学生账号 | `POST /api/auth/register` | 公开 | JSON `Register` | `ResultUserView` | 03, 05 |

### 02 书目、馆藏与课程

| 功能 | 方法与路径 | 权限 | 参数与请求体 | 成功模型 | 测试编号 |
|---|---|---|---|---|---|
| 书目多条件分页查询 | `GET /api/books` | 已登录 | `q`、`categoryId`、`kind`、`courseId`、`page=1`、`size=12` | `ResultPageViewBookView` | 36, 53 |
| 新增书目 | `POST /api/books` | 馆员、管理员 | JSON `BookInput` | `ResultBook` | 07, 39 |
| 书目详情及可借副本数量 | `GET /api/books/{id}` | 已登录 | — | `ResultBookView` | 56, 59, 66, 76 |
| 更新书目信息 | `PUT /api/books/{id}` | 馆员、管理员 | JSON `BookInput` | `ResultBook` | 51 |
| 上架或下架书目 | `PATCH /api/books/{id}/availability` | 馆员、管理员 | JSON `Enabled` | `ResultVoid` | 55, 57 |
| 查看馆藏副本与位置 | `GET /api/books/{id}/copies` | 已登录 | — | `ResultListBookCopy` | 35, 74, 78 |
| 登记实物副本 | `POST /api/books/{id}/copies` | 馆员、管理员 | JSON `CopyInput` | `ResultBookCopy` | 08, 58 |
| 查询图书分类 | `GET /api/categories` | 已登录 | — | `ResultListCategory` | 48 |
| 新增图书分类 | `POST /api/categories` | 管理员 | JSON `CategoryInput` | `ResultCategory` | 46 |
| 更新图书分类 | `PUT /api/categories/{id}` | 管理员 | JSON `CategoryInput` | `ResultVoid` | 47 |
| 完成副本维修 | `POST /api/copies/{id}/repair-completion` | 馆员、管理员 | — | `ResultVoid` | 75 |
| 报废空闲副本 | `POST /api/copies/{id}/retire` | 馆员、管理员 | — | `ResultVoid` | 77 |
| 查询课程列表 | `GET /api/courses` | 已登录 | — | `ResultListCourse` | 50 |
| 新增课程 | `POST /api/courses` | 馆员、管理员 | JSON `CourseInput` | `ResultCourse` | 49 |
| 关联课程教材 | `POST /api/courses/{id}/books` | 馆员、管理员 | JSON `LinkBook` | `ResultVoid` | 52 |
| 解除课程教材关联 | `DELETE /api/courses/{id}/books/{bookId}` | 馆员、管理员 | — | `ResultVoid` | 54 |

### 03 预约与借还流程

| 功能 | 方法与路径 | 权限 | 参数与请求体 | 成功模型 | 测试编号 |
|---|---|---|---|---|---|
| 登记异常处理结果（模拟处罚与赔偿） | `POST /api/incidents/{id}/resolution` | 馆员、管理员 | JSON `Resolution` | `ResultVoid` | 32, 72 |
| 关联查询预约、书目、学生与借阅信息 | `GET /api/reservations` | 已登录 | `status`、`q`、`overdue=False`、`unresolved=False`、`page=1`、`size=12` | `ResultPageViewReservationView` | 17, 30, 33 |
| 提交预约（支持幂等键） | `POST /api/reservations` | 在校学生 | `请求头 Idempotency-Key*`、JSON `Reserve` | `ResultReservation` | 09, 11, 26, 60, 63, 67 |
| 按登录身份统计待办单量 | `GET /api/reservations/summary` | 已登录 | — | `ResultQueueSummary` | 10, 13 |
| 预约详情、状态时间线与异常记录 | `GET /api/reservations/{id}` | 已登录 | — | `ResultReservationDetail` | 12, 20, 23, 62 |
| 审核通过并占用副本 | `POST /api/reservations/{id}/approval` | 馆员、管理员 | — | `ResultVoid` | 14, 16, 27, 64, 68 |
| 异常已处理后归档业务单 | `POST /api/reservations/{id}/archive` | 馆员、管理员 | — | `ResultVoid` | 22, 31, 34, 73 |
| 取消待审核或待领取预约 | `POST /api/reservations/{id}/cancellation` | 已登录 | JSON `Remark` | `ResultVoid` | 65 |
| 现场确认借出并创建借阅记录 | `POST /api/reservations/{id}/checkout` | 馆员、管理员 | — | `ResultVoid` | 15, 18, 19, 28, 69 |
| 登记遗失或损坏异常 | `POST /api/reservations/{id}/incidents` | 已登录 | JSON `IncidentInput` | `ResultIncident` | 29, 70 |
| 驳回申请并记录原因 | `POST /api/reservations/{id}/rejection` | 馆员、管理员 | JSON `Remark` | `ResultVoid` | 61 |
| 归还验收并计算模拟逾期处罚 | `POST /api/reservations/{id}/return` | 馆员、管理员 | — | `ResultVoid` | 21, 71 |

### 04 用户与审计管理

| 功能 | 方法与路径 | 权限 | 参数与请求体 | 成功模型 | 测试编号 |
|---|---|---|---|---|---|
| 分页查询关键操作日志 | `GET /api/admin/operation-logs` | 管理员 | `page=1`、`size=20` | `ResultPageViewOperationLog` | 38, 88 |
| 分页查询用户（不含密码哈希） | `GET /api/admin/users` | 管理员 | `q`、`page=1`、`size=20` | `ResultPageViewUserView` | 37, 82 |
| 修改用户角色或账号状态 | `PATCH /api/admin/users/{id}/access` | 管理员 | JSON `UserAccess` | `ResultVoid` | 86 |

### 05 借阅统计

| 功能 | 方法与路径 | 权限 | 参数与请求体 | 成功模型 | 测试编号 |
|---|---|---|---|---|---|
| 实时业务概览 | `GET /api/statistics/overview` | 馆员、管理员 | — | `ResultMapStringObject` | 79 |
| 统计期间热门书目 | `GET /api/statistics/popular` | 馆员、管理员 | `start*`、`end*` | `ResultListMapStringObject` | 81 |
| 按日聚合借阅趋势 | `GET /api/statistics/trend` | 馆员、管理员 | `start*`、`end*` | `ResultListMapStringObject` | 40, 80 |
| 分教材、普通图书与全馆计算借阅周转率 | `GET /api/statistics/turnover` | 馆员、管理员 | `start*`、`end*` | `ResultTurnoverView` | 24, 25 |

### 06 系统状态与规则

| 功能 | 方法与路径 | 权限 | 参数与请求体 | 成功模型 | 测试编号 |
|---|---|---|---|---|---|
| 数据库连通性健康检查 | `GET /api/health` | 公开 | — | `ResultMapStringString` | 01 |
| 查看当前借阅规则 | `GET /api/rules` | 已登录 | — | `ResultMapStringObject` | 45 |

## 3　请求体字段速查

下表根据导出的 JSON 模型列出必填项。业务上的附加限制以服务层检查为准。驳回、取消与异常处理需要填写 `remark`。登记遗失或损坏需提供 `type` 与 `reason`。日期区间统计使用 `yyyy-MM-dd`，包含起止两天。

| JSON 对象 | 必填字段 | 其他字段 |
|---|---|---|
| `BookInput` | `author`、`categoryId`、`edition`、`isbn`、`kind`、`price`、`publisher`、`title` | `description` |
| `CategoryInput` | `name` | — |
| `CopyInput` | `barcode`、`location` | — |
| `CourseInput` | `code`、`major`、`name`、`semester` | — |
| `Enabled` | `enabled` | — |
| `IncidentInput` | `reason`、`type` | — |
| `LinkBook` | `bookId` | — |
| `Login` | `password`、`username` | — |
| `Password` | `newPassword`、`oldPassword` | — |
| `Register` | `displayName`、`password`、`username` | — |
| `Remark` | `remark` | — |
| `Reserve` | `bookId` | `note` |
| `Resolution` | `remark` | — |
| `UserAccess` | `enabled`、`role` | — |

## 4　响应状态与业务码

| HTTP | code | 含义 |
|---|---|---|
| 200 | OK | 成功，包括幂等重放 |
| 400 | VALIDATION_ERROR / INVALID_REQUEST_KEY / INVALID_DATE_RANGE / PASSWORD_TOO_LONG / PASSWORD_MISMATCH | 参数或输入规则错误 |
| 401 | UNAUTHENTICATED / TOKEN_INVALID / LOGIN_FAILED | 未认证、登录或凭证失效 |
| 403 | FORBIDDEN | 角色或归属权限不满足 |
| 404 | NOT_FOUND | 记录或资源不存在 |
| 405 | METHOD_NOT_ALLOWED | HTTP 方法不支持 |
| 406 | 无响应体 | 客户端指定的响应格式不可用 |
| 415 | UNSUPPORTED_MEDIA_TYPE | 请求体应使用 application/json |
| 409 | BUSINESS_CONFLICT / DATA_CONFLICT / CONCURRENT_CONFLICT | 状态、库存、幂等、唯一约束或并发冲突 |
| 500 | SYSTEM_ERROR | 系统错误，返回追踪号，不泄露 SQL 或堆栈 |
| 503 | UNAVAILABLE | 数据库健康检查失败 |

[请求校验规则](../../backend/src/main/java/edu/campus/shuxun/dto/Requests.java)　·　[异常处理](../../backend/src/main/java/edu/campus/shuxun/common/GlobalExceptionHandler.java)
