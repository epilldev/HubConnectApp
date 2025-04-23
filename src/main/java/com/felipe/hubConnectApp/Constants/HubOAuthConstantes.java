package com.felipe.hubConnectApp.Constants;

public class HubOAuthConstantes {

	public static final String AUTH_URL = "https://app.hubspot.com/oauth/authorize";
	public static final String TOKEN_URL = "https://api.hubapi.com/oauth/v1/token";
	public static final String CLIENT_ID = "d16e69ce-4a5c-4073-8d69-6faa7346edd3";
	public static final String CLIENT_SECRET = "7ba41385-0151-490a-83dd-c1bf16ac8b16";
	public static final String REDIRECT_URI = "http://localhost:8080/auth/callback";
	public static final String SCOPES = "crm.objects.contacts.read crm.objects.contacts.write oauth";

}
