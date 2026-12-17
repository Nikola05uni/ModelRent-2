package pu.fmi.modelrent.external;

import java.math.BigDecimal;
import java.util.Random;
import pu.fmi.modelrent.model.Client;

/**
 * Таксува клиента (в продукция: плащане с карта през банката).
 *
 * <p>За учебни цели само симулира банката:
 * - всяко плащане отнема 1,5 секунди (бавно);
 * - печата, че е изтеглило пари (страничен ефект: в продукция това са истински пари);
 * - около 1 от 10 плащания е отказано, без да можем да кажем кое (непредвидимо).
 */
public class BillingService {

  private static final long BANK_ROUND_TRIP_MILLIS = 1_500;

  private final Random bank = new Random();

  /**
   * Изтегля сумата от картата на клиента.
   *
   * @throws PaymentDeclinedException ако банката откаже плащането
   */
  public void charge(Client client, BigDecimal amount) {
    try {
      Thread.sleep(BANK_ROUND_TRIP_MILLIS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
    if (bank.nextInt(10) == 0) {
      throw new PaymentDeclinedException("Card declined");
    }
    System.out.println("[БАНКА] Изтеглени " + amount + " EUR от картата на " + client.getName());
  }
}
