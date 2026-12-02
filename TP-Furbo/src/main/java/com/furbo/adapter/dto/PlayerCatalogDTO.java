package com.furbo.adapter.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PlayerCatalogDTO {
    private Long id;
    private String name;
    private String position;
    private String team;
    private String league;
    private BigDecimal price;
    private BigDecimal previousPrice;
    private BigDecimal variationPercent;

    public PlayerCatalogDTO(Long id, String name, String position, String team, String league, BigDecimal price) {
        this.id = id;
        this.name = name;
        this.position = position;
        this.team = team;
        this.league = league;
        this.price = price;
        this.previousPrice = null;
        this.variationPercent = null;
    }
}
