package com.felipe.hubConnectApp.Exception;

/** Indica que os dados enviados pelo cliente são inválidos (HTTP 400). */
public class RequisicaoInvalidaException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public RequisicaoInvalidaException(String mensagem) {
		super(mensagem);
	}
}
