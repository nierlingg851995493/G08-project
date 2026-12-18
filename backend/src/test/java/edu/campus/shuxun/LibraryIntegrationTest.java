package edu.campus.shuxun;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.campus.shuxun.service.AuditService;
import edu.campus.shuxun.service.CirculationService;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Real MySQL 8 integration tests. Use a dedicated database initialized by schema.sql and seed.sql.
 */
@ActiveProfiles("test")
@EnabledIf(value = "testDatabaseConfigured", disabledReason = "需要配置独立的 MySQL 测试库 TEST_DB_URL")
@SpringBootTest(
    properties = {"app.expiry-initial-delay-ms=3600000", "spring.datasource.url=${TEST_DB_URL}"})
@AutoConfigureMockMvc
class LibraryIntegrationTest {
  // 只有显式提供测试库配置时才创建测试上下文，日常打包无需连接业务库。
  static boolean testDatabaseConfigured() {
    return System.getenv("TEST_DB_URL") != null
        || Files.isRegularFile(Path.of(System.getProperty("user.home"), ".shuxun", "test.properties"));
  }

  @Value("${app.demo-password}")
  String demoPassword;

  @Autowired MockMvc mvc;
  @Autowired ObjectMapper json;
  @Autowired JdbcTemplate db;
  @Autowired CirculationService circulation;
  @MockitoSpyBean AuditService audit;
  String staff, admin;

  record Account(long id, String username, String password, String token) {}

  String random() {
    return UUID.randomUUID().toString().replace("-", "");
  }

  @BeforeEach
  void loginStaff() throws Exception {
    assertTrue(
        db.queryForObject("SELECT DATABASE()", String.class).contains("test"),
        "Integration tests require a dedicated test database");
    staff = login("librarian_demo", demoPassword);
    admin = login("admin_demo", demoPassword);
  }

  MvcResult send(MockHttpServletRequestBuilder r, String token, Object body) throws Exception {
    if (token != null) r.header("Authorization", "Bearer " + token);
    if (body != null) r.contentType("application/json").content(json.writeValueAsBytes(body));
    return mvc.perform(r).andReturn();
  }

  JsonNode data(MvcResult r, int status) throws Exception {
    assertEquals(
        status,
        r.getResponse().getStatus(),
        () ->
            "Unexpected HTTP status: "
                + new String(
                    r.getResponse().getContentAsByteArray(),
                    java.nio.charset.StandardCharsets.UTF_8));
    return json.readTree(r.getResponse().getContentAsByteArray()).path("data");
  }

  String login(String name, String password) throws Exception {
    return data(
            send(post("/api/auth/login"), null, Map.of("username", name, "password", password)),
            200)
        .path("token")
        .asText();
  }

  Account account() throws Exception {
    String name = "test_" + random().substring(0, 16), password = random();
    long id =
        data(
                send(
                    post("/api/auth/register"),
                    null,
                    Map.of("username", name, "password", password, "displayName", "测试学生（模拟）")),
                200)
            .path("id")
            .asLong();
    return new Account(id, name, password, login(name, password));
  }

  long book() throws Exception {
    long id =
        data(
                send(
                    post("/api/books"),
                    staff,
                    Map.of(
                        "categoryId",
                        1,
                        "isbn",
                        "TEST-" + random().substring(0, 12),
                        "title",
                        "并发测试教材",
                        "author",
                        "测试编写组",
                        "publisher",
                        "模拟出版社",
                        "edition",
                        "第1版",
                        "kind",
                        "TEXTBOOK",
                        "price",
                        50)),
                200)
            .path("id")
            .asLong();
    data(
        send(
            post("/api/books/" + id + "/copies"),
            staff,
            Map.of("barcode", "T-" + random(), "location", "测试书架")),
        200);
    return id;
  }

  long reserve(Account a, long book) throws Exception {
    return reserve(a, book, random());
  }

  long reserve(Account a, long book, String key) throws Exception {
    return data(
            send(
                post("/api/reservations").header("Idempotency-Key", key),
                a.token,
                Map.of("bookId", book, "note", "集成测试")),
            200)
        .path("id")
        .asLong();
  }

  void action(long id, String action) throws Exception {
    data(send(post("/api/reservations/" + id + "/" + action), staff, null), 200);
  }

