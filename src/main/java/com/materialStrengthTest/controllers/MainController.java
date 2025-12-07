package com.materialStrengthTest.controllers;

import com.materialStrengthTest.models.Material;
import com.materialStrengthTest.models.PipeTest;
import com.materialStrengthTest.services.MaterialService;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.net.URL;
import java.util.ResourceBundle;

public class MainController implements Initializable {

    // Панель материалов
    @FXML private TextField materialNameField;
    @FXML private TextField materialStrengthField;
    @FXML private ComboBox<Material> materialComboBox;
    @FXML private Label currentMaterialLabel;

    // Панель испытания
    @FXML private TextField diameterField;
    @FXML private TextField thicknessField;
    @FXML private Slider pressureSlider;
    @FXML private Button decreasePressureButton;
    @FXML private Button increasePressureButton;
    @FXML private Label pressureLabel;
    @FXML private Label stressLabel;
    @FXML private Label safetyFactorLabel;
    @FXML private Label failurePressureLabel;
    @FXML private Button startTestButton;
    @FXML private Button stopTestButton;
    // Визуализация
    @FXML private Pane animationPane;
    @FXML private Label resultLabel;

    // Элементы анимации
    @FXML private Rectangle base;
    @FXML private Rectangle press;
    @FXML private Rectangle pressRod;
    @FXML private Rectangle pipe;
    @FXML private Rectangle pipeWater;
    @FXML private Circle pressureGauge;
    @FXML private Line gaugeNeedle;
    @FXML private Circle gaugeCenter;

    private MaterialService materialService;
    private Timeline testTimeline;
    private double currentPressure = 0;
    private double targetPressure = 0;
    private PipeTest currentTest;
    private Material currentMaterial;
    private boolean testRunning = false;

    // Константы для анимации (должны совпадать с FXML!)
    private static final double PIPE_INITIAL_X = 222.5; // Из FXML
    private static final double PIPE_INITIAL_WIDTH = 55; // Из FXML
    private static final double PIPE_INITIAL_HEIGHT = 200; // Из FXML
    private static final double PIPE_TOP_Y = 150; // Из FXML
    private static final double PIPE_BOTTOM_Y = PIPE_TOP_Y + PIPE_INITIAL_HEIGHT; // 350
    private static final double PIPE_CENTER_X = PIPE_INITIAL_X + PIPE_INITIAL_WIDTH / 2;

    // Вода: 70% заполнения, не до краев
    private static final double WATER_FILL_RATIO = 0.7;
    private static final double INITIAL_WATER_HEIGHT = PIPE_INITIAL_HEIGHT * WATER_FILL_RATIO; // 140px
    private static final double INITIAL_WATER_TOP = PIPE_BOTTOM_Y - INITIAL_WATER_HEIGHT; // 210px
    private static final double WATER_INITIAL_WIDTH = PIPE_INITIAL_WIDTH - 4; // минус 2px с каждой стороны
    private static final double WATER_INITIAL_X = PIPE_INITIAL_X + 2;

    // Пресс: изначально над водой
    private static final double INITIAL_PRESS_Y = INITIAL_WATER_TOP - 110; // 160px (на 50px выше воды)
    private static final double PRESS_HEIGHT = 30;
    private static final double MAX_PRESS_TRAVEL = PIPE_BOTTOM_Y - INITIAL_PRESS_Y; // 190px

    // Стержень пресса
    private static final double INITIAL_ROD_Y = 130;
    private static final double INITIAL_ROD_HEIGHT = 30;

    // Манометр
    private static final double GAUGE_CENTER_X = 400;
    private static final double GAUGE_CENTER_Y = 150;
    private static final double NEEDLE_RADIUS = 30;
    private static final double START_ANGLE = -135; // Начальный угол (-135° = левая нижняя позиция)


    @Override
    public void initialize(URL location, ResourceBundle resources) {
        materialService = new MaterialService();
        setupUI();
        setupTestAnimation();
        resetTest();
    }

