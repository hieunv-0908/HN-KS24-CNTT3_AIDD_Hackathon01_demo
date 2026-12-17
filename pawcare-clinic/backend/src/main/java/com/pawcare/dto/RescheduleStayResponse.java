package com.pawcare.dto;

import com.pawcare.model.Stay;
import com.pawcare.model.StayRescheduleHistory;
import java.util.List;

public class RescheduleStayResponse {
  private Stay stay;
  private int fee;
  private List<StayRescheduleHistory> history;

  public RescheduleStayResponse(Stay stay, int fee, List<StayRescheduleHistory> history) {
    this.stay = stay;
    this.fee = fee;
    this.history = history;
  }

  public Stay getStay() { return stay; }
  public int getFee() { return fee; }
  public List<StayRescheduleHistory> getHistory() { return history; }
}
