package com.occasio.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "booking_items")
public class BookingItem {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id")
  public Long id;

  @Column(name = "booking_id")
  public Long bookingId;

  @Column(name = "ticket_category_id")
  public Long ticketCategoryId;

  @Column(name = "quantity")
  public int quantity;

  @Column(name = "unit_price_paise")
  public Long unitPricePaise;
}
