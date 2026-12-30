package com.occasio.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "ticket_categories")
public class TicketCategory {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id")
  public Long id;

  @Column(name = "event_id")
  public Long eventId;

  @Column(name = "name")
  public String name;

  @Column(name = "price_paise")
  public Long pricePaise;

  @Column(name = "capacity")
  public int capacity;

  @Column(name = "reserved_count")
  public int reservedCount;

  @Column(name = "sold_count")
  public int soldCount;

  @Version
  @Column(name = "version")
  public Long version;
}
