package pu.fmi.modelrent.homework.hw2;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pu.fmi.modelrent.exception.ModelRentException;
import pu.fmi.modelrent.external.BillingService;
import pu.fmi.modelrent.external.NotificationService;
import pu.fmi.modelrent.external.PaymentDeclinedException;
import pu.fmi.modelrent.model.Client;
import pu.fmi.modelrent.model.Job;
import pu.fmi.modelrent.model.enums.JobStatus;
import pu.fmi.modelrent.model.enums.Role;
import pu.fmi.modelrent.repository.ModelRepository;
import pu.fmi.modelrent.service.JobService;
import pu.fmi.modelrent.service.PriceCalculator;

/** Домашна работа 2: Поддръжката на ModelRent. */
@ExtendWith(MockitoExtension.class)
class JobServiceTicketsTest {

  @Mock private BillingService billingService;
  @Mock private NotificationService notificationService;

  private JobService jobService;

  @BeforeEach
  void setUp() {
    jobService = new JobService(
        new ModelRepository(), new PriceCalculator(), notificationService, billingService);
  }

  private Job startJob(Client client, String modelName, long tokens) {
    Job job = jobService.submitJob(client, modelName, tokens);
    jobService.startJob(job.getId());
    return job;
  }

  // ==================== Част 1. Тестът, на който никой не вярва ====================

  // 1а. При изпълнението на стария тест 6 от 50 опита паднаха с ModelRentException: Payment declined.
  // Тестът е бавен, защото истинските симулации на банката и SMTP изчакват съответно 1,5 и 2 секунди (успешен опит около 3,5 секунди, отказан около 1,5).
  // Пада непредвидимо, защото BillingService отказва случайно приблизително едно от десет плащания; с mock обекти премахваме и изчакването, и случайността.
  // 1б. Нов тест с контролирани външни зависимости.
  @Test
  void completeJobSuccessfully() {
    // Arrange
    Client ana = new Client("Ана", Role.STUDENT);
    Job job = startJob(ana, "maritsa-small-1", 10_000);

    // Act
    jobService.completeJob(job.getId());

    // Assert
    assertThat(job.getStatus()).isEqualTo(JobStatus.COMPLETED);
    assertThat(job.getModel().isBusy()).isFalse();
    assertThat(ana.getUsedTokensThisMonth()).isEqualTo(10_000L);
    assertThat(job.getPrice()).isEqualByComparingTo("0.50");

    InOrder order = inOrder(billingService, notificationService);
    order.verify(billingService, times(1)).charge(ana, job.getPrice());
    order.verify(notificationService, times(1)).send(ana, "Job #1 completed");
    verifyNoMoreInteractions(billingService, notificationService);
  }

  // ==================== Част 2. Пощенската кутия: основателно или не? ====================

  // Тикет #101: НЕОСНОВАТЕЛНО - задачата остава RUNNING и моделът е зает, но токени не се добавят и имейл не се изпраща.
  @Test
  void declinedPaymentLeavesJobRunningWithoutAddingTokensOrSendingEmail() {
    // Arrange
    Client ana = spy(new Client("Ана", Role.STUDENT));
    Job job = startJob(ana, "maritsa-small-1", 10_000);
    doThrow(new PaymentDeclinedException("Card declined"))
        .when(billingService).charge(ana, job.getPrice());

    // Act + Assert
    assertThatThrownBy(() -> jobService.completeJob(job.getId()))
        .isExactlyInstanceOf(ModelRentException.class)
        .hasMessage("Payment declined");

    assertThat(job.getStatus()).isEqualTo(JobStatus.RUNNING);
    assertThat(job.getModel().isBusy()).isTrue();
    assertThat(ana.getUsedTokensThisMonth()).isZero();
    verify(ana, never()).addUsedTokens(anyLong());
    verify(billingService, times(1)).charge(ana, job.getPrice());
    verifyNoMoreInteractions(billingService);
    verifyNoInteractions(notificationService);
  }

  // Тикет #102: НЕОСНОВАТЕЛНО - цената е 0.00 и задачата приключва с имейл, без никакъв опит за плащане.
  @Test
  void zeroPriceJobDoesNotCallBillingService() {
    // Arrange
    Client maria = new Client("Мария", Role.PHD);
    Job job = startJob(maria, "maritsa-small-1", 1);

    // Проверяваме реално изчислената цена преди приключването.
    assertThat(job.getPrice()).isEqualByComparingTo("0.00");

    // Act
    jobService.completeJob(job.getId());

    // Assert
    verify(billingService, never()).charge(any(), any());
    verifyNoInteractions(billingService);
    assertThat(job.getStatus()).isEqualTo(JobStatus.COMPLETED);
    assertThat(job.getModel().isBusy()).isFalse();
    verify(notificationService, times(1)).send(maria, "Job #1 completed");
    verifyNoMoreInteractions(notificationService);
  }

