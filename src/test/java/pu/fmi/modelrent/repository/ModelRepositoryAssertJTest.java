package pu.fmi.modelrent.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pu.fmi.modelrent.model.AiModel;
import pu.fmi.modelrent.model.enums.ModelSize;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

public class ModelRepositoryAssertJTest {

    private ModelRepository modelRepository;

    @BeforeEach
    void setUp(){
        modelRepository = new ModelRepository();
    }

    @Test
    void testFindAllReturnsAllModelsWithAssertJ(){
        // Arrange + Act
        List<AiModel> models = modelRepository.findAll();

        // Assert
        assertThat(models)
                .hasSize(4)
                .isNotNull()
                .isNotEmpty()
                .extracting(aiModel -> aiModel.getName())
                .containsExactly(
                        "maritsa-small-1",
                        "maritsa-small-2",
                        "trakia-medium-1",
                        "rodopi-large-1"
                ).containsExactlyInAnyOrder(
                        "rodopi-large-1",
                        "maritsa-small-2",
                        "trakia-medium-1",
                        "maritsa-small-1"
                );
    }

    @Test
    // testThatFindAllReturnsAllNotBusyModels
    void testThatFindAllReturnsNoSingeBusyModel(){

        var models = modelRepository.findAll();

        assertThat(models)
                .hasSize(4)
                .noneMatch(aiModel -> aiModel.isBusy())
                .allMatch(aiModel -> !aiModel.isBusy())
                .extracting(aiModel -> aiModel.isBusy())
                .containsExactly(false, false, false, false);
    }

    @Test
    void testThatFindAll_UsingTuples(){

        var models = modelRepository.findAll();

        assertThat(models)
                .extracting(
                        aiModel -> aiModel.getName(),
                        aiModel -> aiModel.getSize()
                )
                .contains(
                        tuple("trakia-medium-1", ModelSize.MEDIUM),
                        tuple("rodopi-large-1", ModelSize.LARGE)
                );
    }

    @Test
    void testThatSmallModelsExists(){

        var models = modelRepository.findAll();

        assertThat(models)
                .filteredOn(aiModel -> aiModel.getSize().equals(ModelSize.SMALL))
                .extracting(aiModel -> aiModel.getName())
                .containsExactlyInAnyOrder("maritsa-small-2", "maritsa-small-1");

    }

    @Test
    void testThatModelThatDoNotExistsInTheSystemReturnsNull(){
        // Arrange
        String name = "gabrovo-yantra-small-1";

        // Act
        AiModel model = modelRepository.findByName(name);

        assertThat(model).isNull();
    }

}