    private void setupUI() {
        // Заполняем комбобокс материалами
        materialComboBox.getItems().addAll(materialService.getMaterials());
        if (!materialComboBox.getItems().isEmpty()) {
            materialComboBox.getSelectionModel().selectFirst();
            handleMaterialSelection();
        }

        // Настройка слайдера давления
        setupPressureSlider();

        // Начальные значения
        diameterField.setText("100");
        thicknessField.setText("5");

        // Скрываем результаты изначально
        clearCalculations();
        hideResults();
        resultLabel.setText("Готов к испытанию");
        resultLabel.setStyle("-fx-text-fill: #2c3e50;");

        // Обработчики изменения параметров
        diameterField.textProperty().addListener((obs, oldVal, newVal) -> handleParameterChange());
        thicknessField.textProperty().addListener((obs, oldVal, newVal) -> handleParameterChange());
    }

    private void setupPressureSlider() {
        pressureSlider.setMin(0);
        pressureSlider.setMax(100); // Максимальное давление, единое для всех материалов
        pressureSlider.setValue(0);

        pressureSlider.valueProperty().addListener((obs, oldV, newV) -> {
            targetPressure = newV.doubleValue(); // Используем прямо в МПа
            pressureLabel.setText(String.format("Целевое давление: %.1f МПа", targetPressure));
        });
    }


    private void setupTestAnimation() {
        testTimeline = new Timeline(
                new KeyFrame(Duration.millis(30), e -> animateTest())
        );
        testTimeline.setCycleCount(Timeline.INDEFINITE);
    }

    private void animateTest() {
        if (testRunning && currentTest != null) {
            // Проверяем, не превысили ли давление разрушения
            double failurePressure = currentTest.calculateFailurePressure();

            // Если целевое давление выше разрушающего, ограничиваем
            if (targetPressure > failurePressure) {
                targetPressure = failurePressure;
                pressureSlider.setValue(targetPressure);
            }

            // Плавно увеличиваем давление
            if (currentPressure < targetPressure) {
                currentPressure += 0.15; // Скорость увеличения давления
                if (currentPressure > targetPressure) {
                    currentPressure = targetPressure;
                }
            }

            // Обновляем тест с текущим давлением
            updateCurrentTestWithCurrentPressure();

            // Анимация пресса и стержня
            updatePressAndRodAnimation();

            // Анимация трубы и воды (с учетом вытекания воды)
            updatePipeAndWaterAnimation();

            // Анимация манометра
            updateGaugeAnimation();

            // Обновляем расчеты в реальном времени
            updateRealTimeCalculations();

            // Проверка на разрушение
            if (currentTest.checkFailure() || currentPressure >= failurePressure) {
                testRunning = false;
                testTimeline.stop();
                showFailure();
                stopTestButton.setDisable(true);
                startTestButton.setDisable(false);

                resultLabel.setText(String.format("❌ Труба разрушилась при давлении %.1f МПа",
                        failurePressure));
                resultLabel.setStyle("-fx-text-fill: #e74c3c; -fx-font-weight: bold;");

                showFinalResults();

            } else if (currentPressure >= targetPressure) {
                // Достигнуто целевое давление без разрушения
                testRunning = false;
                testTimeline.stop();
                stopTestButton.setDisable(true);
                startTestButton.setDisable(false);

                resultLabel.setText("✅ Труба выдержала испытание");
                resultLabel.setStyle("-fx-text-fill: #27ae60; -fx-font-weight: bold;");

                showFinalResults();
            }
        }
    }

    private void updateCurrentTestWithCurrentPressure() {
        try {
            double diameter = Double.parseDouble(diameterField.getText());
            double thickness = Double.parseDouble(thicknessField.getText());
            currentTest = new PipeTest(currentMaterial.getTensileStrength(),
                    diameter, thickness, currentPressure);
        } catch (NumberFormatException e) {
            handleStopTest();
        }
    }

