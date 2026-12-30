package com.occasio.backend.service;

import static com.occasio.backend.exception.BusinessException.allow;

import com.occasio.backend.dto.user.UserResponse;
import com.occasio.backend.enums.NotificationType;
import com.occasio.backend.enums.UserStatus;
import com.occasio.backend.mapper.UserMapper;
import com.occasio.backend.repository.UserRepository;
import com.occasio.backend.security.CurrentUserProvider;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AdminService {
  private final UserRepository users;
  private final UserMapper mapper;
  private final CurrentUserProvider me;
  private final AuditLogService audit;
  private final RefreshTokenService tokens;
  private final NotificationService notes;

  public AdminService(
      UserRepository users,
      UserMapper mapper,
      CurrentUserProvider me,
      AuditLogService audit,
      RefreshTokenService tokens,
      NotificationService notes) {
    this.users = users;
    this.mapper = mapper;
    this.me = me;
    this.audit = audit;
    this.tokens = tokens;
    this.notes = notes;
  }

  public List<UserResponse> list() {
    return users.findAll().stream().map(mapper::map).toList();
  }

  public void status(long id, UserStatus status) {
    allow(me.id() != id);
    var u = users.lock(id);
    u.status = status;
    if (status == UserStatus.SUSPENDED) tokens.revoke(id);
    audit.record("user", id, status.name());
    notes.notify(id, NotificationType.ACCOUNT, "Account status: " + status);
  }
}
