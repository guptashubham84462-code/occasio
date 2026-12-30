package com.occasio.backend.controller;

import com.occasio.backend.dto.admin.AuditLogResponse;
import com.occasio.backend.dto.user.UserResponse;
import com.occasio.backend.dto.user.UserStatusRequest;
import com.occasio.backend.service.AdminService;
import com.occasio.backend.service.AuditLogService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AdminController {
  private final AdminService admin;
  private final AuditLogService logs;

  public AdminController(AdminService admin, AuditLogService logs) {
    this.admin = admin;
    this.logs = logs;
  }

  @GetMapping("/admin/users")
  public List<UserResponse> list() {
    return admin.list();
  }

  @PostMapping("/admin/users/{id}/status")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void status(@PathVariable long id, @Valid @RequestBody UserStatusRequest r) {
    admin.status(id, r.status());
  }

  @GetMapping("/admin/audit-log")
  public List<AuditLogResponse> audit() {
    return logs.list();
  }
}