    private void updatePressAndRodAnimation() {
        if (currentTest == null) return;

        // Перемещение пресса зависит от давления и вытекания воды
        double failurePressure = currentTest.calculateFailurePressure();
        double pressureRatio = Math.min(currentPressure / failurePressure, 1.0);

        // Пресс опускается, но часть движения идет на вытекание воды
        double pressMovement = pressureRatio * MAX_PRESS_TRAVEL * 0.7; // 70% на движение пресса

        // Новая позиция пресса
        double newPressY = Math.min(INITIAL_PRESS_Y + pressMovement, PIPE_BOTTOM_Y - PRESS_HEIGHT);
        press.setY(newPressY);

        // Стержень удлиняется
        double rodMovement = newPressY - INITIAL_PRESS_Y;
        pressRod.setHeight(INITIAL_ROD_HEIGHT + rodMovement);

    }

    private void updatePipeAndWaterAnimation() {
        if (currentTest == null) return;

        double failurePressure = currentTest.calculateFailurePressure();
        double pressureRatio = Math.min(currentPressure / failurePressure, 1.0);

        // === 1. Расширение трубы ===
        double maxExpansionPercent = 0.15;
        double expansionRatio = pressureRatio * maxExpansionPercent;

        double newPipeWidth = PIPE_INITIAL_WIDTH * (1 + expansionRatio);
        double newPipeX = PIPE_CENTER_X - newPipeWidth / 2;

        pipe.setWidth(newPipeWidth);
        pipe.setX(newPipeX);

        // === 2. Снизу фиксированная вода + сверху воздух ===
        double newWaterHeight = getNewWaterHeight(pressureRatio);

        // === 5. Расширение воды по ширине трубы ===
        double newWaterWidth = newPipeWidth - 4;
        double newWaterX = PIPE_CENTER_X - newWaterWidth / 2;

        // === 6. Вода всегда стоит НА ДНЕ трубы ===
        double newWaterY = PIPE_BOTTOM_Y - newWaterHeight;

        // Применяем
        pipeWater.setWidth(newWaterWidth);
        pipeWater.setHeight(newWaterHeight);
        pipeWater.setX(newWaterX);
        pipeWater.setY(newWaterY);

        updateWaterColor(pressureRatio);
    }

    private double getNewWaterHeight(double pressureRatio) {
        double pressBottom = press.getY() + PRESS_HEIGHT;

        // Сколько места осталось для воды
        double availableHeight = PIPE_BOTTOM_Y - pressBottom;
        availableHeight = Math.max(0, availableHeight);

        // === 3. Высота воды уменьшается только из-за утечки ===
        double waterLeakage = pressureRatio * 0.4;
        double targetWaterHeight = INITIAL_WATER_HEIGHT * (1 - waterLeakage);

        // === 4. Вода не может быть выше уровня пресса ===
        double newWaterHeight = Math.min(targetWaterHeight, availableHeight);
        newWaterHeight = Math.max(newWaterHeight, 5);
        return newWaterHeight;
    }


    private void updateWaterColor(double pressureRatio) {
        if (pressureRatio > 0.5) {
            pipeWater.setFill(Color.rgb(52, 152, 219, 0.9));
        } else if (pressureRatio > 0.3) {
            pipeWater.setFill(Color.rgb(41, 128, 185, 0.9));
        } else {
            pipeWater.setFill(Color.rgb(52, 152, 219, 0.7));
        }
    }


    private void updateGaugeAnimation() {
        if (currentTest == null) return;

//        double failurePressure = currentTest.calculateFailurePressure();
        double pressureRatio = Math.min(currentPressure / 100, 1.0);
        double angle = pressureRatio * 270 - 135; // От -135 до +135 градусов

        double rad = Math.toRadians(angle);
        double endX = 400 + 30 * Math.cos(rad);
        double endY = 150 + 30 * Math.sin(rad);
        gaugeNeedle.setEndX(endX);
        gaugeNeedle.setEndY(endY);
    }

    private void updateRealTimeCalculations() {
        if (currentTest != null && currentMaterial != null) {
            double stress = currentTest.calculateStress();
            double strength = currentMaterial.getTensileStrength();
            double safetyFactor = strength / stress;

            stressLabel.setText(String.format("Напряжение: %.1f МПа", stress));
            safetyFactorLabel.setText(String.format("Запас прочности: %.2f", safetyFactor));
            failurePressureLabel.setText(String.format("Давление разрушения: %.1f МПа",
                    currentTest.calculateFailurePressure()));
        }
    }

