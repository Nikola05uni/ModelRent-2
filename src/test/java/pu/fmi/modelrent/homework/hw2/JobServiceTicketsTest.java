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


  @Test
  void completeJobSuccessfully() {
    Client ana = new Client("Ана", Role.STUDENT);
    Job job = startJob(ana, "maritsa-small-1", 10_000);

    jobService.completeJob(job.getId());

    assertThat(job.getStatus()).isEqualTo(JobStatus.COMPLETED);
    assertThat(job.getModel().isBusy()).isFalse();
    assertThat(ana.getUsedTokensThisMonth()).isEqualTo(10_000L);
    assertThat(job.getPrice()).isEqualByComparingTo("0.50");

    InOrder order = inOrder(billingService, notificationService);
    order.verify(billingService, times(1)).charge(ana, job.getPrice());
    order.verify(notificationService, times(1)).send(ana, "Job #1 completed");
    verifyNoMoreInteractions(billingService, notificationService);
  }


  @Test
  void declinedPaymentLeavesJobRunningWithoutAddingTokensOrSendingEmail() {
    Client ana = spy(new Client("Ана", Role.STUDENT));
    Job job = startJob(ana, "maritsa-small-1", 10_000);
    doThrow(new PaymentDeclinedException("Card declined"))
        .when(billingService).charge(ana, job.getPrice());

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

  @Test
  void zeroPriceJobDoesNotCallBillingService() {
    Client maria = new Client("Мария", Role.PHD);
    Job job = startJob(maria, "maritsa-small-1", 1);

    assertThat(job.getPrice()).isEqualByComparingTo("0.00");

    jobService.completeJob(job.getId());

    verify(billingService, never()).charge(any(), any());
    verifyNoInteractions(billingService);
    assertThat(job.getStatus()).isEqualTo(JobStatus.COMPLETED);
    assertThat(job.getModel().isBusy()).isFalse();
    verify(notificationService, times(1)).send(maria, "Job #1 completed");
    verifyNoMoreInteractions(notificationService);
  }

  @Test
  void notificationFailureDoesNotUndoCompletedJob() {
    Client georgi = new Client("Георги", Role.PARTNER);
    Job job = startJob(georgi, "maritsa-small-1", 10_000);
    doThrow(new RuntimeException("SMTP server unavailable"))
        .when(notificationService).send(georgi, "Job #1 completed");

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

  @Test
  void retryAfterDeclinedPaymentCompletesJobOnlyOnce() {
    Client ana = spy(new Client("Ана", Role.STUDENT));
    Job job = startJob(ana, "maritsa-small-1", 10_000);
    doThrow(new PaymentDeclinedException("Card declined"))
        .doNothing().when(billingService).charge(ana, job.getPrice());

    assertThatThrownBy(() -> jobService.completeJob(job.getId()))
        .isExactlyInstanceOf(ModelRentException.class)
        .hasMessage("Payment declined");

    assertThat(job.getStatus()).isEqualTo(JobStatus.RUNNING);
    assertThat(job.getModel().isBusy()).isTrue();
    assertThat(ana.getUsedTokensThisMonth()).isZero();
    verify(ana, never()).addUsedTokens(anyLong());
    verify(billingService, times(1)).charge(ana, job.getPrice());
    verifyNoInteractions(notificationService);

    assertThatNoException().isThrownBy(() -> jobService.completeJob(job.getId()));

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

  @Test
  void zeroPriceJobStillConsumesOneTokenFromQuota() {
    Client maria = new Client("Мария", Role.PHD);
    Job job = startJob(maria, "maritsa-small-1", 1);
    assertThat(job.getPrice()).isEqualByComparingTo("0.00");
    assertThat(maria.getUsedTokensThisMonth()).isZero();

    jobService.completeJob(job.getId());

    assertThat(job.getStatus()).isEqualTo(JobStatus.COMPLETED);
    assertThat(maria.getUsedTokensThisMonth()).isEqualTo(1L);
    verifyNoInteractions(billingService);
    verify(notificationService, times(1)).send(maria, "Job #1 completed");
  }
}