  String status(long id) {
    return db.queryForObject("SELECT status FROM reservation WHERE id=?", String.class, id);
  }

  String copyStatus(long book) {
    return db.queryForObject("SELECT status FROM book_copy WHERE book_id=?", String.class, book);
  }

  void borrow(long id) throws Exception {
    action(id, "approval");
    action(id, "checkout");
  }

  @Test
  void healthAndApiDocumentationAreAvailable() throws Exception {
    assertEquals("UP", data(send(get("/api/health"), null, null), 200).path("status").asText());
    MvcResult r = send(get("/v3/api-docs"), null, null);
    assertEquals(200, r.getResponse().getStatus());
    JsonNode paths = json.readTree(r.getResponse().getContentAsByteArray()).path("paths");
    int methods = 0;
    for (JsonNode p : paths) methods += p.size();
    assertTrue(methods >= 25);
    assertEquals(200, send(get("/doc.html"), null, null).getResponse().getStatus());
  }

  @Test
  void authenticationRoleAndOwnershipAreEnforced() throws Exception {
    Account a = account(), b = account();
    long id = reserve(a, book());
    assertEquals(401, send(get("/api/books"), null, null).getResponse().getStatus());
    assertEquals(401, send(get("/api/books"), "invalid-token", null).getResponse().getStatus());
    assertEquals(
        403, send(get("/api/reservations/" + id), b.token, null).getResponse().getStatus());
    assertEquals(
        403,
        send(post("/api/reservations/" + id + "/cancellation"), b.token, Map.of("remark", "尝试越权"))
            .getResponse()
            .getStatus());
    assertEquals(
        403,
        send(post("/api/reservations/" + id + "/approval"), a.token, null)
            .getResponse()
            .getStatus());
    assertEquals(403, send(get("/api/admin/users"), staff, null).getResponse().getStatus());
    assertEquals(0, data(send(get("/api/reservations"), b.token, null), 200).path("total").asInt());
  }

  @Test
  void validationAndPaginationRejectInvalidInput() throws Exception {
    Account a = account();
    assertEquals(400, send(get("/api/books?size=101"), a.token, null).getResponse().getStatus());
    assertEquals(
        400, send(post("/api/books"), staff, Map.of("title", "")).getResponse().getStatus());
    assertEquals(
        400,
        send(
                post("/api/reservations").header("Idempotency-Key", "bad"),
                a.token,
                Map.of("bookId", 1))
            .getResponse()
            .getStatus());
    assertEquals(
        400,
        send(post("/api/reservations"), a.token, Map.of("bookId", 1)).getResponse().getStatus());
    JsonNode page =
        data(
            send(get("/api/books?kind=TEXTBOOK&courseId=1&q=Java&page=1&size=2"), a.token, null),
            200);
    assertEquals(1, page.path("total").asInt());
    assertEquals(1, page.path("records").get(0).path("id").asInt());
  }

  @Test
  void fiveStateHappyPathAndTimeline() throws Exception {
    Account a = account();
    long b = book(), id = reserve(a, b);
    assertEquals("PENDING", status(id));
    action(id, "approval");
    assertEquals("RESERVED", copyStatus(b));
    assertEquals("READY", status(id));
    action(id, "checkout");
    assertEquals("ON_LOAN", copyStatus(b));
    assertEquals("BORROWED", status(id));
    action(id, "return");
    assertEquals("AVAILABLE", copyStatus(b));
    assertEquals("RETURNED", status(id));
    action(id, "archive");
    assertEquals("ARCHIVED", status(id));
    JsonNode d = data(send(get("/api/reservations/" + id), a.token, null), 200);
    assertEquals(5, d.path("timeline").size());
    assertTrue(d.path("reservation").hasNonNull("returnedAt"));
    assertEquals(
        409,
        send(post("/api/reservations/" + id + "/checkout"), staff, null).getResponse().getStatus());
  }

