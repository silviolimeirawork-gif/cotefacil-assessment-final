package com.cotefacil.apiorders.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.util.List;

public class OrderRequest {

    @NotBlank(message = "O nome do cliente é obrigatório e não pode conter apenas espaços")
    private String customerName;

    @Email
    @NotBlank(message = "O nome do produto é obrigatório e não pode conter apenas espaços")
    private String customerEmail;

    private List<OrderItemRequest> items;

    // Getters e Setters
    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public void setCustomerEmail(String customerEmail) {
        this.customerEmail = customerEmail;
    }

    public List<OrderItemRequest> getItems() {
        return items;
    }

    public void setItems(List<OrderItemRequest> items) {
        this.items = items;
    }
}