    private void showFailure() {
        // Визуализация разрушения трубы
        pipe.setFill(Color.rgb(231, 76, 60));
        pipe.setStroke(Color.rgb(192, 57, 43));

        // Эффект резкого расширения при разрушении
        pipe.setWidth(PIPE_INITIAL_WIDTH * 1.3);
        pipe.setX(PIPE_CENTER_X - (PIPE_INITIAL_WIDTH * 1.3) / 2);

        // Эффект трещин
        createCracks();


        // Мигание индикатора
        Timeline blinkTimeline = new Timeline(
                new KeyFrame(Duration.millis(300), e -> resultLabel.setVisible(false)),
                new KeyFrame(Duration.millis(600), e -> resultLabel.setVisible(true))
        );
        blinkTimeline.setCycleCount(6);
        blinkTimeline.play();
    }

    private void createCracks() {
        // Создаем несколько трещин на трубе
        Rectangle crack1 = new Rectangle(255, 293, 20, 3);
        crack1.setFill(Color.BLACK);
        crack1.setRotate(45);

        Rectangle crack2 = new Rectangle(255, 306, 20, 3);
        crack2.setFill(Color.BLACK);
        crack2.setRotate(-45);

        Rectangle crack3 = new Rectangle(255, 319, 20, 3);
        crack3.setFill(Color.BLACK);
        crack3.setRotate(45);

        Rectangle crack4 = new Rectangle(255, 332, 20, 3);
        crack4.setFill(Color.BLACK);
        crack4.setRotate(-45);

        Rectangle crack5 = new Rectangle(255, 343, 15, 3);
        crack5.setFill(Color.BLACK);
        crack5.setRotate(45);

        animationPane.getChildren().addAll(crack1, crack2, crack3, crack4, crack5);
    }

    private void clearCalculations() {
        stressLabel.setText("Напряжение: -- МПа");
        safetyFactorLabel.setText("Запас прочности: --");
        failurePressureLabel.setText("Давление разрушения: -- МПа");
    }

    private void hideResults() {
        stressLabel.setVisible(false);
        safetyFactorLabel.setVisible(false);
        failurePressureLabel.setVisible(false);
    }

    private void showResults() {
        stressLabel.setVisible(true);
        safetyFactorLabel.setVisible(true);
        failurePressureLabel.setVisible(true);
    }

    private void showFinalResults() {
        if (currentTest == null) return;

        double stress = currentTest.calculateStress();
        double strength = currentMaterial.getTensileStrength();
        double safetyFactor = strength / stress;


        stressLabel.setText(String.format("Напряжение: %.1f МПа", stress));
        safetyFactorLabel.setText(String.format("Запас прочности: %.2f", safetyFactor));
        failurePressureLabel.setText(String.format("Давление разрушения: %.1f МПа",
                    currentTest.calculateFailurePressure()));

        showResults();
    }

    @FXML
    private void handleMaterialSelection() {
        currentMaterial = materialComboBox.getValue();

        if (currentMaterial != null) {

            currentMaterialLabel.setText(currentMaterial.getDisplayInfo());

            if (pipe != null) {
                pipe.setFill(Color.web(currentMaterial.getColor()));
            }

            // ОБНОВЛЯЕМ ОТОБРАЖЕНИЕ МАКС ДАВЛЕНИЯ
            updatePressureSliderInfo();

        } else {
            currentMaterialLabel.setText("Не выбран");
        }
    }
    
    // Обновляет отображение давления для текущего материала
    private void updatePressureSliderInfo() {
        if (currentMaterial != null) {
            try {
                pressureLabel.setText(String.format(
                        "Целевое давление: %.1f МПа ",
                        targetPressure
                ));

            } catch (NumberFormatException e) {
                pressureLabel.setText("Целевое давление: —");
            }
        }
    }


