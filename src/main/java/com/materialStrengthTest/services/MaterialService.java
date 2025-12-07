package com.materialStrengthTest.services;

import com.materialStrengthTest.models.Material;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class MaterialService {

    // Хранение файла в домашней папке
    private static final String MATERIALS_FILE =
            Paths.get(System.getProperty("user.home"), ".materials.json").toString();

    private final List<Material> materials;
    private final ObjectMapper objectMapper;

    public MaterialService() {
        this.objectMapper = new ObjectMapper();
        this.materials = new ArrayList<>();
        loadMaterials();  // Единый метод загрузки
    }

    private void loadMaterials() {
        File file = new File(MATERIALS_FILE);

        if (file.exists()) {
            // Загружаем из файла
            try {
                List<Material> saved = objectMapper.readValue(
                        file, new TypeReference<List<Material>>() {
                        });
                materials.addAll(saved);
            } catch (IOException e) {
                System.err.println("Ошибка загрузки материалов: " + e.getMessage());
                System.out.println("Создаем стандартные материалы...");
                createDefaultMaterials();
            }
        } else {
            // Файла нет - создаем со стандартными материалами
            System.out.println("Файл материалов не найден. Создаем стандартные...");
            createDefaultMaterials();
            saveMaterials();
        }
    }

    // Создание стандартных материалов
    private void createDefaultMaterials() {
        materials.clear();

        // Стандартные материалы
        materials.add(new Material("Алюминий АД1", 80, "#E0E0E0"));
        materials.add(new Material("Сталь Ст3", 400, "#B0B0B0"));
        materials.add(new Material("Медь", 220, "#FFA500"));
        materials.add(new Material("Стекло", 30, "#87CEEB"));
        materials.add(new Material("ПВХ", 50, "#90EE90"));
        materials.add(new Material("Титан", 950, "#505050"));

        System.out.println("Создано " + materials.size() + " стандартных материалов");
    }

    // Сохранение всех материалов в JSON
    public void saveMaterials() {
        try {
            objectMapper.writerWithDefaultPrettyPrinter()
                    .writeValue(new File(MATERIALS_FILE), materials);
            System.out.println("Материалы сохранены в: " + MATERIALS_FILE);
        } catch (IOException e) {
            System.err.println("Ошибка сохранения материалов: " + e.getMessage());
        }
    }

    // Добавление или обновление материала
    public void addMaterial(Material material) {
        // Проверяем дубликат — обновляем существующий
        for (int i = 0; i < materials.size(); i++) {
            if (materials.get(i).getName().equalsIgnoreCase(material.getName())) {
                Material oldMaterial = materials.get(i);
                materials.set(i, material);
                System.out.println("Материал обновлен: " + material.getName() +
                        " (было: " + oldMaterial.getTensileStrength() + " МПа, стало: " +
                        material.getTensileStrength() + " МПа)");
                saveMaterials();
                return;
            }
        }

        // Если нового имени нет — добавляем
        materials.add(material);
        System.out.println("Добавлен новый материал: " + material.getName());
        saveMaterials();
    }

    // Удаление материала
    public boolean removeMaterial(Material material) {
        boolean removed = materials.removeIf(m ->
                m.getName().equalsIgnoreCase(material.getName()));

        if (removed) {
            System.out.println("Материал удален: " + material.getName());
            saveMaterials();
        } else {
            System.out.println("Материал не найден для удаления: " + material.getName());
        }

        return removed;
    }

    // Проверка существования по имени
    public boolean isMaterialNameExists(String name) {
        return materials.stream()
                .anyMatch(m -> m.getName().equalsIgnoreCase(name));
    }

    // Получить материалы
    public List<Material> getMaterials() {
        return new ArrayList<>(materials);
    }
}