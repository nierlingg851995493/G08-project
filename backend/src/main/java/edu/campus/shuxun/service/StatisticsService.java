package edu.campus.shuxun.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import edu.campus.shuxun.common.BizException;
import edu.campus.shuxun.entity.*;
import edu.campus.shuxun.mapper.*;
import java.math.*;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StatisticsService {
  private final BusinessMapper business;
  private final BorrowRecordMapper loans;
  private final BookCopyMapper copies;
  private final BookMapper books;
  private final ReservationMapper reservations;
  private final IncidentMapper incidents;
  private final Clock clock;

  public Map<String, Object> overview() {
    Map<String, Object> m = new LinkedHashMap<>();
    m.put("books", books.selectCount(null));
    m.put(
        "availableCopies",
        copies.selectCount(new QueryWrapper<BookCopy>().eq("status", "AVAILABLE")));
    m.put(
        "pending",
        reservations.selectCount(new QueryWrapper<Reservation>().eq("status", "PENDING")));
    m.put(
        "onLoan",
        reservations.selectCount(new QueryWrapper<Reservation>().eq("status", "BORROWED")));
    m.put("overdue", business.reservationCount(null, null, null, true, LocalDateTime.now(clock)));
    m.put(
        "openIncidents", incidents.selectCount(new QueryWrapper<Incident>().eq("status", "OPEN")));
    return m;
  }

  private void range(LocalDate start, LocalDate end) {
    if (end.isBefore(start) || start.plusYears(2).isBefore(end))
      throw new BizException(400, "INVALID_DATE_RANGE", "日期范围应为开始至结束，跨度不超过两年");
  }

  public List<Map<String, Object>> trend(LocalDate start, LocalDate end) {
    range(start, end);
    return business.trend(start.atStartOfDay(), end.plusDays(1).atStartOfDay());
  }

  public List<Map<String, Object>> popular(LocalDate start, LocalDate end) {
    range(start, end);
    return business.popular(start.atStartOfDay(), end.plusDays(1).atStartOfDay());
  }

  public Map<String, Object> turnover(LocalDate start, LocalDate end) {
    range(start, end);
    long count =
        loans.selectCount(
            new QueryWrapper<BorrowRecord>()
                .ge("borrowed_at", start.atStartOfDay())
                .lt("borrowed_at", end.plusDays(1).atStartOfDay()));
    long stock =
        copies.selectCount(
            new QueryWrapper<BookCopy>()
                .in("status", List.of("AVAILABLE", "RESERVED", "ON_LOAN", "REPAIR")));
    Map<String, Object> m = new LinkedHashMap<>();
    m.put("start", start);
    m.put("end", end);
    m.put("borrowCount", count);
    m.put("currentCirculatingCopies", stock);
    m.put(
        "turnover",
        stock == 0
            ? null
            : BigDecimal.valueOf(count).divide(BigDecimal.valueOf(stock), 4, RoundingMode.HALF_UP));
    m.put("unit", "次/册");
    m.put("definition", "选定期间借出次数 ÷ 查询时有效馆藏副本数（含借出、保留、维修，排除遗失和报废）；非历史期末馆藏口径；分母为0时返回null");
    return m;
  }
}
