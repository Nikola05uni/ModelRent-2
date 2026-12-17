package pu.fmi.modelrent.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import pu.fmi.modelrent.exception.ModelRentException;
import pu.fmi.modelrent.model.AiModel;
import pu.fmi.modelrent.model.enums.Role;

/**
 * Правила за цената:
 * 1. цена = токени / 1000 * цена на модела за 1000 токена
 * 2. отстъпка според ролята (STUDENT -50%, PHD -30%, TEACHER -20%, PARTNER 0%)
 * 3. над 1 000 000 токена: допълнително -10% (отстъпка за обем)
 * 4. закръгляне до 2 знака (HALF_UP)
 * 5. модел null, роля null или токени <= 0: изключение
 */
public class PriceCalculator {

  static final long VOLUME_DISCOUNT_THRESHOLD = 1_000_000;
  private static final BigDecimal VOLUME_DISCOUNT = new BigDecimal("0.10");
  private static final BigDecimal THOUSAND = new BigDecimal("1000");

  public BigDecimal calculate(AiModel model, long tokens, Role role) {
    if (model == null) {
      throw new ModelRentException("Model is required");
    }
    if (role == null) {
      throw new ModelRentException("Role is required");
    }
    if (tokens <= 0) {
      throw new ModelRentException("Tokens must be positive");
    }

    BigDecimal price =
        BigDecimal.valueOf(tokens).divide(THOUSAND).multiply(model.getPricePer1000Tokens());

    price = price.multiply(BigDecimal.ONE.subtract(role.getDiscount()));

    if (tokens > VOLUME_DISCOUNT_THRESHOLD) {
      price = price.multiply(BigDecimal.ONE.subtract(VOLUME_DISCOUNT));
    }

    return price.setScale(2, RoundingMode.HALF_UP);
  }
}
