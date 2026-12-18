package edu.campus.shuxun.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import edu.campus.shuxun.common.BizException;
import edu.campus.shuxun.entity.*;
import edu.campus.shuxun.mapper.*;
import edu.campus.shuxun.vo.Views.KindTurnover;
import edu.campus.shuxun.vo.Views.TurnoverView;
import java.math.*;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StatisticsService {
  private final BusinessMapper business;
  private final BookCopyMapper copies;
  private final BookMapper books;
  private final ReservationMapper reservations;
  private final IncidentMapper incidents;
  private final Clock clock;

  @org.springframework.transaction.annotation.Transactional(readOnly = true)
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
    m.put("overdue", business.overdueCount(null, LocalDateTime.now(clock)));
    m.put(
        "openIncidents", incidents.selectCount(new QueryWrapper<Incident>().eq("status", "OPEN")));
    return m;
  }

  private void range(LocalDate start, LocalDate end) {
    if (start.getYear() < 1000
        || end.getYear() > 9998
        || end.isBefore(start)
        || start.plusYears(2).isBefore(end))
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

  private BigDecimal ratio(long loans, long stock) {
    return stock == 0
        ? null
        : BigDecimal.valueOf(loans).divide(BigDecimal.valueOf(stock), 4, RoundingMode.HALF_UP);
  }

  public TurnoverView turnover(LocalDate start, LocalDate end) {
    range(start, end);
    var counts = business.countsByKind(start.atStartOfDay(), end.plusDays(1).atStartOfDay());
    var byKind =
        counts.stream()
            .map(
                row ->
                    new KindTurnover(
                        row.kind(), row.loans(), row.stock(), ratio(row.loans(), row.stock())))
            .toList();
    // 总周转率按总次数和总册数计算，不能把两类图书的周转率直接平均。
    long loans = counts.stream().mapToLong(BusinessMapper.KindCounts::loans).sum();
    long stock = counts.stream().mapToLong(BusinessMapper.KindCounts::stock).sum();
    return new TurnoverView(
        start,
        end,
        loans,
        stock,
        ratio(loans, stock),
        "次/册",
        "期间借出次数 ÷ 查询时有效馆藏册数。计入可借、保留、借出和维修，排除遗失与报废。有效馆藏为零时无周转率。",
        byKind);
  }
}
