package com.felipe.hubConnectApp.DTO;

import io.swagger.v3.oas.annotations.media.Schema;

/** Dados de entrada para criar um contato no HubSpot. */
@Schema(description = "Dados do contato a ser criado no HubSpot. Ao menos um campo deve ser preenchido.")
public class ContatoDTO {
	@Schema(description = "Primeiro nome", example = "Felipe")
	private String firstname;
	@Schema(description = "Sobrenome", example = "Oliveira")
	private String lastname;
	@Schema(description = "E-mail", example = "felipe@example.com")
	private String email;
	@Schema(description = "Telefone", example = "+55 11 99999-9999")
	private String phone;

	public ContatoDTO() {
	}

	public String getFirstname() {
		return firstname;
	}

	public void setFirstname(String firstname) {
		this.firstname = firstname;
	}

	public String getLastname() {
		return lastname;
	}

	public void setLastname(String lastname) {
		this.lastname = lastname;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getPhone() {
		return phone;
	}

	public void setPhone(String phone) {
		this.phone = phone;
	}

}
