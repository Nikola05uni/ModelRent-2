package pu.fmi.modelrent.external;

/** Банката е отказала плащането: няма наличност, картата е блокирана, изтекла е и т.н. */
public class PaymentDeclinedException extends RuntimeException {

  public PaymentDeclinedException(String message) {
    super(message);
  }
}
