package pu.fmi.modelrent.model.enums;

/**
 * Позволени преходи:
 * QUEUED -> RUNNING -> COMPLETED
 * QUEUED -> CANCELED
 */
public enum JobStatus {
  QUEUED,
  RUNNING,
  COMPLETED,
  CANCELED
}
