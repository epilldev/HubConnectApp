package com.felipe.hubConnectApp.Exception;

/** Indica que um webhook chegou sem assinatura válida do HubSpot e deve ser recusado (HTTP 401). */
public class AssinaturaInvalidaException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public AssinaturaInvalidaException(String mensagem) {
		super(mensagem);
	}
}
