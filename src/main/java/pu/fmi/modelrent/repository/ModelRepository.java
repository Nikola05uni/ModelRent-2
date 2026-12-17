package pu.fmi.modelrent.repository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import pu.fmi.modelrent.model.AiModel;
import pu.fmi.modelrent.model.enums.ModelSize;

/** Каталог с копията на моделите, инсталирани на сървърите. Пази данните в паметта. */
public class ModelRepository {

  private final List<AiModel> models = new ArrayList<>();

  public ModelRepository() {
    models.add(new AiModel("maritsa-small-1", ModelSize.SMALL, new BigDecimal("0.10")));
    models.add(new AiModel("maritsa-small-2", ModelSize.SMALL, new BigDecimal("0.10")));
    models.add(new AiModel("trakia-medium-1", ModelSize.MEDIUM, new BigDecimal("0.40")));
    models.add(new AiModel("rodopi-large-1", ModelSize.LARGE, new BigDecimal("1.20")));
  }

  /** Връща модела с даденото име или null, ако няма такъв. */
  public AiModel findByName(String name) {
    return models.stream()
        .filter(model -> model.getName().equals(name))
        .findFirst()
        .orElse(null);
  }

  /** Връща първото свободно копие с дадения размер или null, ако всички са заети. */
  public AiModel findFreeBySize(ModelSize size) {
    return models.stream()
        .filter(model -> model.getSize() == size)
        .filter(model -> !model.isBusy())
        .findFirst()
        .orElse(null);
  }

  public List<AiModel> findAll() {
    return models;
  }
}
