package pu.fmi.modelrent.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import pu.fmi.modelrent.exception.ModelRentException;
import pu.fmi.modelrent.external.BillingService;
import pu.fmi.modelrent.external.NotificationService;
import pu.fmi.modelrent.external.PaymentDeclinedException;
import pu.fmi.modelrent.model.AiModel;
import pu.fmi.modelrent.model.Client;
import pu.fmi.modelrent.model.Job;
import pu.fmi.modelrent.model.enums.JobStatus;
import pu.fmi.modelrent.model.enums.ModelSize;
import pu.fmi.modelrent.model.enums.Role;
import pu.fmi.modelrent.repository.ModelRepository;

/**
 * Приема, стартира, приключва и отказва задачи.
 *
 * <p>Правила:
 * - студентите не могат да ползват LARGE модели;
 * - месечната квота се брои от вече използваните токени + токените на новата задача;
 * - едно копие на модел изпълнява само една задача (RUNNING) наведнъж.
 *
 * <p>Версия 3 (нови правила):
 * - EXT-01: при приключване клиентът получава съобщение „Job #N completed“;
 *   ако имейл сървърът не работи, задачата пак е приключена;
 * - EXT-02: при приключване клиентът се таксува с цената на задачата, преди съобщението;
 *   ако картата е отказана, задачата остава RUNNING и нищо не се записва;
 *   задача с цена 0.00 не се таксува.
 */
public class JobService {

  private final ModelRepository modelRepository;
  private final PriceCalculator priceCalculator;
  private NotificationService notificationService;
  private BillingService billingService;
  private final List<Job> jobs = new ArrayList<>();

  /**
   * Всички зависимости идват отвън (dependency injection). В продукция се подават истинските
   * услуги (виж ModelRentApp), а в тестовете дубльори.
   */
  public JobService(ModelRepository modelRepository, PriceCalculator priceCalculator,
      NotificationService notificationService, BillingService billingService) {
    this.modelRepository = modelRepository;
    this.priceCalculator = priceCalculator;
    this.notificationService = notificationService;
    this.billingService = billingService;
  }

  public JobService(ModelRepository modelRepository, PriceCalculator priceCalculator) {
    this.modelRepository = modelRepository;
    this.priceCalculator = priceCalculator;
  }

  public Job submitJob(Client client, String modelName, long tokens) {
    if (client == null) {
      throw new ModelRentException("Client is required");
    }

    AiModel model = modelRepository.findByName(modelName);
    if (model == null) {
      throw new ModelRentException("Model not found");
    }

    if (client.getRole() == Role.STUDENT && model.getSize() == ModelSize.LARGE) {
      throw new ModelRentException("Role does not allow this model");
    }

    Role role = client.getRole();
    if (!role.hasUnlimitedQuota()
        && client.getUsedTokensThisMonth() + tokens > role.getMonthlyTokenQuota()) {
      throw new ModelRentException("Monthly quota exceeded");
    }

    BigDecimal price = priceCalculator.calculate(model, tokens, role);

    Job job = new Job((long) jobs.size() + 1, client, model, tokens, price);
    jobs.add(job);
    return job;
  }

  public Job startJob(Long jobId) {
    Job job = getExistingJob(jobId);

    if (job.getStatus() != JobStatus.QUEUED) {
      throw new ModelRentException("Job is not queued");
    }
    if (job.getModel().isBusy()) {
      throw new ModelRentException("Model is busy");
    }

    job.getModel().setBusy(true);
    job.setStatus(JobStatus.RUNNING);
    return job;
  }

  public Job completeJob(Long jobId) {
    Job job = getExistingJob(jobId);

    if (job.getStatus() != JobStatus.RUNNING) {
      throw new ModelRentException("Job is not running");
    }

    // EXT-02: първо парите. Ако банката откаже, нищо не променяме.
    if (billingService != null && job.getPrice().signum() > 0) {
      try {
        billingService.charge(job.getClient(), job.getPrice());
      } catch (PaymentDeclinedException e) {
        throw new ModelRentException("Payment declined");
      }
    }

    job.getModel().setBusy(false);
    job.getClient().addUsedTokens(job.getTokens());
    job.setStatus(JobStatus.COMPLETED);

    // EXT-01: съобщението е „хубаво е да го има“. Ако имейлът не тръгне, задачата пак е готова.
    if(notificationService != null){
      try {
        notificationService.send(job.getClient(), "Job #" + job.getId() + " completed");
      } catch (RuntimeException e) {
        System.err.println("Notification failed for job #" + job.getId() + ": " + e.getMessage());
      }
    }

    return job;
  }

  public Job cancelJob(Long jobId) {
    Job job = getExistingJob(jobId);

    if (job.getStatus() != JobStatus.QUEUED) {
      throw new ModelRentException("Only queued jobs can be canceled");
    }

    job.setStatus(JobStatus.CANCELED);
    return job;
  }

  /** Връща задачата с даденото id или null, ако няма такава. */
  public Job findJob(Long jobId) {
    return jobs.stream()
        .filter(job -> job.getId().equals(jobId))
        .findFirst()
        .orElse(null);
  }

  public List<Job> findAllJobs() {
    return jobs;
  }

  private Job getExistingJob(Long jobId) {
    Job job = findJob(jobId);
    if (job == null) {
      throw new ModelRentException("Job not found");
    }
    return job;
  }
}
