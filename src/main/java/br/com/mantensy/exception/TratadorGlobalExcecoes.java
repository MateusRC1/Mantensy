package br.com.mantensy.exception;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class TratadorGlobalExcecoes {

	@ExceptionHandler(FotoVeiculoInvalidaException.class)
	public ResponseEntity<RespostaErro> tratarFotoVeiculoInvalida(FotoVeiculoInvalidaException exception) {
		HttpStatus status = HttpStatus.BAD_REQUEST;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Foto inválida",
				exception.getMessage(),
				Map.of());
		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler({FotoVeiculoExcedeLimiteException.class, MaxUploadSizeExceededException.class})
	public ResponseEntity<RespostaErro> tratarFotoVeiculoAcimaDoLimite(RuntimeException exception) {
		HttpStatus status = HttpStatus.PAYLOAD_TOO_LARGE;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Foto acima do limite",
				"A foto excede os limites permitidos.",
				Map.of());
		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(FotoVeiculoNaoEncontradaException.class)
	public ResponseEntity<RespostaErro> tratarFotoVeiculoNaoEncontrada(
			FotoVeiculoNaoEncontradaException exception) {
		HttpStatus status = HttpStatus.NOT_FOUND;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Não encontrado",
				exception.getMessage(),
				Map.of());
		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(FalhaArmazenamentoFotoVeiculoException.class)
	public ResponseEntity<RespostaErro> tratarFalhaArmazenamentoFotoVeiculo(
			FalhaArmazenamentoFotoVeiculoException exception) {
		HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Falha ao processar foto",
				exception.getMessage(),
				Map.of());
		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(IntegracaoTelegramIndisponivelException.class)
	public ResponseEntity<RespostaErro> tratarIntegracaoTelegramIndisponivel(
			IntegracaoTelegramIndisponivelException exception) {
		HttpStatus status = HttpStatus.SERVICE_UNAVAILABLE;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Serviço temporariamente indisponível",
				exception.getMessage(),
				Map.of());
		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<RespostaErro> tratarCorpoInvalido(HttpMessageNotReadableException exception) {
		HttpStatus status = HttpStatus.BAD_REQUEST;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Requisição inválida",
				"Corpo da requisição inválido.",
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<RespostaErro> tratarConflitoDeIntegridade(DataIntegrityViolationException exception) {
		HttpStatus status = HttpStatus.CONFLICT;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Conflito",
				"Não foi possível concluir a operação devido a um conflito nos dados.",
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(AcessoNegadoException.class)
	public ResponseEntity<RespostaErro> tratarAcessoNegado(AcessoNegadoException exception) {
		HttpStatus status = HttpStatus.FORBIDDEN;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Acesso negado",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler({CredenciaisInvalidasException.class, UsuarioNaoAutenticadoException.class})
	public ResponseEntity<RespostaErro> tratarNaoAutorizado(RuntimeException exception) {
		HttpStatus status = HttpStatus.UNAUTHORIZED;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Não autorizado",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(EmailNaoVerificadoException.class)
	public ResponseEntity<RespostaErro> tratarEmailNaoVerificado(EmailNaoVerificadoException exception) {
		HttpStatus status = HttpStatus.FORBIDDEN;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"E-mail não verificado",
				exception.getMessage(),
				Map.of(),
				"EMAIL_NAO_VERIFICADO");

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(TokenConfirmacaoEmailInvalidoException.class)
	public ResponseEntity<RespostaErro> tratarTokenConfirmacaoEmailInvalido(
			TokenConfirmacaoEmailInvalidoException exception) {
		HttpStatus status = HttpStatus.BAD_REQUEST;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Token inválido",
				exception.getMessage(),
				Map.of(),
				"TOKEN_CONFIRMACAO_EMAIL_INVALIDO");

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(EmailJaCadastradoException.class)
	public ResponseEntity<RespostaErro> tratarEmailJaCadastrado(EmailJaCadastradoException exception) {
		HttpStatus status = HttpStatus.CONFLICT;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Conflito",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(EmailConfirmacaoIndisponivelException.class)
	public ResponseEntity<RespostaErro> tratarEmailConfirmacaoIndisponivel(
			EmailConfirmacaoIndisponivelException exception) {
		HttpStatus status = HttpStatus.CONFLICT;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Conflito",
				exception.getMessage(),
				Map.of(),
				"EMAIL_NAO_DISPONIVEL");

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(EmailAlteracaoInvalidaException.class)
	public ResponseEntity<RespostaErro> tratarEmailAlteracaoInvalida(
			EmailAlteracaoInvalidaException exception) {
		HttpStatus status = HttpStatus.BAD_REQUEST;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Requisição inválida",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(UsuarioNaoEncontradoException.class)
	public ResponseEntity<RespostaErro> tratarUsuarioNaoEncontrado(UsuarioNaoEncontradoException exception) {
		HttpStatus status = HttpStatus.NOT_FOUND;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Não encontrado",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(CnpjJaCadastradoException.class)
	public ResponseEntity<RespostaErro> tratarCnpjJaCadastrado(CnpjJaCadastradoException exception) {
		HttpStatus status = HttpStatus.CONFLICT;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Conflito",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(EmpresaJaCadastradaParaUsuarioException.class)
	public ResponseEntity<RespostaErro> tratarEmpresaJaCadastradaParaUsuario(
			EmpresaJaCadastradaParaUsuarioException exception) {
		HttpStatus status = HttpStatus.CONFLICT;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Conflito",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(UsuarioNaoEhEmpresaException.class)
	public ResponseEntity<RespostaErro> tratarUsuarioNaoEhEmpresa(UsuarioNaoEhEmpresaException exception) {
		HttpStatus status = HttpStatus.BAD_REQUEST;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Requisição inválida",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(PlacaJaCadastradaException.class)
	public ResponseEntity<RespostaErro> tratarPlacaJaCadastrada(PlacaJaCadastradaException exception) {
		HttpStatus status = HttpStatus.CONFLICT;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Conflito",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler({PlacaInvalidaException.class, AnoVeiculoInvalidoException.class})
	public ResponseEntity<RespostaErro> tratarDadosInvalidosDoVeiculo(RuntimeException exception) {
		HttpStatus status = HttpStatus.BAD_REQUEST;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Requisição inválida",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(UsuarioNaoEhProprietarioException.class)
	public ResponseEntity<RespostaErro> tratarUsuarioNaoEhProprietario(
			UsuarioNaoEhProprietarioException exception) {
		HttpStatus status = HttpStatus.BAD_REQUEST;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Requisição inválida",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(VeiculoNaoEncontradoException.class)
	public ResponseEntity<RespostaErro> tratarVeiculoNaoEncontrado(VeiculoNaoEncontradoException exception) {
		HttpStatus status = HttpStatus.NOT_FOUND;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Não encontrado",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(PropriedadeAtualNaoEncontradaException.class)
	public ResponseEntity<RespostaErro> tratarPropriedadeAtualNaoEncontrada(
			PropriedadeAtualNaoEncontradaException exception) {
		HttpStatus status = HttpStatus.NOT_FOUND;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Não encontrado",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(SenhaEncerramentoPropriedadeInvalidaException.class)
	public ResponseEntity<RespostaErro> tratarSenhaEncerramentoPropriedadeInvalida(
			SenhaEncerramentoPropriedadeInvalidaException exception) {
		HttpStatus status = HttpStatus.UNAUTHORIZED;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Não autorizado",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler({
			TransferenciaPendenteImpedeEncerramentoException.class,
			RegistroPendenteImpedeEncerramentoException.class
	})
	public ResponseEntity<RespostaErro> tratarConflitoEncerramentoPropriedade(RuntimeException exception) {
		HttpStatus status = HttpStatus.CONFLICT;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Conflito",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(RegistroVeiculoNaoEncontradoException.class)
	public ResponseEntity<RespostaErro> tratarRegistroVeiculoNaoEncontrado(
			RegistroVeiculoNaoEncontradoException exception) {
		HttpStatus status = HttpStatus.NOT_FOUND;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Não encontrado",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler({
			RegistroJaProcessadoException.class,
			RegistroEmpresaProprietarioAlteradoException.class,
			RegistroDesatualizadoException.class
	})
	public ResponseEntity<RespostaErro> tratarConflitoRegistro(RuntimeException exception) {
		HttpStatus status = HttpStatus.CONFLICT;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Conflito",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(OrigemRegistroInvalidaException.class)
	public ResponseEntity<RespostaErro> tratarOrigemRegistroInvalida(OrigemRegistroInvalidaException exception) {
		HttpStatus status = HttpStatus.BAD_REQUEST;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Requisição inválida",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler({CodigoAutorizacaoInvalidoException.class, VeiculoObrigatorioRegistroException.class})
	public ResponseEntity<RespostaErro> tratarAutorizacaoOficinaInvalida(RuntimeException exception) {
		HttpStatus status = HttpStatus.BAD_REQUEST;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Requisição inválida",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(GeracaoCodigoAutorizacaoException.class)
	public ResponseEntity<RespostaErro> tratarFalhaGeracaoCodigoAutorizacao(
			GeracaoCodigoAutorizacaoException exception) {
		HttpStatus status = HttpStatus.SERVICE_UNAVAILABLE;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Serviço temporariamente indisponível",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(EmpresaNaoEncontradaParaUsuarioException.class)
	public ResponseEntity<RespostaErro> tratarEmpresaNaoEncontradaParaUsuario(
			EmpresaNaoEncontradaParaUsuarioException exception) {
		HttpStatus status = HttpStatus.NOT_FOUND;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Não encontrado",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(QuilometragemInvalidaException.class)
	public ResponseEntity<RespostaErro> tratarQuilometragemInvalida(QuilometragemInvalidaException exception) {
		HttpStatus status = HttpStatus.BAD_REQUEST;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Requisição inválida",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(AlertaNaoEncontradoException.class)
	public ResponseEntity<RespostaErro> tratarAlertaNaoEncontrado(AlertaNaoEncontradoException exception) {
		HttpStatus status = HttpStatus.NOT_FOUND;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Não encontrado",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(AlertaJaResolvidoException.class)
	public ResponseEntity<RespostaErro> tratarAlertaJaResolvido(AlertaJaResolvidoException exception) {
		HttpStatus status = HttpStatus.CONFLICT;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Conflito",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler({
			AlertaNaoPertenceAoVeiculoException.class,
			AlertaDuplicadoNoRegistroException.class,
			AlertaResolucaoDuplicadoException.class,
			ResolucaoAlertaNaoPermitidaException.class,
			ResolucaoAlertaEmpresaNaoPermitidaException.class,
			ItemResolucaoInvalidoException.class,
			ItemResolucaoDuplicadoException.class
	})
	public ResponseEntity<RespostaErro> tratarAlertaInvalido(RuntimeException exception) {
		HttpStatus status = HttpStatus.BAD_REQUEST;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Requisição inválida",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(IntervaloAbastecimentoNaoPermitidoException.class)
	public ResponseEntity<RespostaErro> tratarIntervaloAbastecimentoNaoPermitido(
			IntervaloAbastecimentoNaoPermitidoException exception) {
		HttpStatus status = HttpStatus.BAD_REQUEST;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Requisição inválida",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler({
			ProdutoAbastecimentoInvalidoException.class,
			TipoCombustivelVeiculoNaoInformadoException.class
	})
	public ResponseEntity<RespostaErro> tratarProdutoAbastecimentoInvalido(RuntimeException exception) {
		HttpStatus status = HttpStatus.BAD_REQUEST;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Requisição inválida",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(TransferenciaNaoEncontradaException.class)
	public ResponseEntity<RespostaErro> tratarTransferenciaNaoEncontrada(
			TransferenciaNaoEncontradaException exception) {
		HttpStatus status = HttpStatus.NOT_FOUND;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Não encontrado",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler({TransferenciaPendenteJaExisteException.class, TransferenciaNaoEstaPendenteException.class})
	public ResponseEntity<RespostaErro> tratarConflitoTransferencia(RuntimeException exception) {
		HttpStatus status = HttpStatus.CONFLICT;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Conflito",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler({
			TransferenciaParaMesmoUsuarioException.class,
			SenhaInvalidaException.class,
			DestinatarioTransferenciaInativoException.class
	})
	public ResponseEntity<RespostaErro> tratarTransferenciaInvalida(RuntimeException exception) {
		HttpStatus status = HttpStatus.BAD_REQUEST;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Requisição inválida",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler({
			SenhaAtualInvalidaException.class,
			ConfirmacaoSenhaInvalidaException.class,
			DadosEmpresaObrigatoriosException.class,
			TipoUsuarioCadastroNaoPermitidoException.class
	})
	public ResponseEntity<RespostaErro> tratarAlteracaoSenhaInvalida(RuntimeException exception) {
		HttpStatus status = HttpStatus.BAD_REQUEST;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Requisição inválida",
				exception.getMessage(),
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<RespostaErro> tratarValidacao(MethodArgumentNotValidException exception) {
		Map<String, String> campos = new LinkedHashMap<>();
		exception.getBindingResult().getFieldErrors().forEach(erro ->
				campos.putIfAbsent(erro.getField(), erro.getDefaultMessage()));

		HttpStatus status = HttpStatus.BAD_REQUEST;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Requisição inválida",
				"Um ou mais campos estão inválidos",
				campos);

		return ResponseEntity.status(status).body(resposta);
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<RespostaErro> tratarParametroInvalido(
			MethodArgumentTypeMismatchException exception) {
		HttpStatus status = HttpStatus.BAD_REQUEST;
		RespostaErro resposta = new RespostaErro(
				status.value(),
				"Requisição inválida",
				"O parâmetro '" + exception.getName() + "' possui um valor inválido.",
				Map.of());

		return ResponseEntity.status(status).body(resposta);
	}
}
