package br.com.mantensy.dto.validation;

import br.com.mantensy.service.ValidadorAnoVeiculo;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class AnoVeiculoValidoValidator implements ConstraintValidator<AnoVeiculoValido, Integer> {

	@Override
	public boolean isValid(Integer ano, ConstraintValidatorContext context) {
		return ValidadorAnoVeiculo.ehValido(ano);
	}
}
