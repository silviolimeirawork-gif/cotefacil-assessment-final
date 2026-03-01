package com.cotefacil.apigateway.controller;

import com.cotefacil.apigateway.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.Enumeration;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/orders")
public class OrderProxyController {

    private static final Logger log = LoggerFactory.getLogger(OrderProxyController.class);

    private final RestTemplate restTemplate;

    @Value("${api.orders.url}")
    private String ordersApiUrl;

//    // Lista de headers permitidos para repasse
//    private static final List<String> ALLOWED_HEADERS = Arrays.asList(
//            "Authorization",
//            "Content-Type",
//            "Accept",
//            "Accept-Language",
//            "Content-Language"
//    );

    private static final Set<String> ALLOWED_HEADERS_LOWER = 
    	    Set.of("authorization", "content-type", "accept", "accept-language", "content-language");    
    
    public OrderProxyController(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @GetMapping("/**")
    public ResponseEntity<?> proxyGet(HttpServletRequest request, @RequestHeader("Authorization") String token) {
        return proxyRequest(request, token, HttpMethod.GET, null);
    }

    @PostMapping("/**")
    public ResponseEntity<?> proxyPost(HttpServletRequest request, @RequestHeader("Authorization") String token, @RequestBody(required = false) String body) {
        return proxyRequest(request, token, HttpMethod.POST, body);
    }

    @PutMapping("/**")
    public ResponseEntity<?> proxyPut(HttpServletRequest request, @RequestHeader("Authorization") String token, @RequestBody(required = false) String body) {
        return proxyRequest(request, token, HttpMethod.PUT, body);
    }

    @DeleteMapping("/**")
    public ResponseEntity<?> proxyDelete(HttpServletRequest request, @RequestHeader("Authorization") String token) {
        return proxyRequest(request, token, HttpMethod.DELETE, null);
    }

    private ResponseEntity<?> proxyRequest(HttpServletRequest request, String token, HttpMethod method, String body) {
        String path = request.getRequestURI().replace("/api/orders", "");
        String query = request.getQueryString();
        String url = ordersApiUrl + "/api/orders" + path + (query != null ? "?" + query : "");

        log.debug("Proxying {} request to: {}", method, url);

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", token);
        // Copiar apenas headers permitidos
        Enumeration<String> headerNames = request.getHeaderNames();
        while (headerNames.hasMoreElements()) {
            String header = headerNames.nextElement();
//            if (ALLOWED_HEADERS.contains(header) && !header.equalsIgnoreCase("Authorization")) {
//                headers.set(header, request.getHeader(header));
//            }
            if (ALLOWED_HEADERS_LOWER.contains(header.toLowerCase()) && !"authorization".equalsIgnoreCase(header)) {
                headers.set(header, request.getHeader(header));
            }            
        }
        headers.setContentType(MediaType.APPLICATION_JSON);
        log.debug("Headers being sent: {}", headers);
        
        HttpEntity<String> entity = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(url, method, entity, String.class);
            return ResponseEntity.status(response.getStatusCode()).body(response.getBody());
        } catch (HttpClientErrorException | HttpServerErrorException e) {
            // A API 2 retornou um erro HTTP com corpo
            log.error("API 2 retornou erro {}: {}", e.getStatusCode(), e.getResponseBodyAsString());
            return ResponseEntity.status(e.getStatusCode()).body(e.getResponseBodyAsString());
        } catch (ResourceAccessException e) {
            log.error("Timeout ou conexão recusada ao chamar API 2: {}", url, e);
            ErrorResponse error = new ErrorResponse(
                    HttpStatus.SERVICE_UNAVAILABLE.value(),
                    "Service Unavailable",
                    "O serviço de pedidos não está disponível no momento: " + e.getMessage(),
                    request.getRequestURI()
            );
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(error);
        } catch (Exception e) {
            log.error("Erro inesperado ao comunicar com API 2: {}", e.getMessage(), e);
            ErrorResponse error = new ErrorResponse(
                    HttpStatus.INTERNAL_SERVER_ERROR.value(),
                    "Internal Server Error",
                    "Erro ao comunicar com serviço de pedidos: " + e.getMessage(),
                    request.getRequestURI()
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
}


/*
 * eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ1c3VhcmlvIiwiaWF0IjoxNzcyMzcwMTYwLCJleHAiOjE3NzIzNzM3NjB9.OIGlwxI6v7G51PfNt-0N6cTOZngLCtaR5uJUlMvjnsw
 * 
 
 curl -v -X POST http://localhost:8080/api/orders \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ1c3VhcmlvIiwiaWF0IjoxNzcyMzY4OTAwLCJleHAiOjE3NzIzNzI1MDB9.Q_kZJnI4TDa6p9UEdzSkXsHSi4i7oaOU4zEG2YLZkjM" \
  -H "Content-Type: application/json" \
  -d '{
    "customerName": "João Silva",
    "customerEmail": "joao@email.com",
    "items": [
      {
        "productName": "Notebook",
        "quantity": 1,
        "unitPrice": 3500.00
      }
    ]
  }'
  
 * 
 */
