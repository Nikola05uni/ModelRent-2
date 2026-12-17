package pu.fmi.modelrent;

import pu.fmi.modelrent.external.BillingService;
import pu.fmi.modelrent.external.NotificationService;
import pu.fmi.modelrent.model.Client;
import pu.fmi.modelrent.model.Job;
import pu.fmi.modelrent.model.enums.Role;
import pu.fmi.modelrent.repository.ModelRepository;
import pu.fmi.modelrent.service.JobService;
import pu.fmi.modelrent.service.PriceCalculator;

/**
 * Така се сглобява приложението в продукция: с истинските услуги.
 *
 * <p>Пуснете main и вижте колко време отнема една задача. После си представете 50 теста така.
 */
public class ModelRentApp {

  public static void main(String[] args) {
    JobService jobService = new JobService(
        new ModelRepository(),
        new PriceCalculator(),
        new NotificationService(),
        new BillingService());

    long start = System.currentTimeMillis();
    Job job = jobService.submitJob(new Client("Ана", Role.STUDENT), "maritsa-small-1", 10_000);
    jobService.startJob(job.getId());
    jobService.completeJob(job.getId());
    System.out.println("Задача #" + job.getId() + ": " + job.getStatus()
        + " за " + (System.currentTimeMillis() - start) + " ms");
  }
}
