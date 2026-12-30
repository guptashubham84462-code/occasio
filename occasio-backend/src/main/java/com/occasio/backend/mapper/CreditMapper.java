package com.occasio.backend.mapper;

import com.occasio.backend.dto.credit.CreditLedgerResponse;
import com.occasio.backend.entity.CreditLedger;
import com.occasio.backend.repository.OrganizerProfileRepository;
import java.time.ZoneId;
import org.springframework.stereotype.Component;

@Component
public class CreditMapper {
  private final OrganizerProfileRepository profiles;

  public CreditMapper(OrganizerProfileRepository profiles) {
    this.profiles = profiles;
  }

  public CreditLedgerResponse map(CreditLedger l) {
    return new CreditLedgerResponse(
        profiles.require(l.organizerId).organizerName,
        l.createdAt.atZone(ZoneId.of("Asia/Kolkata")).toLocalDate(),
        l.description,
        l.creditChange);
  }
}