    @FXML
    private void handleAddMaterial() {
        String name = materialNameField.getText().trim();
        String strengthStr = materialStrengthField.getText().trim();

        if (name.isEmpty()) {
            showAlert("Ошибка", "Введите название материала");
            return;
        }

        if (materialService.isMaterialNameExists(name)) {
            showAlert("Ошибка", "Материал с таким названием уже существует");
            return;
        }

        try {
            double strength = Double.parseDouble(strengthStr);

            if (strength <= 0) {
                showAlert("Ошибка", "Предел прочности должен быть положительным числом");
                return;
            }

            ChoiceDialog<String> colorDialog = new ChoiceDialog<>("#B0B0B0",
                    "#B0B0B0", "#E0E0E0", "#FFA500", "#505050", "#87CEEB", "#90EE90", "#FFB6C1", "#D4AF37");
            colorDialog.setTitle("Новый материал");
            colorDialog.setHeaderText("Выберите цвет материала");
            colorDialog.setContentText("Цвет:");

            colorDialog.showAndWait().ifPresent(color -> {
                Material newMaterial = new Material(name, strength, color);
                materialService.addMaterial(newMaterial);
                materialComboBox.getItems().add(newMaterial);
                materialComboBox.getSelectionModel().select(newMaterial);

                materialNameField.clear();
                materialStrengthField.setText("400");

                showAlert("Успех", "Материал успешно добавлен!");
            });

        } catch (NumberFormatException e) {
            showAlert("Ошибка", "Введите корректное числовое значение для предела прочности");
        }
    }

    @FXML
    private void handleStartTest() {
        if (currentMaterial == null) {
            showAlert("Ошибка", "Выберите материал для испытания");
            return;
        }

        try {
            double diameter = Double.parseDouble(diameterField.getText());
            double thickness = Double.parseDouble(thicknessField.getText());

            if (diameter <= 0) {
                showAlert("Ошибка", "Введите корректный диаметр трубы");
                return;
            }

            if (thickness <= 0) {
                showAlert("Ошибка", "Введите корректную толщину стенки");
                return;
            }

            if (thickness >= diameter / 2) {
                showAlert("Ошибка", "Толщина стенки не может быть больше половины диаметра");
                return;
            }

            if (targetPressure <= 0) {
                showAlert("Ошибка", "Установите целевое давление больше 0");
                return;
            }

            resetTest();
            currentPressure = 0;

            hideResults();
            clearCalculations();

            // Создаем тест
            currentTest = new PipeTest(currentMaterial.getTensileStrength(),
                    diameter, thickness, currentPressure);

            testRunning = true;
            startTestButton.setDisable(true);
            stopTestButton.setDisable(false);
            materialComboBox.setDisable(true);
            diameterField.setDisable(true);
            thicknessField.setDisable(true);
            pressureSlider.setDisable(true);
            decreasePressureButton.setDisable(true);
            increasePressureButton.setDisable(true);

            resultLabel.setText("🔄 Испытание запущено...");
            resultLabel.setStyle("-fx-text-fill: #3498db; -fx-font-weight: bold;");

            testTimeline.play();

        } catch (NumberFormatException e) {
            showAlert("Ошибка", "Введите корректные числовые значения для диаметра и толщины");
        }
    }

    @FXML
    private void handleStopTest() {
        testRunning = false;
        testTimeline.stop();
        stopTestButton.setDisable(true);
        startTestButton.setDisable(false);
        materialComboBox.setDisable(false);
        diameterField.setDisable(false);
        thicknessField.setDisable(false);
        pressureSlider.setDisable(false);
        decreasePressureButton.setDisable(false);
        increasePressureButton.setDisable(false);

        resultLabel.setText("⏸️ Испытание прервано");
        resultLabel.setStyle("-fx-text-fill: #e67e22; -fx-font-weight: bold;");

        showFinalResults();
    }

