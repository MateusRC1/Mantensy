package br.com.mantensy.dto.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

@Documented
@Constraint(validatedBy = AnoVeiculoValidoValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface AnoVeiculoValido {

	String message() default "O ano deve estar entre 1886 e o próximo ano";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};
}
