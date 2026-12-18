package edu.campus.shuxun.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import edu.campus.shuxun.common.*;
import edu.campus.shuxun.config.LoanRules;
import edu.campus.shuxun.dto.Requests.*;
import edu.campus.shuxun.entity.*;
import edu.campus.shuxun.mapper.*;
import edu.campus.shuxun.security.CurrentUser;
import edu.campus.shuxun.vo.Views.*;
import java.math.*;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CirculationService {
  private final ReservationMapper reservations;
  private final BorrowRecordMapper loans;
  private final IncidentMapper incidents;
  private final StatusLogMapper logs;
  private final BusinessMapper business;
  private final AuditService audit;
  private final BookMapper books;
  private final Clock clock;

  private final LoanRules rules;

  private static final List<String> ACTIVE =
      List.of("PENDING", "READY", "BORROWED", "LOST_PENDING");

  private LocalDateTime now() {
    // MySQL DATETIME 精确到秒，使逾期判定、展示和入库时间保持一致。
    return LocalDateTime.now(clock).withNano(0);
  }

  private Reservation locked(Long id) {
    Reservation r = business.lockReservation(id);
    if (r == null) throw BizException.notFound();
    CurrentUser.owner(r.getUserId());
    return r;
  }

  private void require(Reservation r, String... allowed) {
    if (!Arrays.asList(allowed).contains(r.getStatus()))
      throw BizException.conflict("当前状态 " + r.getStatus() + " 不允许此操作");
  }

  private void copy(Long id, String from, String to) {
    if (business.changeCopy(id, from, to) != 1) throw BizException.conflict("副本状态冲突，请刷新后重试");
  }

  private void move(Reservation r, String next, Long actor, String remark) {
    // 状态与日志共用调用方事务，写日志失败也会撤销本次库存变更。
    String old = r.getStatus();
    r.setStatus(next);
    r.setUpdatedAt(now());
    if (reservations.update(
            r, new UpdateWrapper<Reservation>().eq("id", r.getId()).eq("status", old))
        != 1) throw BizException.conflict("业务单已被其他操作修改");
    audit.status(r.getId(), old, next, actor, remark);
    audit.operation(actor, "STATE_" + next, "reservation", r.getId(), remark);
  }

  private Long readerScope() {
    return CurrentUser.student() ? CurrentUser.id() : null;
  }

  public QueueSummary summary() {
    return business.summary(readerScope(), now());
  }

  @Transactional(readOnly = true)
  public PageView<ReservationView> list(
      String status, String q, boolean overdue, boolean unresolved, int page, int size) {
    var query =
        new BusinessMapper.ReservationQuery(
            readerScope(),
            status,
            q == null ? null : q.strip(),
            overdue,
            unresolved,
            now(),
            (page - 1) * size,
            size);
    return new PageView<>(
        business.reservationCount(query), page, size, business.reservations(query));
  }

  @Transactional(readOnly = true)
  public ReservationDetail detail(Long id) {
    ReservationView r = business.reservation(id, now());
    if (r == null) throw BizException.notFound();
    CurrentUser.owner(r.getUserId());
    return new ReservationDetail(
        r,
        logs.selectList(new QueryWrapper<StatusLog>().eq("reservation_id", id).orderByAsc("id")),
        incidents.selectList(
            new QueryWrapper<Incident>().eq("reservation_id", id).orderByAsc("id")));
  }

  @Transactional
  public Reservation create(Reserve d, String key) {
    if (key == null || !key.matches("[A-Za-z0-9_-]{8,64}"))
      throw new BizException(400, "INVALID_REQUEST_KEY", "Idempotency-Key 须为8至64位字母、数字、下划线或短横线");
    Long uid = CurrentUser.id();
    // 同一读者的预约按顺序检查限额。锁定后复查账号，避免请求等待期间权限已变更。
    lockReader(uid);
    Reservation existing =
        reservations.selectOne(
            new QueryWrapper<Reservation>().eq("user_id", uid).eq("request_key", key));
    if (existing != null) {
      if (!existing.getBookId().equals(d.bookId()) || !Objects.equals(existing.getNote(), d.note()))
        throw BizException.conflict("同一个幂等键不能用于不同请求");
      return existing;
    }
    Book b = business.lockBook(d.bookId());
    if (b == null || !b.getEnabled()) throw BizException.conflict("书目不存在或已下架");
    List<Reservation> active =
        reservations.selectList(
            new QueryWrapper<Reservation>()
                .select("book_id")
                .eq("user_id", uid)
                .in("status", ACTIVE));
    if (active.stream().anyMatch(row -> row.getBookId().equals(d.bookId())))
      throw BizException.conflict("你已预约或借阅这本书，请在“我的借阅”中查看进度");
    if (active.size() >= rules.maxActive()) throw BizException.conflict("已达到有效预约与借阅上限");
    checkOverdue(uid);
    Reservation r = new Reservation();
    r.setUserId(uid);
    r.setBookId(d.bookId());
    r.setStatus("PENDING");
    r.setRequestKey(key);
    r.setNote(d.note());
    r.setCreatedAt(now());
    r.setUpdatedAt(now());
    reservations.insert(r);
    audit.status(r.getId(), null, "PENDING", uid, "提交预约");
    audit.operation(uid, "STATE_PENDING", "reservation", r.getId(), "提交预约");
    return r;
  }

  private void lockReader(Long id) {
    User reader = business.lockUser(id);
    if (reader == null || !reader.getEnabled() || !"STUDENT".equals(reader.getRole()))
      throw BizException.conflict("申请人账号不可借阅");
  }

  private void checkOverdue(Long id) {
    if (business.overdueCount(id, now()) > 0) throw BizException.conflict("申请人有逾期未还图书，请先办理归还");
  }

  @Transactional
  public void approve(Long id) {
    Reservation r = locked(id);
    require(r, "PENDING");
    lockReader(r.getUserId());
    checkOverdue(r.getUserId());
    Book b = business.lockBook(r.getBookId());
    if (!b.getEnabled()) throw BizException.conflict("书目已下架");
    // 审核通过时锁定一册可借实物，同名书的其他副本仍可流通。
    BookCopy c = business.allocateCopy(r.getBookId());
    if (c == null) throw BizException.conflict("暂无可借副本，请稍后处理或驳回申请");
    copy(c.getId(), "AVAILABLE", "RESERVED");
    r.setCopyId(c.getId());
    r.setPickupDeadline(now().plusHours(rules.pickupHours()));
    move(r, "READY", CurrentUser.id(), "审核通过，保留副本 " + c.getBarcode());
  }

  @Transactional
  public void reject(Long id, String remark) {
    Reservation r = locked(id);
    require(r, "PENDING");
    move(r, "REJECTED", CurrentUser.id(), remark);
  }

  @Transactional
  public void cancel(Long id, String remark) {
    Reservation r = locked(id);
    require(r, "PENDING", "READY");
    if ("READY".equals(r.getStatus())) copy(r.getCopyId(), "RESERVED", "AVAILABLE");
    move(r, "CANCELLED", CurrentUser.id(), remark);
  }

  @Transactional
  public void checkout(Long id) {
    Reservation r = locked(id);
    require(r, "READY");
    // 审核和领取可能相隔一天，期间读者可能已停用或有其他借阅逾期。
    lockReader(r.getUserId());
    checkOverdue(r.getUserId());
    if (!r.getPickupDeadline().isAfter(now())) throw BizException.conflict("已超过取书期限，不能借出");
    copy(r.getCopyId(), "RESERVED", "ON_LOAN");
    BorrowRecord l = new BorrowRecord();
    l.setReservationId(id);
    l.setCopyId(r.getCopyId());
    l.setUserId(r.getUserId());
    l.setBorrowedAt(now());
    l.setDueAt(l.getBorrowedAt().plusDays(rules.borrowDays()));
    loans.insert(l);
    move(r, "BORROWED", CurrentUser.id(), "现场核验并借出");
  }

  private BorrowRecord loan(Long id) {
    BorrowRecord l = loans.selectOne(new QueryWrapper<BorrowRecord>().eq("reservation_id", id));
    if (l == null) throw BizException.conflict("借阅记录缺失");
    return l;
  }

  private void overdue(Reservation r, BorrowRecord l, LocalDateTime end) {
    if (end.isAfter(l.getDueAt())) {
      Duration delay = Duration.between(l.getDueAt(), end);
      long days = delay.toDays() + (delay.minusDays(delay.toDays()).isZero() ? 0 : 1);
      addIncident(
          r,
          "OVERDUE",
          rules.overdueDailyFee().multiply(BigDecimal.valueOf(days)),
          "逾期 " + days + " 天，按不足一天计一天计算（模拟处罚）");
    }
  }

  private Incident addIncident(Reservation r, String type, BigDecimal amount, String reason) {
    Incident x = new Incident();
    x.setReservationId(r.getId());
    x.setType(type);
    x.setStatus("OPEN");
    x.setAmount(amount);
    x.setReason(reason);
    x.setCreatedAt(now());
    incidents.insert(x);
    return x;
  }

  @Transactional
  public void returnBook(Long id) {
    Reservation r = locked(id);
    require(r, "BORROWED");
    BorrowRecord l = loan(id);
    LocalDateTime time = now();
    overdue(r, l, time);
    l.setReturnedAt(time);
    loans.updateById(l);
    boolean damaged =
        incidents.selectCount(
                new QueryWrapper<Incident>().eq("reservation_id", id).eq("type", "DAMAGE"))
            > 0;
    copy(r.getCopyId(), "ON_LOAN", damaged ? "REPAIR" : "AVAILABLE");
    move(r, "RETURNED", CurrentUser.id(), damaged ? "归还验收，损坏副本进入维修" : "归还验收通过，副本恢复可借");
  }

  @Transactional
  public void archive(Long id) {
    Reservation r = locked(id);
    require(r, "RETURNED", "LOST_PENDING");
    if (incidents.selectCount(
            new QueryWrapper<Incident>().eq("reservation_id", id).eq("status", "OPEN"))
        > 0) throw BizException.conflict("仍有未处理的异常，不能归档");
    move(r, "ARCHIVED", CurrentUser.id(), "手续与异常处理完成，归档保留历史");
  }

  @Transactional
  public Incident report(Long id, IncidentInput d) {
    Reservation r = locked(id);
    require(r, "BORROWED");
    if (incidents.selectCount(
            new QueryWrapper<Incident>().eq("reservation_id", id).eq("type", d.type()))
        > 0) throw BizException.conflict("该类型异常已经登记");
    BigDecimal price = books.selectById(r.getBookId()).getPrice();
    Incident x =
        addIncident(
            r,
            d.type(),
            "LOST".equals(d.type())
                ? price
                : price.multiply(new BigDecimal("0.20")).setScale(2, RoundingMode.HALF_UP),
            d.reason());
    if ("LOST".equals(d.type())) {
      BorrowRecord l = loan(id);
      overdue(r, l, now());
      copy(r.getCopyId(), "ON_LOAN", "LOST");
      move(r, "LOST_PENDING", CurrentUser.id(), "登记遗失，等待模拟赔偿处理");
    }
    audit.operation(CurrentUser.id(), "REPORT_" + d.type(), "incident", x.getId(), "登记借阅异常");
    return x;
  }

  @Transactional
  public void resolve(Long incidentId, String remark) {
    Incident incident = incidents.selectById(incidentId);
    if (incident == null) throw BizException.notFound();
    locked(incident.getReservationId());
    // 把旧状态写进 UPDATE 条件，避免并发结算时按旧快照覆盖第一位馆员的处理记录。
    int updated =
        incidents.update(
            null,
            new UpdateWrapper<Incident>()
                .eq("id", incidentId)
                .eq("status", "OPEN")
                .set("status", "RESOLVED")
                .set("handler_id", CurrentUser.id())
                .set("resolution", remark)
                .set("resolved_at", now()));
    if (updated != 1) throw BizException.conflict("该异常已经处理");
    audit.operation(CurrentUser.id(), "RESOLVE_INCIDENT", "incident", incidentId, "模拟处罚/赔偿登记完成");
  }

  @Transactional
  public boolean expire(Long id) {
    Reservation r = business.lockReservation(id);
    if (r == null || !"READY".equals(r.getStatus()) || r.getPickupDeadline().isAfter(now()))
      return false;
    copy(r.getCopyId(), "RESERVED", "AVAILABLE");
    move(r, "EXPIRED", null, "系统自动释放超时预约");
    return true;
  }

  public List<Long> expired() {
    return business.expired(now());
  }
}