  @Test
  void idempotencyAndActiveBookUniqueness() throws Exception {
    Account a = account();
    long b = book();
    String key = random();
    long id = reserve(a, b, key);
    assertEquals(id, reserve(a, b, key));
    assertEquals(
        1,
        db.queryForObject(
            "SELECT COUNT(*) FROM status_log WHERE reservation_id=?", Integer.class, id));
    assertEquals(
        409,
        send(
                post("/api/reservations").header("Idempotency-Key", random()),
                a.token,
                Map.of("bookId", b))
            .getResponse()
            .getStatus());
    assertEquals(
        409,
        send(
                post("/api/reservations").header("Idempotency-Key", key),
                a.token,
                Map.of("bookId", b, "note", "不同请求"))
            .getResponse()
            .getStatus());
  }

  @Test
  void concurrentApprovalsCannotDoubleAllocateLastCopy() throws Exception {
    long b = book(), a = reserve(account(), b), c = reserve(account(), b);
    List<Integer> codes =
        race(
            () ->
                send(post("/api/reservations/" + a + "/approval"), staff, null)
                    .getResponse()
                    .getStatus(),
            () ->
                send(post("/api/reservations/" + c + "/approval"), staff, null)
                    .getResponse()
                    .getStatus());
    assertEquals(List.of(200, 409), codes.stream().sorted().toList());
    assertEquals(
        1,
        db.queryForObject(
            "SELECT COUNT(*) FROM reservation WHERE book_id=? AND status='READY'",
            Integer.class,
            b));
    assertEquals("RESERVED", copyStatus(b));
  }

