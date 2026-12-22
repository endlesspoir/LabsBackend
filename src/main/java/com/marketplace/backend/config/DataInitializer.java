package com.marketplace.backend.config;

import com.marketplace.backend.model.Product;
import com.marketplace.backend.model.Role;
import com.marketplace.backend.model.User;
import com.marketplace.backend.repository.ProductRepository;
import com.marketplace.backend.repository.UserRepository;
import com.marketplace.backend.service.ProductImageStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final PasswordEncoder passwordEncoder;
    private final ProductImageStorageService imageStorageService;

    @Value("${app.seed.enabled:true}")
    private boolean seedEnabled;

    @Value("${app.seed.admin-email:admin@shop.local}")
    private String adminEmail;

    @Value("${app.seed.admin-password:admin12345}")
    private String adminPassword;

    @Value("${app.seed.customer-email:customer@shop.local}")
    private String customerEmail;

    @Value("${app.seed.customer-password:customer12345}")
    private String customerPassword;

    @Override
    public void run(ApplicationArguments args) {
        if (!seedEnabled) {
            log.info("Seed data disabled");
            return;
        }

        createUser(adminEmail, adminPassword, Role.ADMIN);
        createUser(customerEmail, customerPassword, Role.CUSTOMER);

        seedProducts();
    }

    private void createUser(String email, String password, Role role) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            return;
        }

        userRepository.save(new User()
                .setEmail(normalizedEmail)
                .setPasswordHash(passwordEncoder.encode(password))
                .setRole(role));
        log.info("Seeded {} account: {}", role.value(), normalizedEmail);
    }

    private void seedProducts() {
        List<SeedProduct> seeds = List.of(
                new SeedProduct("Смартфон Nova X 128 ГБ", "OLED-экран 6.5\", камера 50 Мп, 128 ГБ памяти.", "42990.00", 4.7, 25, "#2563eb", "#7c3aed"),
                new SeedProduct("Беспроводные наушники AirBeat Pro", "Активное шумоподавление и до 30 часов работы с кейсом.", "8990.00", 4.5, 40, "#0ea5e9", "#14b8a6"),
                new SeedProduct("Ноутбук Atlas 14", "16 ГБ ОЗУ, SSD 512 ГБ, экран 2.8K в лёгком корпусе.", "64990.00", 4.8, 12, "#334155", "#0f172a"),
                new SeedProduct("Смарт-часы Pulse S2", "AMOLED-дисплей, пульс и сон, до 10 дней без зарядки.", "12990.00", 4.3, 30, "#db2777", "#f97316"),
                new SeedProduct("Рюкзак CityPack 20 л", "Отделение для ноутбука 15.6\" и водоотталкивающая ткань.", "4590.00", 4.4, 55, "#475569", "#0f766e"),
                new SeedProduct("Кроссовки Stride Runner", "Лёгкие беговые кроссовки с амортизирующей подошвой.", "6990.00", 4.2, 35, "#ea580c", "#f59e0b"),
                new SeedProduct("Настольная лампа Luma", "LED-лампа с регулировкой яркости и температуры света.", "3290.00", 4.1, 42, "#f59e0b", "#fde047"),
                new SeedProduct("Термобутылка KeepCold 750 мл", "Держит холод до 24 часов, тепло — до 12 часов.", "1690.00", 4.5, 48, "#0369a1", "#38bdf8"),
                new SeedProduct("Планшет Vertex 11", "Экран 11\" 2K, 128 ГБ памяти, поддержка стилуса.", "34990.00", 4.6, 18, "#1d4ed8", "#0f172a"),
                new SeedProduct("Механическая клавиатура KeyForge 75", "Hot-swap переключатели, RGB-подсветка и Bluetooth.", "7490.00", 4.7, 26, "#7c3aed", "#ec4899"),
                new SeedProduct("Мышь Vector Pro", "Сенсор 26000 DPI, беспроводное подключение, до 70 часов работы.", "4290.00", 4.6, 44, "#0f766e", "#22d3ee"),
                new SeedProduct("Монитор Vision 27 QHD", "IPS-матрица 27\", 165 Гц, разрешение 2560x1440.", "28990.00", 4.8, 14, "#1e293b", "#3b82f6"),
                new SeedProduct("Колонка SoundCube Mini", "Компактная Bluetooth-колонка с автономностью до 12 часов.", "5490.00", 4.3, 38, "#be123c", "#fb7185"),
                new SeedProduct("Фитнес-браслет Track Band 3", "AMOLED-экран, пульсоксиметр и до 14 дней автономности.", "3990.00", 4.2, 60, "#065f46", "#34d399"),
                new SeedProduct("Портативное зарядное устройство PowerCore 20K", "Ёмкость 20000 мАч, быстрая зарядка до 65 Вт.", "4990.00", 4.7, 33, "#0f172a", "#64748b"),
                new SeedProduct("Умная лампа Glow Mini", "RGB-подсветка, управление через Wi-Fi и голосовые команды.", "2490.00", 4.1, 50, "#7c3aed", "#f0abfc"),
                new SeedProduct("Кофемашина BrewOne", "Рожковая кофемашина, 15 бар, автоматическое приготовление капучино.", "24990.00", 4.5, 9, "#78350f", "#f59e0b"),
                new SeedProduct("Электрочайник AquaBoil", "Объём 1.7 л, регулировка температуры и поддержание тепла.", "3490.00", 4.4, 47, "#0c4a6e", "#38bdf8"),
                new SeedProduct("Блендер MixPro 1200", "Мощность 1200 Вт, чаша 2 л, режимы для смузи и льда.", "6990.00", 4.3, 21, "#7f1d1d", "#f97316"),
                new SeedProduct("Робот-пылесос CleanBot S7", "Лидар, влажная уборка и построение карты помещения.", "31990.00", 4.6, 11, "#334155", "#94a3b8"),
                new SeedProduct("Увлажнитель воздуха MistAir", "Бак 4.5 л, ультразвуковой распылитель, до 40 часов работы.", "5290.00", 4.2, 28, "#0e7490", "#67e8f9"),
                new SeedProduct("Настольный органайзер DeskFlow", "Бамбуковый органайзер с отделениями для документов и мелочей.", "2190.00", 4.0, 65, "#92400e", "#d97706"),
                new SeedProduct("Кресло ErgoLine Pro", "Сетчатая спинка, поясничная поддержка и регулируемый подголовник.", "27990.00", 4.7, 7, "#1f2937", "#6b7280"),
                new SeedProduct("Плед SoftHome 150x200", "Мягкий флисовый плед, не скатывается после стирки.", "2990.00", 4.5, 54, "#831843", "#f472b6"),
                new SeedProduct("Набор контейнеров FreshBox (5 шт.)", "Герметичные крышки, подходят для микроволновки и посудомоечной машины.", "1890.00", 4.4, 72, "#166534", "#4ade80"),
                new SeedProduct("Бутылка для спорта HydroMax 1 л", "Герметичная крышка, мерная шкала и съёмный шейкер.", "1490.00", 4.3, 80, "#1e40af", "#60a5fa"),
                new SeedProduct("Книга «Чистый код»", "Роберт Мартин. Практические принципы написания поддерживаемого кода.", "2190.00", 4.9, 16, "#0f172a", "#334155"),
                new SeedProduct("Настольная игра Carcassonne", "Классическая стратегия для компании: дороги, города и монастыри.", "3490.00", 4.8, 23, "#14532d", "#f59e0b"),
                new SeedProduct("Гантели разборные FitSet 20 кг", "Пара гантелей с регулируемым весом до 10 кг каждая.", "5990.00", 4.6, 19, "#1f2937", "#9ca3af"),
                new SeedProduct("Термокружка TravelMug 450 мл", "Вакуумная кружка с герметичной крышкой, держит тепло до 6 часов.", "1990.00", 4.4, 58, "#7c2d12", "#fb923c")
        );

        int created = 0;
        int index = 1;
        for (SeedProduct seed : seeds) {
            if (!productRepository.existsByTitleIgnoreCase(seed.title())) {
                productRepository.save(new Product()
                        .setTitle(seed.title())
                        .setDescription(seed.description())
                        .setPrice(new BigDecimal(seed.price()))
                        .setRating(seed.rating())
                        .setImages(createImages(index, seed))
                        .setStockQuantity(seed.stock()));
                created++;
            }
            index++;
        }
        log.info("Seeded {} new demo products", created);
    }

    private List<String> createImages(int index, SeedProduct seed) {
        String[] subtitles = {"Вид спереди", "Вид сбоку", "Детали"};
        String[] colors = {seed.colorB(), seed.colorA(), "#0f172a"};
        List<String> urls = new ArrayList<>();

        for (int imageIndex = 0; imageIndex < 3; imageIndex++) {
            String key = "seed/product-%02d/image-%d.svg".formatted(index, imageIndex + 1);
            try {
                byte[] svg = buildSvg(seed.title(), subtitles[imageIndex], seed.colorA(), colors[imageIndex])
                        .getBytes(StandardCharsets.UTF_8);
                urls.add(imageStorageService.uploadBytes(key, svg, "image/svg+xml"));
            } catch (Exception ex) {
                log.warn("MinIO unavailable while seeding product '{}': {}", seed.title(), ex.getMessage());
                return List.of(
                        "https://res.cloudinary.com/demo/image/upload/sample.jpg",
                        "https://res.cloudinary.com/demo/image/upload/cld-sample.jpg",
                        "https://res.cloudinary.com/demo/image/upload/cld-sample-2.jpg"
                );
            }
        }
        return urls;
    }

    private String buildSvg(String title, String subtitle, String colorA, String colorB) {
        return """
                <svg xmlns="http://www.w3.org/2000/svg" width="800" height="600" viewBox="0 0 800 600">
                  <defs>
                    <linearGradient id="bg" x1="0" y1="0" x2="1" y2="1">
                      <stop offset="0" stop-color="{{COLOR_A}}"/>
                      <stop offset="1" stop-color="{{COLOR_B}}"/>
                    </linearGradient>
                  </defs>
                  <rect width="800" height="600" fill="url(#bg)"/>
                  <circle cx="640" cy="120" r="95" fill="rgba(255,255,255,0.16)"/>
                  <circle cx="120" cy="500" r="140" fill="rgba(255,255,255,0.08)"/>
                  <rect x="60" y="360" width="680" height="180" rx="24" fill="rgba(15,23,42,0.55)"/>
                  <text x="95" y="438" font-family="Arial, sans-serif" font-size="34" font-weight="700" fill="#ffffff">{{TITLE}}</text>
                  <text x="95" y="488" font-family="Arial, sans-serif" font-size="24" fill="#e2e8f0">{{SUBTITLE}}</text>
                </svg>
                """
                .replace("{{COLOR_A}}", colorA)
                .replace("{{COLOR_B}}", colorB)
                .replace("{{TITLE}}", escapeXml(title))
                .replace("{{SUBTITLE}}", escapeXml(subtitle));
    }

    private String escapeXml(String value) {
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }

    private record SeedProduct(
            String title,
            String description,
            String price,
            double rating,
            int stock,
            String colorA,
            String colorB
    ) {
    }
}
