package edu.campus.shuxun.service;

import edu.campus.shuxun.config.LoanRules;
import edu.campus.shuxun.mapper.BusinessMapper;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class SystemService {
  private final BusinessMapper business;
  private final LoanRules rules;

  public boolean databaseReady() {
    try {
      return business.ping() == 1;
    } catch (DataAccessException e) {
      log.warn("Database health check failed: {}", e.getClass().getSimpleName());
      return false;
    }
  }

  public Map<String, Object> rules() {
    return Map.of(
        "pickupHours", rules.pickupHours(),
        "borrowDays", rules.borrowDays(),
        "maxActive", rules.maxActive(),
        "overdueDailyFee", rules.overdueDailyFee(),
        "lostCompensation", "按书目定价模拟登记",
        "damageCompensation", "按书目定价20%模拟登记",
        "payment", "无真实支付");
  }
}
