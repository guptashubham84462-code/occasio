package com.occasio.backend.service;

import static org.junit.jupiter.api.Assertions.*;

import com.occasio.backend.dto.booking.BookingRequest;
import java.util.List;
import org.junit.jupiter.api.Test;

public class BookingServiceTest {
  @Test
  void rejectsInvalidQuantities() {
    try (var factory = jakarta.validation.Validation.buildDefaultValidatorFactory()) {
      var validator = factory.getValidator();
      for (int quantity : List.of(0, 7, -1))
        assertFalse(validator.validate(new BookingRequest(1, quantity, null)).isEmpty());
      assertTrue(validator.validate(new BookingRequest(1, 6, null)).isEmpty());
    }
  }
}
