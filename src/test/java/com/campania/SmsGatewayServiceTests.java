package com.campania;

import com.campania.service.impl.SmsGatewayService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.http.HttpMethod.POST;

class SmsGatewayServiceTests {

	@Test
	void enviaMultipartConAutenticacionBasicYCamposEsperados() {
		String url = "https://sms-gateway-be.vercel.app/sendSMS";
		RestTemplate restTemplate = new RestTemplate();
		MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
		SmsGatewayService smsService = new SmsGatewayService(restTemplate, url, "usuario", "secreto");

		server.expect(requestTo(url))
				.andExpect(method(POST))
				.andExpect(header(HttpHeaders.AUTHORIZATION, "Basic dXN1YXJpbzpzZWNyZXRv"))
				.andExpect(content().contentTypeCompatibleWith(MediaType.MULTIPART_FORM_DATA))
				.andExpect(content().string(containsString("name=\"PHONE\"")))
				.andExpect(content().string(containsString("+573001234567")))
				.andExpect(content().string(containsString("name=\"MESSAGE\"")))
				.andExpect(content().string(containsString("Gracias por unirte a nuestra campaña.")))
				.andRespond(withSuccess("""
						{"status":"success","message":"Notificación enviada con éxito."}
						""", MediaType.APPLICATION_JSON));

		smsService.enviarAgradecimiento("+573001234567", "ElectoMap");

		server.verify();
	}

	@Test
	void trataLaRespuestaDeErrorDelGatewayComoFalloDeEnvio() {
		String url = "https://sms-gateway-be.vercel.app/sendSMS";
		RestTemplate restTemplate = new RestTemplate();
		MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
		SmsGatewayService smsService = new SmsGatewayService(restTemplate, url, "usuario", "secreto");
		server.expect(requestTo(url))
				.andRespond(withSuccess("""
						{"status":"error","message":"No se pudo enviar."}
						""", MediaType.APPLICATION_JSON));

		org.junit.jupiter.api.Assertions.assertThrows(
				org.springframework.web.server.ResponseStatusException.class,
				() -> smsService.enviarAgradecimiento("+573001234567", "ElectoMap"));

		server.verify();
	}
}
