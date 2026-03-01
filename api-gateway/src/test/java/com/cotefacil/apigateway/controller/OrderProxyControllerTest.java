package com.cotefacil.apigateway.controller;

import com.cotefacil.apigateway.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.*;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.Collections;
import java.util.Enumeration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderProxyControllerTest {

    @Mock
    private RestTemplate restTemplate;

    @Mock
    private HttpServletRequest request;

    @InjectMocks
    private OrderProxyController controller;

    @BeforeEach
    void setUp() {
        // Configuração padrão do request
        when(request.getRequestURI()).thenReturn("/api/orders/123");
        when(request.getQueryString()).thenReturn(null);
        when(request.getHeaderNames()).thenReturn(Collections.emptyEnumeration());
    }

    // ========== GET ==========
    @Test
    void proxyGet_Success() {
        String token = "Bearer token123";
        String responseBody = "{\"id\":123}";
        ResponseEntity<String> apiResponse = new ResponseEntity<>(responseBody, HttpStatus.OK);

        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenReturn(apiResponse);

        ResponseEntity<?> result = controller.proxyGet(request, token);

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals(responseBody, result.getBody());
    }

    // ========== POST ==========
    @Test
    void proxyPost_Success() {
        String token = "Bearer token123";
        String requestBody = "{\"name\":\"test\"}";
        String responseBody = "{\"id\":1}";
        ResponseEntity<String> apiResponse = new ResponseEntity<>(responseBody, HttpStatus.CREATED);

        when(restTemplate.exchange(anyString(), eq(HttpMethod.POST), any(HttpEntity.class), eq(String.class)))
                .thenReturn(apiResponse);

        ResponseEntity<?> result = controller.proxyPost(request, token, requestBody);

        assertEquals(HttpStatus.CREATED, result.getStatusCode());
        assertEquals(responseBody, result.getBody());
    }

    // ========== PUT ==========
    @Test
    void proxyPut_Success() {
        String token = "Bearer token123";
        String requestBody = "{\"name\":\"updated\"}";
        String responseBody = "{\"id\":1}";
        ResponseEntity<String> apiResponse = new ResponseEntity<>(responseBody, HttpStatus.OK);

        when(restTemplate.exchange(anyString(), eq(HttpMethod.PUT), any(HttpEntity.class), eq(String.class)))
                .thenReturn(apiResponse);

        ResponseEntity<?> result = controller.proxyPut(request, token, requestBody);

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals(responseBody, result.getBody());
    }

    // ========== DELETE ==========
    @Test
    void proxyDelete_Success() {
        String token = "Bearer token123";
        ResponseEntity<String> apiResponse = new ResponseEntity<>(null, HttpStatus.NO_CONTENT);

        when(restTemplate.exchange(anyString(), eq(HttpMethod.DELETE), any(HttpEntity.class), eq(String.class)))
                .thenReturn(apiResponse);

        ResponseEntity<?> result = controller.proxyDelete(request, token);

        assertEquals(HttpStatus.NO_CONTENT, result.getStatusCode());
        assertNull(result.getBody());
    }

    // ========== Erro da API 2 (4xx) ==========
    @Test
    void proxyRequest_WhenApiReturnsClientError_ShouldForwardError() {
        String token = "Bearer token123";
        String errorBody = "{\"message\":\"Not Found\"}";
        HttpClientErrorException exception = HttpClientErrorException.create(
                HttpStatus.NOT_FOUND, "Not Found", HttpHeaders.EMPTY, errorBody.getBytes(), null);

        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenThrow(exception);

        ResponseEntity<?> result = controller.proxyGet(request, token);

        assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
        assertEquals(errorBody, result.getBody());
    }

    // ========== Timeout (ResourceAccessException) ==========
    @Test
    void proxyRequest_WhenTimeout_ShouldReturn503() {
        String token = "Bearer token123";
        ResourceAccessException exception = new ResourceAccessException("Connection timed out");

        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenThrow(exception);

        ResponseEntity<?> result = controller.proxyGet(request, token);

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, result.getStatusCode());
        assertTrue(result.getBody() instanceof ErrorResponse);
        ErrorResponse error = (ErrorResponse) result.getBody();
        assertEquals(503, error.getStatus());
        assertTrue(error.getMessage().contains("não está disponível"));
    }

    // ========== Erro genérico ==========
    @Test
    void proxyRequest_WhenGenericException_ShouldReturn500() {
        String token = "Bearer token123";
        RuntimeException exception = new RuntimeException("Unexpected error");

        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenThrow(exception);

        ResponseEntity<?> result = controller.proxyGet(request, token);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, result.getStatusCode());
        assertTrue(result.getBody() instanceof ErrorResponse);
        ErrorResponse error = (ErrorResponse) result.getBody();
        assertEquals(500, error.getStatus());
        assertTrue(error.getMessage().contains("Unexpected error"));
    }

    // ========== Headers permitidos ==========
    @Test
    void proxyRequest_WithAllowedHeaders_ShouldCopyThem() {
        // Simula headers da requisição original
        Enumeration<String> headerNames = Collections.enumeration(java.util.Arrays.asList(
                "Authorization", "Content-Type", "Accept", "X-Custom"
        ));
        when(request.getHeaderNames()).thenReturn(headerNames);
        
        // Configura apenas os headers que serão lidos (permitidos e diferentes de Authorization)
        when(request.getHeader("Content-Type")).thenReturn("application/json");
        when(request.getHeader("Accept")).thenReturn("application/json");
        // Não configuramos Authorization nem X-Custom, pois não serão acessados

        String token = "Bearer token123";
        ResponseEntity<String> apiResponse = new ResponseEntity<>("ok", HttpStatus.OK);

        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class), eq(String.class)))
                .thenAnswer(invocation -> {
                    HttpEntity<String> entity = invocation.getArgument(2);
                    HttpHeaders headers = entity.getHeaders();
                    // Verifica se apenas os headers permitidos foram copiados
                    assertNotNull(headers.get("Authorization"));
                    assertNotNull(headers.get("Content-Type"));
                    assertNotNull(headers.get("Accept"));
                    assertNull(headers.get("X-Custom"));
                    return apiResponse;
                });

        ResponseEntity<?> result = controller.proxyGet(request, token);
        assertEquals(HttpStatus.OK, result.getStatusCode());
    }

}
