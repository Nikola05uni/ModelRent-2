package pu.fmi.modelrent.model.enums;

import java.math.BigDecimal;

/**
 * Роля на клиента в платформата.
 * Всяка роля има отстъпка (в проценти) и месечна квота от токени.
 * Квота -1 означава "без ограничение".
 */
public enum Role {
  STUDENT(50, 200_000),
  PHD(30, 500_000),
  TEACHER(20, 500_000),
  PARTNER(0, -1);

  private final int discountPercent;
  private final long monthlyTokenQuota;

  Role(int discountPercent, long monthlyTokenQuota) {
    this.discountPercent = discountPercent;
    this.monthlyTokenQuota = monthlyTokenQuota;
  }

  public int getDiscountPercent() {
    return discountPercent;
  }

  public BigDecimal getDiscount() {
    return BigDecimal.valueOf(discountPercent).movePointLeft(2);
  }

  public long getMonthlyTokenQuota() {
    return monthlyTokenQuota;
  }

  public boolean hasUnlimitedQuota() {
    return monthlyTokenQuota < 0;
  }
}
