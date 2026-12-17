package pu.fmi.modelrent.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import pu.fmi.modelrent.model.Client;
import pu.fmi.modelrent.model.Job;
import pu.fmi.modelrent.model.enums.Role;
import pu.fmi.modelrent.repository.ModelRepository;

import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
public class JobServiceSpyTest {

    private JobService jobService;

    @Spy private ModelRepository modelRepository;
    @Spy private PriceCalculator priceCalculator;

    @BeforeEach
    void setUp(){
    //    modelRepository = spy(ModelRepository.class);
    //    priceCalculator = spy(PriceCalculator.class);
        jobService = new JobService(modelRepository, priceCalculator);
    }

    @Test
    void testThatSpyDependencyCallsRealLogicMethod_NotMocked(){
        Client client = new Client("Ivan", Role.STUDENT);

        Job job = jobService.submitJob(
                client,
                "trakia-medium-1",
                10_000
        );

        assertThat(job.getPrice()).isEqualByComparingTo("2.00");

        verify(modelRepository).findByName("trakia-medium-1");

        // argument matcher:
        // any
        // anyLong
        // any(class)
        // eq(10_000)

        verify(priceCalculator).calculate(any(), eq(10_000L), any());
    }

    @Test
    void testThatLargeModelIsDeleted(){
        Client client = new Client("Ivan", Role.PARTNER);

        doReturn(null)
                .when(modelRepository)
                .findByName("rodopi-large-1");

        assertThatThrownBy(() -> jobService.submitJob(
                client,
                "rodopi-large-1",
                10_000
        )).hasMessage("Model not found");


        Job job = jobService.submitJob(
                client,
                "maritsa-small-1",
                10_000
        );

        assertThat(job.getModel().getName()).isEqualTo("maritsa-small-1");
    }
}
