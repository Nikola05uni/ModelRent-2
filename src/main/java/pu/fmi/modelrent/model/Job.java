package pu.fmi.modelrent.model;

import java.math.BigDecimal;
import pu.fmi.modelrent.model.enums.JobStatus;

/** Задача, изпратена от клиент към конкретно копие на модел. */
public class Job {

  private final Long id;
  private final Client client;
  private final AiModel model;
  private final long tokens;
  private final BigDecimal price;
  private JobStatus status;

  public Job(Long id, Client client, AiModel model, long tokens, BigDecimal price) {
    this.id = id;
    this.client = client;
    this.model = model;
    this.tokens = tokens;
    this.price = price;
    this.status = JobStatus.QUEUED;
  }

  public Long getId() {
    return id;
  }

  public Client getClient() {
    return client;
  }

  public AiModel getModel() {
    return model;
  }

  public long getTokens() {
    return tokens;
  }

  public BigDecimal getPrice() {
    return price;
  }

  public JobStatus getStatus() {
    return status;
  }

  public void setStatus(JobStatus status) {
    this.status = status;
  }
}