  List<Integer> race(Callable<Integer> a, Callable<Integer> b) throws Exception {
    try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
      CountDownLatch start = new CountDownLatch(1);
      Future<Integer> x =
          pool.submit(
              () -> {
                start.await();
                return a.call();
              });
      Future<Integer> y =
          pool.submit(
              () -> {
                start.await();
                return b.call();
              });
      start.countDown();
      return List.of(x.get(20, TimeUnit.SECONDS), y.get(20, TimeUnit.SECONDS));
    }
  }

  @Test
  void concurrentCheckoutCreatesOneLoan() throws Exception {
    long id = reserve(account(), book());
    action(id, "approval");
    Callable<Integer> run =
        () ->
            send(post("/api/reservations/" + id + "/checkout"), staff, null)
                .getResponse()
                .getStatus();
    assertEquals(List.of(200, 409), race(run, run).stream().sorted().toList());
    assertEquals(
        1,
        db.queryForObject(
            "SELECT COUNT(*) FROM borrow_record WHERE reservation_id=?", Integer.class, id));
  }

  @Test
  void failureAfterMultiTableWritesRollsBackEverything() throws Exception {
    long b = book(), id = reserve(account(), b);
    action(id, "approval");
    doThrow(new IllegalStateException("injected audit failure"))
        .when(audit)
        .status(eq(id), eq("READY"), eq("BORROWED"), anyLong(), anyString());
    assertEquals(
        500,
        send(post("/api/reservations/" + id + "/checkout"), staff, null).getResponse().getStatus());
    assertEquals("READY", status(id));
    assertEquals("RESERVED", copyStatus(b));
    assertEquals(
        0,
        db.queryForObject(
            "SELECT COUNT(*) FROM borrow_record WHERE reservation_id=?", Integer.class, id));
    assertEquals(
        2,
        db.queryForObject(
            "SELECT COUNT(*) FROM status_log WHERE reservation_id=?", Integer.class, id));
  }

  @Test
  void cancelAndExpiryReleaseReservedCopies() throws Exception {
    Account a = account();
    long b = book(), id = reserve(a, b);
    action(id, "approval");
    data(
        send(post("/api/reservations/" + id + "/cancellation"), a.token, Map.of("remark", "取消测试")),
        200);
    assertEquals("CANCELLED", status(id));
    assertEquals("AVAILABLE", copyStatus(b));
    long second = reserve(a, b);
    action(second, "approval");
    db.update(
        "UPDATE reservation SET pickup_deadline=DATE_SUB(NOW(),INTERVAL 1 HOUR) WHERE id=?",
        second);
    assertEquals(
        409,
        send(post("/api/reservations/" + second + "/checkout"), staff, null)
            .getResponse()
            .getStatus());
    assertTrue(circulation.expire(second));
    assertFalse(circulation.expire(second));
    assertEquals("EXPIRED", status(second));
    assertEquals("AVAILABLE", copyStatus(b));
  }

  @Test
  void rejectionHasReasonAndIllegalTransitionIsRejected() throws Exception {
    long id = reserve(account(), book());
    assertEquals(
        409,
        send(post("/api/reservations/" + id + "/return"), staff, null).getResponse().getStatus());
    data(
        send(
            post("/api/reservations/" + id + "/rejection"), staff, Map.of("remark", "不满足借阅条件（模拟）")),
        200);
    assertEquals("REJECTED", status(id));
    assertEquals(
        2,
        db.queryForObject(
            "SELECT COUNT(*) FROM status_log WHERE reservation_id=?", Integer.class, id));
  }

  @Test
  void overdueFeeBlocksArchiveUntilResolved() throws Exception {
    Account a = account();
    long id = reserve(a, book());
    borrow(id);
    db.update(
        "UPDATE borrow_record SET borrowed_at=DATE_SUB(NOW(),INTERVAL 40"
            + " DAY),due_at=DATE_SUB(NOW(),INTERVAL 2 DAY) WHERE reservation_id=?",
        id);
    assertEquals(
        409,
        send(
                post("/api/reservations").header("Idempotency-Key", random()),
                a.token,
                Map.of("bookId", 1))
            .getResponse()
            .getStatus());
    action(id, "return");
    assertEquals(
        409,
        send(post("/api/reservations/" + id + "/archive"), staff, null).getResponse().getStatus());
    long incident =
        db.queryForObject(
            "SELECT id FROM incident_record WHERE reservation_id=? AND type='OVERDUE'",
            Long.class,
            id);
    assertTrue(
        db.queryForObject("SELECT amount FROM incident_record WHERE id=?", Double.class, incident)
            >= 1.0);
    data(
        send(post("/api/incidents/" + incident + "/resolution"), staff, Map.of("remark", "模拟处罚完成")),
        200);
    action(id, "archive");
  }

  @Test
  void lostCompensationNeverRestoresPhysicalStock() throws Exception {
    Account a = account();
    long b = book(), id = reserve(a, b);
    borrow(id);
    long incident =
        data(
                send(
                    post("/api/reservations/" + id + "/incidents"),
                    a.token,
                    Map.of("type", "LOST", "reason", "模拟遗失")),
                200)
            .path("id")
            .asLong();
    assertEquals("LOST_PENDING", status(id));
    assertEquals("LOST", copyStatus(b));
    assertEquals(
        409,
        send(post("/api/reservations/" + id + "/archive"), staff, null).getResponse().getStatus());
    data(
        send(post("/api/incidents/" + incident + "/resolution"), staff, Map.of("remark", "模拟赔偿登记")),
        200);
    action(id, "archive");
    assertEquals("LOST", copyStatus(b));
    assertNull(
        db.queryForObject(
            "SELECT returned_at FROM borrow_record WHERE reservation_id=?", String.class, id));
  }

  @Test
  void damagedBookRequiresSeparatePhysicalRepair() throws Exception {
    Account a = account();
    long b = book(), id = reserve(a, b);
    borrow(id);
    long incident =
        data(
                send(
                    post("/api/reservations/" + id + "/incidents"),
                    staff,
                    Map.of("type", "DAMAGE", "reason", "模拟损坏")),
                200)
            .path("id")
            .asLong();
    action(id, "return");
    assertEquals("REPAIR", copyStatus(b));
    data(
        send(post("/api/incidents/" + incident + "/resolution"), staff, Map.of("remark", "模拟赔偿登记")),
        200);
    action(id, "archive");
    assertEquals("REPAIR", copyStatus(b));
    long copy = db.queryForObject("SELECT id FROM book_copy WHERE book_id=?", Long.class, b);
    data(send(post("/api/copies/" + copy + "/repair-completion"), staff, null), 200);
    assertEquals("AVAILABLE", copyStatus(b));
  }

  @Test
  void passwordLogoutAndDisabledAccountInvalidateTokens() throws Exception {
    Account a = account();
    String next = random();
    data(
        send(
            put("/api/auth/password"),
            a.token,
            Map.of("oldPassword", a.password, "newPassword", next)),
        200);
    assertEquals(401, send(get("/api/auth/me"), a.token, null).getResponse().getStatus());
    String current = login(a.username, next);
    data(send(post("/api/auth/logout"), current, null), 200);
    assertEquals(401, send(get("/api/auth/me"), current, null).getResponse().getStatus());
    String last = login(a.username, next);
    data(
        send(
            patch("/api/admin/users/" + a.id + "/access"),
            admin,
            Map.of("role", "STUDENT", "enabled", false)),
        200);
    assertEquals(401, send(get("/api/auth/me"), last, null).getResponse().getStatus());
  }

  @Test
  void userViewsDoNotExposeHashesAndRegistrationCannotGrantAdmin() throws Exception {
    String user = "test_" + random().substring(0, 16), password = random();
    JsonNode r =
        data(
            send(
                post("/api/auth/register"),
                null,
                Map.of(
                    "username",
                    user,
                    "password",
                    password,
                    "displayName",
                    "模拟用户",
                    "role",
                    "ADMIN")),
            200);
    assertEquals("STUDENT", r.path("role").asText());
    assertFalse(r.has("passwordHash"));
    MvcResult users = send(get("/api/admin/users"), admin, null);
    assertEquals(200, users.getResponse().getStatus());
    assertFalse(users.getResponse().getContentAsString().contains("passwordHash"));
    assertTrue(
        db.queryForObject("SELECT password_hash FROM sys_user WHERE username=?", String.class, user)
            .startsWith("$2"));
  }

  @Test
  void concurrentIncidentResolutionRecordsOneSettlement() throws Exception {
    Account reader = account();
    long reservationId = reserve(reader, book());
    borrow(reservationId);
    long incidentId =
        data(
                send(
                    post("/api/reservations/" + reservationId + "/incidents"),
                    reader.token,
                    Map.of("type", "LOST", "reason", "模拟遗失")),
                200)
            .path("id")
            .asLong();
    var endpoint = "/api/incidents/" + incidentId + "/resolution";
    var codes =
        race(
            () -> send(post(endpoint), staff, Map.of("remark", "馆员确认")).getResponse().getStatus(),
            () -> send(post(endpoint), admin, Map.of("remark", "管理员确认")).getResponse().getStatus());
    assertEquals(List.of(200, 409), codes.stream().sorted().toList());
    assertEquals(
        codes.get(0) == 200 ? "馆员确认" : "管理员确认",
        db.queryForObject(
            "SELECT resolution FROM incident_record WHERE id=?", String.class, incidentId));
    assertEquals(
        1,
        db.queryForObject(
            "SELECT COUNT(*) FROM operation_log WHERE action='RESOLVE_INCIDENT' AND target_id=?",
            Integer.class,
            incidentId));
    action(reservationId, "archive");
  }

  @Test
  void statisticsMatchDatabaseAndRejectInvalidDateRange() throws Exception {
    String date = java.time.LocalDate.now(java.time.ZoneId.of("Asia/Shanghai")).toString();
    JsonNode r =
        data(
            send(get("/api/statistics/turnover?start=" + date + "&end=" + date), staff, null), 200);
    assertEquals(
        db.queryForObject(
            "SELECT COUNT(*) FROM borrow_record WHERE DATE(borrowed_at)=CURRENT_DATE()",
            Integer.class),
        r.path("borrowCount").asInt());
    assertEquals(
        db.queryForObject(
            "SELECT COUNT(*) FROM book_copy WHERE status IN"
                + " ('AVAILABLE','RESERVED','ON_LOAN','REPAIR')",
            Integer.class),
        r.path("currentCirculatingCopies").asInt());
    data(send(get("/api/statistics/popular?start=" + date + "&end=" + date), staff, null), 200);
    assertEquals(
        400,
        send(get("/api/statistics/trend?start=2026-12-02&end=2026-12-01"), staff, null)
            .getResponse()
            .getStatus());
  }

  @Test
  void activeLimitAndDisabledCatalogAreEnforced() throws Exception {
    Account a = account();
    for (int i = 0; i < 5; i++) reserve(a, book());
    long sixth = book();
    assertEquals(
        409,
        send(
                post("/api/reservations").header("Idempotency-Key", random()),
                a.token,
                Map.of("bookId", sixth))
            .getResponse()
            .getStatus());
    data(
        send(patch("/api/books/" + sixth + "/availability"), staff, Map.of("enabled", false)), 200);
    Account other = account();
    assertEquals(
        404, send(get("/api/books/" + sixth), other.token, null).getResponse().getStatus());
    assertEquals(
        409,
        send(
                post("/api/reservations").header("Idempotency-Key", random()),
                other.token,
                Map.of("bookId", sixth))
            .getResponse()
            .getStatus());
  }

  @Test
  void longUnicodePasswordAndMissingDatesAreClientErrors() throws Exception {
    assertEquals(
        400,
        send(
                post("/api/auth/register"),
                null,
                Map.of(
                    "username",
                    "test_" + random().substring(0, 12),
                    "password",
                    "密".repeat(30),
                    "displayName",
                    "模拟用户"))
            .getResponse()
            .getStatus());
    assertEquals(400, send(get("/api/statistics/trend"), staff, null).getResponse().getStatus());
    assertEquals(405, send(put("/api/auth/me"), staff, null).getResponse().getStatus());
  }

  @Test
  void disabledReaderCannotCollectAnApprovedBook() throws Exception {
    Account reader = account();
    long bookId = book(), id = reserve(reader, bookId);
    action(id, "approval");
    data(
        send(
            patch("/api/admin/users/" + reader.id + "/access"),
            admin,
            Map.of("role", "STUDENT", "enabled", false)),
        200);
    data(send(post("/api/reservations/" + id + "/checkout"), staff, null), 409);
    assertEquals("READY", status(id));
    assertEquals("RESERVED", copyStatus(bookId));
    assertEquals(
        0,
        db.queryForObject(
            "SELECT COUNT(*) FROM borrow_record WHERE reservation_id=?", Integer.class, id));
    data(
        send(
            post("/api/reservations/" + id + "/cancellation"),
            staff,
            Map.of("remark", "账号暂停，撤销占用")),
        200);
    assertEquals("AVAILABLE", copyStatus(bookId));
  }

  @Test
  void overdueAfterApprovalBlocksCheckoutUntilReturn() throws Exception {
    Account reader = account();
    long first = reserve(reader, book()), second = reserve(reader, book());
    borrow(first);
    action(second, "approval");
    markOverdue(first);
    data(send(post("/api/reservations/" + second + "/checkout"), staff, null), 409);
    assertEquals("READY", status(second));
    JsonNode summary = data(send(get("/api/reservations/summary"), reader.token, null), 200);
    assertEquals(1, summary.path("ready").asInt());
    assertEquals(1, summary.path("overdue").asInt());
    action(first, "return");
    action(second, "checkout");
  }

  private void markOverdue(long id) {
    db.update(
        "UPDATE borrow_record SET borrowed_at=DATE_SUB(NOW(),INTERVAL 31 DAY),"
            + " due_at=DATE_SUB(NOW(),INTERVAL 2 HOUR) WHERE reservation_id=?",
        id);
  }

  @Test
  void queueDeduplicatesOpenIncidentsAndRestrictsReaders() throws Exception {
    Account owner = account(), other = account();
    long id = reserve(owner, book());
    borrow(id);
    markOverdue(id);
    data(
        send(
            post("/api/reservations/" + id + "/incidents"),
            owner.token,
            Map.of("type", "LOST", "reason", "归还前遗失")),
        200);
    String endpoint = "/api/reservations?unresolved=true&q=SX-" + String.format("%06d", id);
    JsonNode result = data(send(get(endpoint), staff, null), 200);
    assertEquals(1, result.path("total").asInt());
    JsonNode row = result.path("records").get(0);
    assertEquals(2, row.path("openIncidents").asInt());
    assertEquals("测试书架", row.path("location").asText());
    String search =
        "/api/reservations?unresolved=true&status=LOST_PENDING&q=" + row.path("barcode").asText();
    assertEquals(1, data(send(get(search), owner.token, null), 200).path("total").asInt());
    assertEquals(0, data(send(get(search), other.token, null), 200).path("total").asInt());
    String summary = "/api/reservations/summary";
    assertEquals(1, data(send(get(summary), owner.token, null), 200).path("unresolved").asInt());
    assertEquals(0, data(send(get(summary), other.token, null), 200).path("unresolved").asInt());
    for (long incident :
        db.queryForList("SELECT id FROM incident_record WHERE reservation_id=?", Long.class, id)) {
      data(
          send(post("/api/incidents/" + incident + "/resolution"), staff, Map.of("remark", "处理完毕")),
          200);
    }
    assertEquals(0, data(send(get(endpoint), staff, null), 200).path("total").asInt());
    action(id, "archive");
  }

  @Test
  void concurrentRetriesReuseOneRequestAndOneLog() throws Exception {
    Account a = account();
    long bookId = book();
    String key = random();
    Callable<Integer> request = () -> Math.toIntExact(reserve(a, bookId, key));
    var ids = race(request, request);
    assertEquals(ids.getFirst(), ids.getLast());
    assertEquals(
        1,
        db.queryForObject(
            "SELECT COUNT(*) FROM status_log WHERE reservation_id=?",
            Integer.class,
            ids.getFirst()));
    assertEquals(
        1,
        db.queryForObject(
            "SELECT COUNT(*) FROM operation_log WHERE action='STATE_PENDING' AND target_id=?",
            Integer.class,
            ids.getFirst()));
  }

  @Test
  void turnoverCountsRepeatLoansOncePerCopyInDenominator() throws Exception {
    Account reader = account();
    long bookId = book();
    for (int round = 0; round < 2; round++) {
      long id = reserve(reader, bookId);
      borrow(id);
      action(id, "return");
      action(id, "archive");
    }
    String day = db.queryForObject("SELECT CURRENT_DATE()", String.class);
    String endpoint = "/api/statistics/turnover?start=" + day + "&end=" + day;
    data(send(get(endpoint), reader.token, null), 403);
    JsonNode result = data(send(get(endpoint), staff, null), 200);
    assertEquals(2, result.path("byKind").size());
    long allLoans = 0, allStock = 0;
    for (JsonNode group : result.path("byKind")) {
      String kind = group.path("kind").asText();
      long loans =
          db.queryForObject(
              "SELECT COUNT(*) FROM borrow_record br JOIN reservation r ON r.id=br.reservation_id"
                  + " JOIN book b ON b.id=r.book_id WHERE DATE(br.borrowed_at)=? AND b.kind=?",
              Long.class,
              day,
              kind);
      long copies =
          db.queryForObject(
              "SELECT COUNT(*) FROM book_copy c JOIN book b ON b.id=c.book_id WHERE b.kind=? AND"
                  + " c.status NOT IN ('LOST','RETIRED')",
              Long.class,
              kind);
      assertEquals(loans, group.path("borrowCount").asLong());
      assertEquals(copies, group.path("currentCirculatingCopies").asLong());
      assertEquals((double) loans / copies, group.path("turnover").asDouble(), 0.000051);
      allLoans += loans;
      allStock += copies;
    }
    assertEquals(allLoans, result.path("borrowCount").asLong());
    assertEquals(allStock, result.path("currentCirculatingCopies").asLong());
  }

  @Test
  void incorrectQueryAndMediaTypesReturnClientErrors() throws Exception {
    data(send(get("/api/books?kind=MISSING"), staff, null), 400);
    data(send(get("/api/books?categoryId=-1"), staff, null), 400);
    data(send(get("/api/reservations?status=INVALID"), staff, null), 400);
    data(
        send(post("/api/auth/login").contentType("text/plain").content("invalid"), null, null),
        415);
    assertEquals(
        406,
        send(get("/api/books").accept("application/xml"), staff, null).getResponse().getStatus());
  }

  @Test
  void textbookCannotBecomeGeneralWhileLinkedToCourse() throws Exception {
    long b = book();
    data(send(post("/api/courses/1/books"), staff, Map.of("bookId", b)), 200);
    Map<String, Object> d =
        Map.of(
            "categoryId",
            1,
            "isbn",
            "TEST-" + random().substring(0, 12),
            "title",
            "课程关联测试",
            "author",
            "模拟编写组",
            "publisher",
            "模拟出版社",
            "edition",
            "第1版",
            "kind",
            "GENERAL",
            "price",
            50);
    assertEquals(409, send(put("/api/books/" + b), staff, d).getResponse().getStatus());
    data(send(delete("/api/courses/1/books/" + b), staff, null), 200);
    data(send(put("/api/books/" + b), staff, d), 200);
  }
}
