package pu.fmi.modelrent.external;

import pu.fmi.modelrent.model.Client;

/**
 * Изпраща съобщение на клиента (в продукция: имейл през SMTP сървъра на университета).
 *
 * <p>За учебни цели само симулира мрежата: чака 2 секунди и печата в конзолата. В истинския
 * проект тук би имало връзка към SMTP сървър, а всеки тест, който я ползва, би изпратил
 * истински имейл на истински човек.
 */
public class NotificationService {

  private static final long SMTP_ROUND_TRIP_MILLIS = 2_000;

  public void send(Client client, String message) {
    try {
      Thread.sleep(SMTP_ROUND_TRIP_MILLIS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
    System.out.println("[SMTP] Изпратен имейл до " + client.getName() + ": " + message);
  }
}
