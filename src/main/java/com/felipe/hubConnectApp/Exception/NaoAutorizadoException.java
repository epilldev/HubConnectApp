package com.felipe.hubConnectApp.Exception;

/** Indica que a aplicação não tem um token válido do HubSpot e precisa ser autorizada de novo (HTTP 401). */
public class NaoAutorizadoException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public NaoAutorizadoException(String mensagem) {
		super(mensagem);
	}
}
