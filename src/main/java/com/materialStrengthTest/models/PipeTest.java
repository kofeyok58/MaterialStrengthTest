package com.materialStrengthTest.models;

public class PipeTest {
    private final Material material;      // Материал трубы
    private final double diameter;        // мм - внутренний диаметр трубы
    private final double wallThickness;   // мм - толщина стенки
    private final double pressure;        // МПа - давление воды
    private boolean failed = false;
    private double failurePressure = 0;

    // Конструктор с Material
    public PipeTest(Material material, double diameter,
                    double wallThickness, double pressure) {
        if (material == null) {
            throw new IllegalArgumentException("Материал не может быть null");
        }
        if (diameter <= 0 || wallThickness <= 0 || pressure < 0) {
            throw new IllegalArgumentException("Диаметр и толщина должны быть положительными");
        }
        if (wallThickness >= diameter / 2) {
            throw new IllegalArgumentException("Толщина стенки не может быть больше половины диаметра");
        }

        this.material = material;
        this.diameter = diameter;
        this.wallThickness = wallThickness;
        this.pressure = pressure;
    }

    // Альтернативный конструктор с tensileStrength напрямую
    public PipeTest(double tensileStrength, double diameter,
                    double wallThickness, double pressure) {
        this(new Material("Временный", tensileStrength, "#808080"),
                diameter, wallThickness, pressure);
    }

    // ОСНОВНАЯ ФОРМУЛА: напряжение в стенке трубы
    public double calculateStress() {
        // σ = (P * D) / (2 * t) - формула для тонкостенных труб
        return (pressure * diameter) / (2 * wallThickness);
    }

    // Проверка разрушения (сохраняет состояние)
    public boolean checkFailure() {

        if (failed && failurePressure == 0) {
            failurePressure = pressure;
        }
        return failed;
    }


    // Давление, при котором труба разрушится
    public double calculateFailurePressure() {
        // P_fail = (2 * t * σ) / D
        return (2 * wallThickness * material.getTensileStrength()) / diameter;
    }
}