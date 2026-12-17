package pu.fmi.modelrent.model;

import java.math.BigDecimal;
import pu.fmi.modelrent.model.enums.ModelSize;

/**
 * Едно копие на AI модел, инсталирано на една видеокарта във ФМИ.
 * Изпълнява само една задача наведнъж: докато задачата върви, моделът е зает.
 */
public class AiModel {

  private final String name;
  private final ModelSize size;
  private final BigDecimal pricePer1000Tokens;
  private boolean busy;

  public AiModel(String name, ModelSize size, BigDecimal pricePer1000Tokens) {
    this.name = name;
    this.size = size;
    this.pricePer1000Tokens = pricePer1000Tokens;
    this.busy = false;
  }

  public String getName() {
    return name;
  }

  public ModelSize getSize() {
    return size;
  }

  public BigDecimal getPricePer1000Tokens() {
    return pricePer1000Tokens;
  }

  public boolean isBusy() {
    return busy;
  }

  public void setBusy(boolean busy) {
    this.busy = busy;
  }
}
