package edu.campus.shuxun.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import edu.campus.shuxun.common.*;
import edu.campus.shuxun.dto.Requests.*;
import edu.campus.shuxun.entity.*;
import edu.campus.shuxun.mapper.*;
import edu.campus.shuxun.security.CurrentUser;
import edu.campus.shuxun.vo.Views.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminService {
  private final UserMapper users;
  private final BusinessMapper business;
  private final ReservationMapper reservations;
  private final AuditService audit;
  private final OperationLogMapper operations;

  public PageView<UserView> users(String q, int page, int size) {
    QueryWrapper<User> filter = new QueryWrapper<>();
    filter.like(q != null && !q.isBlank(), "username", q);
    long total = users.selectCount(filter);
    filter.orderByAsc("id").last("LIMIT " + size + " OFFSET " + ((page - 1) * size));
    return new PageView<>(
        total, page, size, users.selectList(filter).stream().map(AuthService::view).toList());
  }

  @Transactional
  public void access(Long id, UserAccess d) {
    if (CurrentUser.id().equals(id)) throw BizException.conflict("不能在当前登录中修改自己的权限或停用自己");
    User u = business.lockUser(id);
    if (u == null) throw BizException.notFound();
    if (!u.getRole().equals(d.role())
        && reservations.selectCount(
                new QueryWrapper<Reservation>()
                    .eq("user_id", id)
                    .in("status", List.of("PENDING", "READY", "BORROWED", "LOST_PENDING")))
            > 0) throw BizException.conflict("该用户仍有未完成借阅，暂不能切换角色");
    u.setRole(d.role());
    u.setEnabled(d.enabled());
    u.setTokenVersion(u.getTokenVersion() + 1);
    users.updateById(u);
    audit.operation(CurrentUser.id(), "UPDATE_ACCESS", "user", id, "角色或账号状态更新，旧凭证失效");
  }

  public PageView<OperationLog> logs(int page, int size) {
    return new PageView<>(
        operations.selectCount(null),
        page,
        size,
        operations.selectList(
            new QueryWrapper<OperationLog>()
                .orderByDesc("id")
                .last("LIMIT " + size + " OFFSET " + ((page - 1) * size))));
  }
}
