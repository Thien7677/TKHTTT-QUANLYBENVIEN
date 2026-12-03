package com.saigonhealthcare.paraclinical.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Form DTO for creating or updating a paraclinical service catalog item.
 */
public class ParaclinicalServiceForm {

    @NotBlank(message = "Service code is required")
    @Size(max = 30)
    private String code;

    @NotBlank(message = "Service name is required")
    @Size(max = 150)
    private String name;

    @NotBlank(message = "Category is required")
    @Size(max = 100)
    private String category;

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.0", message = "Price must be zero or positive")
    private BigDecimal price;

    private boolean active = true;

    @Size(max = 500)
    private String description;

    public ParaclinicalServiceForm() {
    }

    public ParaclinicalServiceForm(
            String code,
            String name,
            String category,
            BigDecimal price,
            boolean active,
            String description) {
        this.code = code;
        this.name = name;
        this.category = category;
        this.price = price;
        this.active = active;
        this.description = description;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
