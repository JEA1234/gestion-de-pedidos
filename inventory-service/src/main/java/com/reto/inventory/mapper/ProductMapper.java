package com.reto.inventory.mapper;

import com.reto.inventory.dto.ProductResponse;
import com.reto.inventory.model.Product;
import org.springframework.stereotype.Component;

/**
 * Mapper manual por ahora. Cuando agreguemos MapStruct al pom.xml
 * lo reemplazamos por una interfaz con @Mapper.
 */
@Component
public class ProductMapper {

    public ProductResponse toResponse(Product p) {
        return new ProductResponse(p.getId(), p.getSku(), p.getName(), p.getStock(), p.getPrice());
    }
}
