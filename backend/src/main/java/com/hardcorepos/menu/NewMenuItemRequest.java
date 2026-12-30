package com.hardcorepos.menu;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;


record NewMenuItemRequest(@NotBlank @Size(max = 100) String name, @Min(0) int priceMinor){
    
}