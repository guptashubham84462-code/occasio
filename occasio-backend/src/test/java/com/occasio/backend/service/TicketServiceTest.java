package com.occasio.backend.service;

import static org.junit.jupiter.api.Assertions.*;

import com.occasio.backend.util.QrCodeGenerator;
import com.occasio.backend.util.SecureTokenGenerator;
import java.util.Arrays;
import java.util.Base64;
import org.junit.jupiter.api.Test;

public class TicketServiceTest {
  @Test
  void randomizedAuthenticatedEncryption() {
    var qr =
        new QrCodeGenerator(Base64.getEncoder().encodeToString(SecureTokenGenerator.bytes(32)));
    String code = SecureTokenGenerator.token();
    byte[] first = qr.encrypt(code);
    assertFalse(Arrays.equals(first, qr.encrypt(code)));
    assertEquals(code, qr.decrypt(first));
    first[15] ^= 1;
    assertThrows(IllegalStateException.class, () -> qr.decrypt(first));
  }
}
