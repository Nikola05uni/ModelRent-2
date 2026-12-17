package pu.fmi.modelrent.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pu.fmi.modelrent.exception.ModelRentException;
import pu.fmi.modelrent.model.AiModel;
import pu.fmi.modelrent.model.Client;
import pu.fmi.modelrent.model.Job;
import pu.fmi.modelrent.model.enums.ModelSize;
import pu.fmi.modelrent.model.enums.Role;
import pu.fmi.modelrent.repository.ModelRepository;

import java.math.BigDecimal;

import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
public class JobServiceMockTest {

    private JobService jobService;

    @Mock private ModelRepository modelRepository;

    @Mock private PriceCalculator priceCalculator;

    private AiModel small =
          new AiModel("maritsa-small-1",
                  ModelSize.SMALL,
                  new BigDecimal("0.10")
          );

    private AiModel large =
            new AiModel("rodopi-large-1",
                    ModelSize.LARGE,
                    new BigDecimal( "1.20")
            );

    @BeforeEach
    void setUp(){
//        modelRepository = mock(ModelRepository.class);
//        priceCalculator = mock(PriceCalculator.class);

        jobService = new JobService(modelRepository, priceCalculator);
    }

    @Test
    void testWithMocksForFirstTime(){
        Client client = new Client("Ivan", Role.STUDENT);

        when(modelRepository.findByName(small.getName()))
                .thenReturn(small);

        // any() - обект от клас
        // anyLong() -> стойност, която е long

        when(priceCalculator.calculate(any(AiModel.class), anyLong(), any(Role.class)))
                .thenReturn(new BigDecimal("9.99"));

        Job job = jobService.submitJob(client, small.getName(), 10_000);

        assertThat(job.getPrice()).isEqualByComparingTo("9.99");
        assertThat(job.getModel().getSize()).isEqualTo(ModelSize.SMALL);
        assertThat(job.getTokens()).isEqualTo(10_000L);

        // verify - проверява (assert-ва), че има интеракция (метода е извикан)
        // в рамките на това, което тестваме

        // verify(modelRepository) == verify(modelRepository, times(1))
        // assert
        verify(modelRepository).findByName(small.getName());
        verify(modelRepository, times(1)).findByName(small.getName());

        verifyNoMoreInteractions(modelRepository);

        // 1
        verify(priceCalculator).calculate(job.getModel(), job.getTokens(), client.getRole());

        // 2
        verify(priceCalculator, times(1)).calculate(job.getModel(), job.getTokens(), client.getRole());
    }


    @Test
    void testThatWeDoNotMock_SoDefaultWillBeReturned(){
        Client client = new Client("Ivan", Role.STUDENT);

        assertThatThrownBy(() -> jobService.submitJob(client, small.getName(), 10_000))
                .isExactlyInstanceOf(ModelRentException.class)
                .hasMessage("Model not found");

        // Ще върне, че има интеракция, макар и да не съм задал очаквано поведение
        // с when(...)
        verify(modelRepository).findByName(small.getName());

        // Проверка на интеракция с обекта и негов конкретен метод - calculate
        verify(priceCalculator, times(0)).calculate(any(), anyLong(), any());
        verify(priceCalculator, never()).calculate(any(), anyLong(), any());

        // Проверка на интеракция с обекта - без значение от метода
        verifyNoInteractions(priceCalculator);
    }

    @Test
    void testThatCalculatorThrowsExceptionAndProcessIsStopped(){
        Client client = new Client("Ivan", Role.STUDENT);

        when(modelRepository.findByName(small.getName()))
                .thenReturn(small);

        when(priceCalculator.calculate(any(), anyLong(), any()))
                .thenThrow(new ModelRentException("Tokens must be positive"));

        assertThatThrownBy(() -> jobService.submitJob(client, small.getName(), 0L))
                .isExactlyInstanceOf(ModelRentException.class)
                .hasMessage("Tokens must be positive");

        verify(modelRepository).findByName(small.getName());
        verify(priceCalculator).calculate(any(), anyLong(), any());
    }

    @Test
    void testThatMonthlyQuotaIsExceeded(){
        Client client = new Client("Ivan", Role.STUDENT);
        client.addUsedTokens(150_000);

        when(modelRepository.findByName(small.getName())).thenReturn(small);

        assertThatThrownBy(() -> jobService.submitJob(client, small.getName(), 50_001))
                .isExactlyInstanceOf(ModelRentException.class)
                .hasMessage("Monthly quota exceeded");

        verify(modelRepository).findByName(anyString());
        verifyNoInteractions(priceCalculator);
    }
}
