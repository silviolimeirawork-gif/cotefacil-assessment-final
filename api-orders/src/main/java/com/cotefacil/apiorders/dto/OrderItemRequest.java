package com.cotefacil.apiorders.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class OrderItemRequest {

    @NotBlank(message = "O nome do produto é obrigatório e não pode conter apenas espaços")
	private String productName;

    @Min(value = 1, message = "A quantidade mínima é 1")
	private Integer quantity;

	@NotNull(message = "O preço unitário é obrigatório")
	@DecimalMin(value = "0.01", message = "O preço unitário deve ser no mínimo 0.01")
	private BigDecimal unitPrice;

	// Getters e Setters
	public String getProductName() {
		return productName;
	}

	public void setProductName(String productName) {
		this.productName = productName;
	}

	public Integer getQuantity() {
		return quantity;
	}

	public void setQuantity(Integer quantity) {
		this.quantity = quantity;
	}

	public BigDecimal getUnitPrice() {
		return unitPrice;
	}

	public void setUnitPrice(BigDecimal unitPrice) {
		this.unitPrice = unitPrice;
	}
}
