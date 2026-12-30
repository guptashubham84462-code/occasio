package com.occasio.backend.scheduler;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@org.springframework.context.annotation.Profile("!test")
public class AttendanceScheduler {
  private final JdbcTemplate db;

  public AttendanceScheduler(JdbcTemplate db) {
    this.db = db;
  }

  @Scheduled(fixedDelay = 60000, initialDelay = 30000)
  @Transactional
  public void run() {
    db.update(
        """
update attendance_records t join work_applications a on t.application_id=a.id
join work_pay_event_details w on w.event_id=a.event_id join work_passes p on p.application_id=a.id
join worker_payment_records r on r.application_id=a.id
set t.status='ABSENT', t.version=t.version+1,p.status='EXPIRED',p.credential_ciphertext=null,
r.status=if(r.status='PENDING','CANCELLED',r.status),r.version=r.version+1
where t.status='NOT_CHECKED_IN' and w.check_in_closes_at<utc_timestamp()
""");
  }
}
