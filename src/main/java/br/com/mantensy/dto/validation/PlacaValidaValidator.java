package br.com.mantensy.dto.validation;

import br.com.mantensy.service.NormalizadorPlaca;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class PlacaValidaValidator implements ConstraintValidator<PlacaValida, String> {

	@Override
	public boolean isValid(String placa, ConstraintValidatorContext context) {
		return placa == null || placa.isBlank() || NormalizadorPlaca.ehValida(placa);
	}
}
