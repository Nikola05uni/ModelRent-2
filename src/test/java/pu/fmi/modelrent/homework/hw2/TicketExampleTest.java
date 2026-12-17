package pu.fmi.modelrent.homework.hw2;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pu.fmi.modelrent.exception.ModelRentException;
import pu.fmi.modelrent.model.AiModel;
import pu.fmi.modelrent.model.Client;
import pu.fmi.modelrent.model.enums.ModelSize;
import pu.fmi.modelrent.model.enums.Role;
import pu.fmi.modelrent.repository.ModelRepository;
import pu.fmi.modelrent.service.JobService;
import pu.fmi.modelrent.service.PriceCalculator;

/**
 * Пример за домашна работа 2: как се пише тест за тикет.
 *
 * <p>Тикет #100 (Иван, студент):
 * „Опитах да пусна задача на rodopi-large-1 и системата не ми позволи. Защо?“
 */
@ExtendWith(MockitoExtension.class)
class TicketExampleTest {

  @Mock private ModelRepository modelRepository;
  @Mock private PriceCalculator priceCalculator;

  private JobService jobService;

  private final AiModel large =
      new AiModel("rodopi-large-1", ModelSize.LARGE, new BigDecimal("1.20"));

  @BeforeEach
  void setUp() {
    jobService = new JobService(modelRepository, priceCalculator);
  }

  // Тикет #100: ОСНОВАТЕЛНО - системата наистина не позволява на студент да ползва LARGE модел.
  @Test
  void studentCannotUseLargeModel() {
    // Arrange
    Client ivan = new Client("Иван", Role.STUDENT);
    when(modelRepository.findByName("rodopi-large-1")).thenReturn(large);

    // Act + Assert
    assertThatThrownBy(() -> jobService.submitJob(ivan, "rodopi-large-1", 10_000))
        .isExactlyInstanceOf(ModelRentException.class)
        .hasMessage("Role does not allow this model");

    // задачата е спряна преди да се смята цена
    verifyNoInteractions(priceCalculator);
  }
}
