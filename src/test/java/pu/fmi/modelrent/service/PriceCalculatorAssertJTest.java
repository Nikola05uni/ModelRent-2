package pu.fmi.modelrent.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pu.fmi.modelrent.exception.ModelRentException;
import pu.fmi.modelrent.model.AiModel;
import pu.fmi.modelrent.model.enums.ModelSize;
import pu.fmi.modelrent.model.enums.Role;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.*;

public class PriceCalculatorAssertJTest {

    private PriceCalculator priceCalculator;
    private AiModel aiModel;

    @BeforeEach
    void setUp(){
        priceCalculator = new PriceCalculator();

        // Arrange
        aiModel = new AiModel(
                "trakia-medium-1",
                ModelSize.MEDIUM,
                new BigDecimal("0.40")
        );
    }

    @Test
    void testWithAssertJForTheFirstTime(){
        // Act
        BigDecimal actualValue =
                priceCalculator.calculate(aiModel, 10_000, Role.STUDENT);

        // Assert
        assertThat(actualValue)
                .isEqualByComparingTo("2.00")
                .isEqualByComparingTo("2.0")
                .isEqualByComparingTo("2")
                .isNotNull()
                .isNotNegative()
                .isPositive()
                .isGreaterThan(new BigDecimal("1.99"))
                .isBetween(new BigDecimal("1.99"), new BigDecimal("2.01"));
    }

    @Test
    void testIsEqualToTestTheScaleOfThePrice(){
        // Act
        BigDecimal actualValue =
                priceCalculator.calculate(aiModel, 10_000, Role.STUDENT);

        // Assert
        assertThat(actualValue)
                .isEqualTo("2.00")
                .isNotEqualTo("2.0")
                .isNotEqualTo("2");
    }

    @Test
    void testWhenModelIsNullExceptionIsThrown(){

        // Act
        assertThatThrownBy(() -> priceCalculator.calculate(null, 10_000, Role.PHD))
                .hasMessage("Model is required") // assert
                .isInstanceOf(ModelRentException.class) // assert
                .isInstanceOf(RuntimeException.class)
                .isExactlyInstanceOf(ModelRentException.class)
                .isNotExactlyInstanceOf(RuntimeException.class);

        // isExactlyInstanceOf  - тества, че класа на грешката е точният клас (наследник)
        // isInstanceOf         - тества, че класа е някои из между наследниците или родителя,
        //                        който го наследява
    }

    @Test
    void testWhenRoleIsNullExceptionIsThrown(){
        assertThatExceptionOfType(ModelRentException.class)
                .isThrownBy(() -> priceCalculator.calculate(aiModel, 10_000, null))
                .withMessage("Role is required");
    }

    @Test
    void testWhenParamsArePassedExceptionIsNotThrown(){
        assertThatNoException()
                .isThrownBy(() -> priceCalculator.calculate(aiModel, 10_000, Role.PHD));
    }


}
