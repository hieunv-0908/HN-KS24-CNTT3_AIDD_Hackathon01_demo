package com.pawcare.dto;

import java.time.LocalDate;

public class DailyReportResponse {
  private LocalDate date;
  private CapacityBreakdown capacity;
  private RevenueBreakdown revenue;

  public DailyReportResponse(LocalDate date, CapacityBreakdown capacity, RevenueBreakdown revenue) {
    this.date = date;
    this.capacity = capacity;
    this.revenue = revenue;
  }

  public LocalDate getDate() { return date; }
  public CapacityBreakdown getCapacity() { return capacity; }
  public RevenueBreakdown getRevenue() { return revenue; }

  public static class CapacityBreakdown {
    private KennelCapacity small;
    private KennelCapacity large;

    public CapacityBreakdown(KennelCapacity small, KennelCapacity large) {
      this.small = small;
      this.large = large;
    }

    public KennelCapacity getSmall() { return small; }
    public KennelCapacity getLarge() { return large; }
  }

  public static class KennelCapacity {
    private long booked;
    private long available;
    private int total;

    public KennelCapacity(long booked, long available, int total) {
      this.booked = booked;
      this.available = available;
      this.total = total;
    }

    public long getBooked() { return booked; }
    public long getAvailable() { return available; }
    public int getTotal() { return total; }
  }

  public static class RevenueBreakdown {
    private int completedCount;
    private int totalPrice;
    private int totalFee;
    private int discount;
    private int finalAmount;

    public RevenueBreakdown(
        int completedCount,
        int totalPrice,
        int totalFee,
        int discount,
        int finalAmount) {
      this.completedCount = completedCount;
      this.totalPrice = totalPrice;
      this.totalFee = totalFee;
      this.discount = discount;
      this.finalAmount = finalAmount;
    }

    public int getCompletedCount() { return completedCount; }
    public int getTotalPrice() { return totalPrice; }
    public int getTotalFee() { return totalFee; }
    public int getDiscount() { return discount; }
    public int getFinalAmount() { return finalAmount; }
  }
}