  // Тикет #103: НЕОСНОВАТЕЛНО - въпреки неуспешния имейл задачата е приключена и плащането е извършено правилно.
  @Test
  void notificationFailureDoesNotUndoCompletedJob() {
    // Arrange
    Client georgi = new Client("Георги", Role.PARTNER);
    Job job = startJob(georgi, "maritsa-small-1", 10_000);
    doThrow(new RuntimeException("SMTP server unavailable"))
        .when(notificationService).send(georgi, "Job #1 completed");

    // Act + Assert
    assertThatNoException().isThrownBy(() -> jobService.completeJob(job.getId()));

    assertThat(job.getStatus()).isEqualTo(JobStatus.COMPLETED);
    assertThat(job.getModel().isBusy()).isFalse();
    assertThat(georgi.getUsedTokensThisMonth()).isEqualTo(10_000L);
    assertThat(job.getPrice()).isEqualByComparingTo("1.00");

    InOrder order = inOrder(billingService, notificationService);
    order.verify(billingService, times(1)).charge(georgi, job.getPrice());
    order.verify(notificationService, times(1)).send(georgi, "Job #1 completed");
    verifyNoMoreInteractions(billingService, notificationService);
  }

  // Тикет #104: НЕОСНОВАТЕЛНО - има два опита за плащане, но само вторият е успешен, а токените и имейлът се отчитат веднъж.
  @Test
  void retryAfterDeclinedPaymentCompletesJobOnlyOnce() {
    // Arrange
    Client ana = spy(new Client("Ана", Role.STUDENT));
    Job job = startJob(ana, "maritsa-small-1", 10_000);
    doThrow(new PaymentDeclinedException("Card declined"))
        .doNothing().when(billingService).charge(ana, job.getPrice());

    // Първи опит: банката отказва.
    assertThatThrownBy(() -> jobService.completeJob(job.getId()))
        .isExactlyInstanceOf(ModelRentException.class)
        .hasMessage("Payment declined");

    // Между двата опита няма промяна на състоянието.
    assertThat(job.getStatus()).isEqualTo(JobStatus.RUNNING);
    assertThat(job.getModel().isBusy()).isTrue();
    assertThat(ana.getUsedTokensThisMonth()).isZero();
    verify(ana, never()).addUsedTokens(anyLong());
    verify(billingService, times(1)).charge(ana, job.getPrice());
    verifyNoInteractions(notificationService);

    // Втори опит: банката приема.
    assertThatNoException().isThrownBy(() -> jobService.completeJob(job.getId()));

    // Assert
    assertThat(job.getStatus()).isEqualTo(JobStatus.COMPLETED);
    assertThat(job.getModel().isBusy()).isFalse();
    assertThat(ana.getUsedTokensThisMonth()).isEqualTo(10_000L);
    assertThat(job.getPrice()).isEqualByComparingTo("0.50");

    verify(billingService, times(2)).charge(ana, job.getPrice());
    verify(ana, times(1)).addUsedTokens(10_000L);
    verify(ana, times(1)).addUsedTokens(anyLong());
    verify(notificationService, times(1)).send(ana, "Job #1 completed");
    verifyNoMoreInteractions(billingService, notificationService);
  }

  // Тикет #105: ОСНОВАТЕЛНО - макар задачата да е безплатна, използваният един токен се отчита към месечната квота.
  @Test
  void zeroPriceJobStillConsumesOneTokenFromQuota() {
    // Arrange
    Client maria = new Client("Мария", Role.PHD);
    Job job = startJob(maria, "maritsa-small-1", 1);
    assertThat(job.getPrice()).isEqualByComparingTo("0.00");
    assertThat(maria.getUsedTokensThisMonth()).isZero();

    // Act
    jobService.completeJob(job.getId());

    // Assert
    assertThat(job.getStatus()).isEqualTo(JobStatus.COMPLETED);
    assertThat(maria.getUsedTokensThisMonth()).isEqualTo(1L);
    verifyNoInteractions(billingService);
    verify(notificationService, times(1)).send(maria, "Job #1 completed");
  }
}
