package com.pawcare.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;

/**
 * Persistent audit record for each stay reschedule operation.
 */
@Entity
@Table(name = "reschedule_logs")
public class RescheduleLog {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "stay_id", nullable = false)
  private Stay stay;

  @Column(name = "old_check_in_date", nullable = false)
  private LocalDate oldCheckInDate;

  @Column(name = "new_check_in_date", nullable = false)
  private LocalDate newCheckInDate;

  @Column(name = "days_notice", nullable = false)
  private int daysNotice;

  @Column(name = "fee", nullable = false)
  private int fee;

  @Column(name = "performed_date", nullable = false)
  private LocalDate performedDate;

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public Stay getStay() {
    return stay;
  }

  public void setStay(Stay stay) {
    this.stay = stay;
  }

  public LocalDate getOldCheckInDate() {
    return oldCheckInDate;
  }

  public void setOldCheckInDate(LocalDate oldCheckInDate) {
    this.oldCheckInDate = oldCheckInDate;
  }

  public LocalDate getNewCheckInDate() {
    return newCheckInDate;
  }

  public void setNewCheckInDate(LocalDate newCheckInDate) {
    this.newCheckInDate = newCheckInDate;
  }

  public int getDaysNotice() {
    return daysNotice;
  }

  public void setDaysNotice(int daysNotice) {
    this.daysNotice = daysNotice;
  }

  public int getFee() {
    return fee;
  }

  public void setFee(int fee) {
    this.fee = fee;
  }

  public LocalDate getPerformedDate() {
    return performedDate;
  }

  public void setPerformedDate(LocalDate performedDate) {
    this.performedDate = performedDate;
  }
}
