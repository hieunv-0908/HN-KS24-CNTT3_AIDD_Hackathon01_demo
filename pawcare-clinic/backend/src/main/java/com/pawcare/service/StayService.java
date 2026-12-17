package com.pawcare.service;

import com.pawcare.dto.CompleteStayRequest;
import com.pawcare.dto.CreateStayRequest;
import com.pawcare.dto.DailyReportResponse;
import com.pawcare.dto.RescheduleStayRequest;
import com.pawcare.dto.RescheduleStayResponse;
import com.pawcare.exception.ApiException;
import com.pawcare.model.KennelType;
import com.pawcare.model.Stay;
import com.pawcare.model.StayRescheduleHistory;
import com.pawcare.model.StayStatus;
import com.pawcare.repository.StayRepository;
import com.pawcare.repository.StayRescheduleHistoryRepository;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StayService {
  public static final int MAX_CAPACITY_PER_TYPE = 4;
  public static final int MAX_RESCHEDULE_COUNT = 2;
  private static final DateTimeFormatter STRICT_DATE_FORMATTER =
      DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

  private final StayRepository stayRepository;
  private final StayRescheduleHistoryRepository historyRepository;
  private final String configuredToday;

  public StayService(
      StayRepository stayRepository,
      StayRescheduleHistoryRepository historyRepository,
      @Value("${pawcare.today:2026-12-20}") String configuredToday) {
    this.stayRepository = stayRepository;
    this.historyRepository = historyRepository;
    this.configuredToday = configuredToday;
  }

  public LocalDate getToday() {
    return LocalDate.parse(configuredToday);
  }

  public LocalDate parseStrictDate(String rawDate, String fieldName) {
    if (rawDate == null || !rawDate.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must be a valid YYYY-MM-DD date");
    }
    try {
      return LocalDate.parse(rawDate, STRICT_DATE_FORMATTER);
    } catch (DateTimeParseException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " is not a valid calendar date");
    }
  }

  public List<Stay> listStays(String statusFilter, String petNameFilter) {
    List<Stay> stays = stayRepository.findAllByOrderByIdAsc();
    if (statusFilter != null && !statusFilter.trim().isEmpty()) {
      StayStatus targetStatus;
      try {
        targetStatus = StayStatus.valueOf(statusFilter.trim().toUpperCase(Locale.ROOT));
      } catch (IllegalArgumentException ex) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status filter: " + statusFilter);
      }
      stays = stays.stream().filter(stay -> stay.getStatus() == targetStatus).toList();
    }
    if (petNameFilter != null && !petNameFilter.trim().isEmpty()) {
      String keyword = petNameFilter.trim().toLowerCase(Locale.ROOT);
      stays = stays.stream()
          .filter(stay -> stay.getPetName() != null
              && stay.getPetName().toLowerCase(Locale.ROOT).contains(keyword))
          .toList();
    }
    return stays;
  }

  @Transactional
  public Stay cancelStay(Long id) {
    Stay stay = stayRepository.findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Stay not found: " + id));
    if (stay.getStatus() != StayStatus.BOOKED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED stays can be cancelled");
    }
    stay.setStatus(StayStatus.CANCELLED);
    return stayRepository.save(stay);
  }

  @Transactional
  public RescheduleStayResponse rescheduleStay(Long id, RescheduleStayRequest request) {
    Stay stay = stayRepository.findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Stay not found: " + id));

    LocalDate today = getToday();
    LocalDate newDate = parseStrictDate(request == null ? null : request.getNewDate(), "newDate");
    if (newDate.equals(stay.getCheckInDate())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "newDate must be different from current checkInDate");
    }
    if (newDate.isBefore(today)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "newDate cannot be before today");
    }

    if (stay.getStatus() != StayStatus.BOOKED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED stays can be rescheduled");
    }

    long noticeDays = ChronoUnit.DAYS.between(today, stay.getCheckInDate());
    if (noticeDays < 0) {
      throw new ApiException(HttpStatus.CONFLICT, "Cannot reschedule a stay whose check-in date has passed");
    }
    if (stay.getRescheduleCount() >= MAX_RESCHEDULE_COUNT) {
      throw new ApiException(HttpStatus.CONFLICT, "Maximum reschedule limit (2) reached");
    }

    long usedCapacity = stayRepository.countByCheckInDateAndKennelTypeAndStatus(
        newDate, stay.getKennelType(), StayStatus.BOOKED);
    if (usedCapacity >= MAX_CAPACITY_PER_TYPE) {
      throw new ApiException(HttpStatus.CONFLICT, "No available kennels for the new date");
    }

    int fee;
    if (noticeDays >= 3) {
      fee = 0;
    } else if (noticeDays >= 1) {
      fee = (int) Math.round(stay.getTotalPrice() * 0.15);
    } else {
      fee = (int) Math.round(stay.getTotalPrice() * 0.30);
    }

    LocalDate oldDate = stay.getCheckInDate();
    stay.setCheckInDate(newDate);
    stay.setRescheduleCount(stay.getRescheduleCount() + 1);
    stay.setTotalFee(stay.getTotalFee() + fee);
    Stay updatedStay = stayRepository.save(stay);

    StayRescheduleHistory record = new StayRescheduleHistory();
    record.setStayId(updatedStay.getId());
    record.setOldCheckInDate(oldDate);
    record.setNewCheckInDate(newDate);
    record.setNoticeDays((int) noticeDays);
    record.setFee(fee);
    record.setRescheduledDate(today);
    historyRepository.save(record);

    List<StayRescheduleHistory> history = historyRepository.findByStayIdOrderByIdAsc(updatedStay.getId());
    return new RescheduleStayResponse(updatedStay, fee, history);
  }

  public List<StayRescheduleHistory> getRescheduleHistory(Long id) {
    if (!stayRepository.existsById(id)) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Stay not found: " + id);
    }
    return historyRepository.findByStayIdOrderByIdAsc(id);
  }

  @Transactional
  public Stay completeStay(Long id, CompleteStayRequest request) {
    Stay stay = stayRepository.findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Stay not found: " + id));
    if (stay.getStatus() != StayStatus.BOOKED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED stays can be completed");
    }

    LocalDate today = getToday();
    if (stay.getCheckInDate().isAfter(today)) {
      throw new ApiException(HttpStatus.CONFLICT, "Cannot complete a stay before its check-in date");
    }

    String code = request == null || request.getLoyaltyCode() == null
        ? ""
        : request.getLoyaltyCode().trim();
    int discount = 0;
    if (!code.isEmpty()) {
      if (!"PAW10".equals(code)) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid loyalty code: " + code);
      }
      if (stay.getNights() < 2) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "PAW10 requires at least 2 nights");
      }
      discount = Math.min(100000, (int) Math.round(stay.getTotalPrice() * 0.10));
    }

    int finalAmount = stay.getTotalPrice() + stay.getTotalFee() - discount;
    stay.setDiscount(discount);
    stay.setFinalAmount(finalAmount);
    stay.setStatus(StayStatus.COMPLETED);
    stay.setCompletedDate(today);
    return stayRepository.save(stay);
  }

  public DailyReportResponse getDailyReport(String rawDate) {
    LocalDate targetDate = parseStrictDate(rawDate, "date");

    long smallBooked = stayRepository.countByCheckInDateAndKennelTypeAndStatus(
        targetDate, KennelType.SMALL, StayStatus.BOOKED);
    long largeBooked = stayRepository.countByCheckInDateAndKennelTypeAndStatus(
        targetDate, KennelType.LARGE, StayStatus.BOOKED);

    DailyReportResponse.KennelCapacity smallCap = new DailyReportResponse.KennelCapacity(
        smallBooked, Math.max(0, MAX_CAPACITY_PER_TYPE - smallBooked), MAX_CAPACITY_PER_TYPE);
    DailyReportResponse.KennelCapacity largeCap = new DailyReportResponse.KennelCapacity(
        largeBooked, Math.max(0, MAX_CAPACITY_PER_TYPE - largeBooked), MAX_CAPACITY_PER_TYPE);

    List<Stay> completedStays = stayRepository.findByCompletedDateAndStatus(targetDate, StayStatus.COMPLETED);
    int totalPriceSum = 0;
    int totalFeeSum = 0;
    int discountSum = 0;
    int finalAmountSum = 0;
    for (Stay stay : completedStays) {
      totalPriceSum += stay.getTotalPrice();
      totalFeeSum += stay.getTotalFee();
      discountSum += stay.getDiscount();
      finalAmountSum += stay.getFinalAmount();
    }

    DailyReportResponse.RevenueBreakdown revenue = new DailyReportResponse.RevenueBreakdown(
        completedStays.size(), totalPriceSum, totalFeeSum, discountSum, finalAmountSum);
    return new DailyReportResponse(
        targetDate,
        new DailyReportResponse.CapacityBreakdown(smallCap, largeCap),
        revenue);
  }

  public Stay createStay(CreateStayRequest request) {
    if (request == null || request.getPetName() == null || request.getPetName().isBlank()
        || request.getOwnerName() == null || request.getOwnerName().isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "petName and ownerName are required");
    }
    KennelType kennelType;
    try {
      kennelType = KennelType.valueOf(request.getKennelType());
    } catch (Exception ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "kennelType must be SMALL or LARGE");
    }
    LocalDate checkInDate = parseStrictDate(request.getCheckInDate(), "checkInDate");
    if (checkInDate.isBefore(getToday())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot book a date in the past");
    }
    if (request.getNights() == null || request.getNights() < 1 || request.getNights() > 30) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "nights must be between 1 and 30");
    }
    long usedCapacity = stayRepository.countByCheckInDateAndKennelTypeAndStatus(
        checkInDate, kennelType, StayStatus.BOOKED);
    if (usedCapacity >= MAX_CAPACITY_PER_TYPE) {
      throw new ApiException(HttpStatus.CONFLICT, "No available kennels for this date");
    }

    Stay stay = new Stay();
    stay.setPetName(request.getPetName().trim());
    stay.setOwnerName(request.getOwnerName().trim());
    stay.setKennelType(kennelType);
    stay.setCheckInDate(checkInDate);
    stay.setNights(request.getNights());
    stay.setTotalPrice(kennelType.getPricePerNight() * request.getNights());
    stay.setStatus(StayStatus.BOOKED);
    return stayRepository.save(stay);
  }
}
