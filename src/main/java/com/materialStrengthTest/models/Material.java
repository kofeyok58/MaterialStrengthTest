package com.materialStrengthTest.models;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public class Material {
    private final String name;
    private final double tensileStrength; // Предел прочности в МПа
    private final String color;

    @JsonCreator
    public Material(@JsonProperty("name") String name,
                    @JsonProperty("tensileStrength") double tensileStrength,
                    @JsonProperty("color") String color) {
        this.name = name;
        this.tensileStrength = tensileStrength;
        this.color = color;
    }

    // Getters
    public String getName() { return name; }
    public double getTensileStrength() { return tensileStrength; }
    public String getColor() { return color; }

    @Override
    public String toString() {
        return name;
    }

    public String getDisplayInfo() {
        return String.format("%s (σ = %.0f МПа)",  name, tensileStrength);
    }
}