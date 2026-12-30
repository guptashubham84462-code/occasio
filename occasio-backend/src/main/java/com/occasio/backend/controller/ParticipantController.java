package com.occasio.backend.controller;

import com.occasio.backend.dto.common.MessageResponse;
import com.occasio.backend.dto.user.ProfileResponse;
import com.occasio.backend.dto.user.UpdateProfileRequest;
import com.occasio.backend.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ParticipantController {
  private final UserService users;

  public ParticipantController(UserService users) {
    this.users = users;
  }

  @GetMapping("/participant/profile")
  public ProfileResponse profile() {
    return users.profile();
  }

  @PutMapping("/participant/profile")
  public MessageResponse update(@Valid @RequestBody UpdateProfileRequest r) {
    return users.update(r);
  }
}
