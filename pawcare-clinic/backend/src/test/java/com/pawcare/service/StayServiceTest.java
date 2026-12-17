package com.pawcare.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.pawcare.dto.CompleteStayRequest;
import com.pawcare.dto.RescheduleStayRequest;
import com.pawcare.dto.RescheduleStayResponse;
import com.pawcare.exception.ApiException;
import com.pawcare.model.KennelType;
import com.pawcare.model.Stay;
import com.pawcare.model.StayStatus;
import com.pawcare.repository.StayRepository;
import com.pawcare.repository.StayRescheduleHistoryRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class StayServiceTest {

  private static final String TODAY = "2026-12-20";

  @Mock private StayRepository stayRepository;
  @Mock private StayRescheduleHistoryRepository historyRepository;

  private StayService stayService;

  @BeforeEach
  void setUp() {
    stayService = new StayService(stayRepository, historyRepository, TODAY);
  }

  private Stay buildStay(Long id, LocalDate checkInDate, int nights, int totalPrice, StayStatus status) {
    Stay stay = new Stay();
    stay.setId(id);
    stay.setPetName("Milo");
    stay.setOwnerName("Nguyen Minh Anh");
    stay.setKennelType(KennelType.SMALL);
    stay.setCheckInDate(checkInDate);
    stay.setNights(nights);
    stay.setTotalPrice(totalPrice);
    stay.setStatus(status);
    stay.setRescheduleCount(0);
    stay.setTotalFee(0);
    stay.setDiscount(0);
    stay.setFinalAmount(0);
    return stay;
  }

  // --- Group 1: daysNotice and reschedule fee boundaries ---

  @Test
  void reschedule_notice3DaysOrMore_feeIsZero() {
    Stay stay = buildStay(1L, LocalDate.of(2026, 12, 23), 2, 400_000, StayStatus.BOOKED);
    when(stayRepository.findById(1L)).thenReturn(Optional.of(stay));
    when(stayRepository.countByCheckInDateAndKennelTypeAndStatus(
        LocalDate.of(2026, 12, 27), KennelType.SMALL, StayStatus.BOOKED)).thenReturn(0L);
    when(stayRepository.save(any(Stay.class))).thenAnswer(inv -> inv.getArgument(0));
    when(historyRepository.findByStayIdOrderByIdAsc(1L)).thenReturn(List.of());

    RescheduleStayRequest req = new RescheduleStayRequest();
    req.setNewDate("2026-12-27");
    RescheduleStayResponse res = stayService.rescheduleStay(1L, req);

    assertEquals(0, res.getFee());
    assertEquals(0, res.getStay().getTotalFee());
    assertEquals(1, res.getStay().getRescheduleCount());
  }

  @Test
  void reschedule_notice1Or2Days_feeIs15PercentRounded() {
    Stay stay = buildStay(2L, LocalDate.of(2026, 12, 22), 3, 600_000, StayStatus.BOOKED);
    when(stayRepository.findById(2L)).thenReturn(Optional.of(stay));
    when(stayRepository.countByCheckInDateAndKennelTypeAndStatus(
        LocalDate.of(2026, 12, 27), KennelType.SMALL, StayStatus.BOOKED)).thenReturn(1L);
    when(stayRepository.save(any(Stay.class))).thenAnswer(inv -> inv.getArgument(0));
    when(historyRepository.findByStayIdOrderByIdAsc(2L)).thenReturn(List.of());

    RescheduleStayRequest req = new RescheduleStayRequest();
    req.setNewDate("2026-12-27");
    RescheduleStayResponse res = stayService.rescheduleStay(2L, req);

    assertEquals(90_000, res.getFee());
    assertEquals(90_000, res.getStay().getTotalFee());
  }

  @Test
  void reschedule_notice0Days_feeIs30PercentRounded() {
    Stay stay = buildStay(3L, LocalDate.of(2026, 12, 20), 2, 500_000, StayStatus.BOOKED);
    stay.setKennelType(KennelType.LARGE);
    when(stayRepository.findById(3L)).thenReturn(Optional.of(stay));
    when(stayRepository.countByCheckInDateAndKennelTypeAndStatus(
        LocalDate.of(2026, 12, 26), KennelType.LARGE, StayStatus.BOOKED)).thenReturn(0L);
    when(stayRepository.save(any(Stay.class))).thenAnswer(inv -> inv.getArgument(0));
    when(historyRepository.findByStayIdOrderByIdAsc(3L)).thenReturn(List.of());

    RescheduleStayRequest req = new RescheduleStayRequest();
    req.setNewDate("2026-12-26");
    RescheduleStayResponse res = stayService.rescheduleStay(3L, req);

    assertEquals(150_000, res.getFee());
    assertEquals(150_000, res.getStay().getTotalFee());
  }

  @Test
  void reschedule_noticeNegative_throws409Conflict() {
    Stay stay = buildStay(13L, LocalDate.of(2026, 12, 19), 1, 200_000, StayStatus.BOOKED);
    when(stayRepository.findById(13L)).thenReturn(Optional.of(stay));

    RescheduleStayRequest req = new RescheduleStayRequest();
    req.setNewDate("2026-12-27");

    ApiException ex = assertThrows(ApiException.class, () -> stayService.rescheduleStay(13L, req));
    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
  }

  // --- Group 2: Date validation ---

  @Test
  void parseStrictDate_invalidFormatOrFakeDate_throws400() {
    ApiException badFormat = assertThrows(
        ApiException.class, () -> stayService.parseStrictDate("2026/12/25", "newDate"));
    assertEquals(HttpStatus.BAD_REQUEST, badFormat.getStatus());

    ApiException fakeDate = assertThrows(
        ApiException.class, () -> stayService.parseStrictDate("2026-02-31", "newDate"));
    assertEquals(HttpStatus.BAD_REQUEST, fakeDate.getStatus());
  }

  @Test
  void reschedule_sameAsCurrentCheckInDate_orBeforeToday_throws400() {
    Stay stayToday = buildStay(3L, LocalDate.of(2026, 12, 20), 2, 500_000, StayStatus.BOOKED);
    when(stayRepository.findById(3L)).thenReturn(Optional.of(stayToday));

    RescheduleStayRequest sameDateReq = new RescheduleStayRequest();
    sameDateReq.setNewDate("2026-12-20");
    ApiException sameEx = assertThrows(
        ApiException.class, () -> stayService.rescheduleStay(3L, sameDateReq));
    assertEquals(HttpStatus.BAD_REQUEST, sameEx.getStatus());

    RescheduleStayRequest pastDateReq = new RescheduleStayRequest();
    pastDateReq.setNewDate("2026-12-19");
    ApiException pastEx = assertThrows(
        ApiException.class, () -> stayService.rescheduleStay(3L, pastDateReq));
    assertEquals(HttpStatus.BAD_REQUEST, pastEx.getStatus());
  }

  // --- Group 3: PAW10 loyalty code & finalAmount ---

  @Test
  void complete_paw10RejectedFor1NightOrInvalidCode() {
    Stay oneNight = buildStay(13L, LocalDate.of(2026, 12, 18), 1, 200_000, StayStatus.BOOKED);
    when(stayRepository.findById(13L)).thenReturn(Optional.of(oneNight));

    CompleteStayRequest paw10Req = new CompleteStayRequest();
    paw10Req.setLoyaltyCode("PAW10");
    ApiException oneNightEx = assertThrows(
        ApiException.class, () -> stayService.completeStay(13L, paw10Req));
    assertEquals(HttpStatus.BAD_REQUEST, oneNightEx.getStatus());

    Stay twoNights = buildStay(12L, LocalDate.of(2026, 12, 18), 3, 750_000, StayStatus.BOOKED);
    when(stayRepository.findById(12L)).thenReturn(Optional.of(twoNights));

    CompleteStayRequest badCodeReq = new CompleteStayRequest();
    badCodeReq.setLoyaltyCode("VIP99");
    ApiException badCodeEx = assertThrows(
        ApiException.class, () -> stayService.completeStay(12L, badCodeReq));
    assertEquals(HttpStatus.BAD_REQUEST, badCodeEx.getStatus());
  }

  @Test
  void complete_paw10CalculatedOnTotalPriceOnly_andCappedAt100k() {
    // totalPrice = 1_250_000, totalFee = 60_000 => 10% of totalPrice = 125_000 -> capped at 100_000
    Stay stay = buildStay(14L, LocalDate.of(2026, 12, 16), 5, 1_250_000, StayStatus.BOOKED);
    stay.setTotalFee(60_000);
    when(stayRepository.findById(14L)).thenReturn(Optional.of(stay));
    when(stayRepository.save(any(Stay.class))).thenAnswer(inv -> inv.getArgument(0));

    CompleteStayRequest req = new CompleteStayRequest();
    req.setLoyaltyCode("PAW10");
    Stay completed = stayService.completeStay(14L, req);

    assertEquals(100_000, completed.getDiscount());
    assertEquals(1_250_000 + 60_000 - 100_000, completed.getFinalAmount());
    assertEquals(StayStatus.COMPLETED, completed.getStatus());
    assertEquals(LocalDate.of(2026, 12, 20), completed.getCompletedDate());
  }

  @Test
  void complete_noLoyaltyCode_discountIsZero_andFinalIncludesTotalFee() {
    Stay stay = buildStay(16L, LocalDate.of(2026, 12, 17), 2, 400_000, StayStatus.BOOKED);
    stay.setTotalFee(60_000);
    when(stayRepository.findById(16L)).thenReturn(Optional.of(stay));
    when(stayRepository.save(any(Stay.class))).thenAnswer(inv -> inv.getArgument(0));

    Stay completed = stayService.completeStay(16L, new CompleteStayRequest());

    assertEquals(0, completed.getDiscount());
    assertEquals(460_000, completed.getFinalAmount());
  }

  // --- Group 4: Valid state transitions ---

  @Test
  void onlyBookedCanCancelRescheduleOrComplete() {
    Stay cancelled = buildStay(4L, LocalDate.of(2026, 12, 28), 1, 200_000, StayStatus.CANCELLED);
    Stay completed = buildStay(5L, LocalDate.of(2026, 12, 15), 2, 500_000, StayStatus.COMPLETED);

    when(stayRepository.findById(4L)).thenReturn(Optional.of(cancelled));
    when(stayRepository.findById(5L)).thenReturn(Optional.of(completed));

    RescheduleStayRequest rescheduleReq = new RescheduleStayRequest();
    rescheduleReq.setNewDate("2026-12-27");

    assertEquals(HttpStatus.CONFLICT,
        assertThrows(ApiException.class, () -> stayService.cancelStay(4L)).getStatus());
    assertEquals(HttpStatus.CONFLICT,
        assertThrows(ApiException.class, () -> stayService.cancelStay(5L)).getStatus());

    assertEquals(HttpStatus.CONFLICT,
        assertThrows(ApiException.class, () -> stayService.rescheduleStay(4L, rescheduleReq)).getStatus());
    assertEquals(HttpStatus.CONFLICT,
        assertThrows(ApiException.class, () -> stayService.rescheduleStay(5L, rescheduleReq)).getStatus());

    assertEquals(HttpStatus.CONFLICT,
        assertThrows(ApiException.class, () -> stayService.completeStay(4L, null)).getStatus());
    assertEquals(HttpStatus.CONFLICT,
        assertThrows(ApiException.class, () -> stayService.completeStay(5L, null)).getStatus());
  }
}
