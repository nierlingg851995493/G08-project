package edu.campus.shuxun.service;

import edu.campus.shuxun.entity.*;
import edu.campus.shuxun.mapper.*;
import java.time.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuditService {
  private final StatusLogMapper statuses;
  private final OperationLogMapper operations;
  private final Clock clock;

  public void status(Long reservationId, String from, String to, Long actor, String remark) {
    StatusLog l = new StatusLog();
    l.setReservationId(reservationId);
    l.setFromStatus(from);
    l.setToStatus(to);
    l.setOperatorId(actor);
    l.setRemark(remark);
    l.setCreatedAt(LocalDateTime.now(clock));
    statuses.insert(l);
  }

  public void operation(Long actor, String action, String type, Long target, String remark) {
    OperationLog l = new OperationLog();
    l.setOperatorId(actor);
    l.setAction(action);
    l.setTargetType(type);
    l.setTargetId(target);
    l.setRemark(remark);
    l.setCreatedAt(LocalDateTime.now(clock));
    operations.insert(l);
  }
}