    @FXML
    private void handleReset() {
        resetTest();
        currentPressure = 0;
        targetPressure = 0;
        pressureSlider.setValue(0);

        materialComboBox.setDisable(false);
        diameterField.setDisable(false);
        thicknessField.setDisable(false);
        pressureSlider.setDisable(false);
        decreasePressureButton.setDisable(false);
        increasePressureButton.setDisable(false);

        clearCalculations();
        hideResults();

        resultLabel.setText("Готов к испытанию");
        resultLabel.setStyle("-fx-text-fill: #2c3e50;");
    }

    @FXML
    private void handleIncreasePressure() {
        if (!testRunning) {
            targetPressure = Math.min(pressureSlider.getMax(), targetPressure + 1);
            pressureSlider.setValue(targetPressure);
        }
    }

    @FXML
    private void handleDecreasePressure() {
        if (!testRunning) {
            targetPressure = Math.max(0, targetPressure - 1);
            pressureSlider.setValue(targetPressure);
        }
    }

    @FXML
    private void handleParameterChange() {
        hideResults();
        clearCalculations();

        if (currentMaterial != null) {
            try {
                double diameter = Double.parseDouble(diameterField.getText());
                double thickness = Double.parseDouble(thicknessField.getText());
                if (diameter > 0 && thickness > 0 && thickness < diameter / 2) {

                    // Предварительный расчет
                    double estimatedFailurePressure = (2 * thickness * currentMaterial.getTensileStrength()) / diameter;
                    resultLabel.setText(String.format("Ожидаемое давление разрушения: ~%.1f МПа",
                            estimatedFailurePressure));
                }
            } catch (NumberFormatException e) {
                resultLabel.setText("Введите корректные значения");
            }
        }
    }

    private void resetTest() {
        testRunning = false;
        testTimeline.stop();

        startTestButton.setDisable(false);
        stopTestButton.setDisable(true);

        // Сброс визуализации трубы
        if (pipe != null) {
            pipe.setWidth(PIPE_INITIAL_WIDTH);
            pipe.setX(PIPE_INITIAL_X);
            pipe.setFill(currentMaterial != null ?
                    Color.web(currentMaterial.getColor()) :
                    Color.LIGHTGRAY);
            pipe.setStroke(Color.valueOf("#2c3e50"));
            pipe.setTranslateX(0);
            pipe.setTranslateY(0);
        }

        // Сброс воды
        if (pipeWater != null) {
            pipeWater.setWidth(WATER_INITIAL_WIDTH);
            pipeWater.setHeight(INITIAL_WATER_HEIGHT);
            pipeWater.setX(WATER_INITIAL_X);
            pipeWater.setY(INITIAL_WATER_TOP);
            pipeWater.setFill(Color.rgb(52, 152, 219, 0.7));
            pipeWater.setOpacity(0.9);
            pipeWater.setTranslateX(0);
            pipeWater.setTranslateY(0);
        }

        // Сброс пресса
        if (press != null) {
            press.setY(INITIAL_PRESS_Y);
            press.setFill(Color.rgb(241, 148, 138));
        }

        // Сброс стержня
        if (pressRod != null) {
            pressRod.setY(INITIAL_ROD_Y);
            pressRod.setHeight(INITIAL_ROD_HEIGHT);
            pressRod.setFill(Color.rgb(200, 200, 200));
        }

        // Сброс манометра
        if (gaugeNeedle != null) {
            double startAngleRad = Math.toRadians(START_ANGLE);
            double startX = GAUGE_CENTER_X + NEEDLE_RADIUS * Math.cos(startAngleRad);
            double startY = GAUGE_CENTER_Y + NEEDLE_RADIUS * Math.sin(startAngleRad);
            gaugeNeedle.setEndX(startX);
            gaugeNeedle.setEndY(startY);
            gaugeNeedle.setStroke(Color.rgb(231, 76, 60));
            pressureGauge.setFill(Color.WHITE);
        }

        // Удаление всех временных элементов
        animationPane.getChildren().removeIf(node ->
                node != base && node != press && node != pressRod &&
                        node != pipe && node != pipeWater && node != pressureGauge &&
                        node != gaugeNeedle && node != gaugeCenter);
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}