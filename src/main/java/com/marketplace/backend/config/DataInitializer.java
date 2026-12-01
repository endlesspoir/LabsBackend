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

        if (productRepository.count() == 0) {
            seedProducts();
        }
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
                new SeedProduct("Термобутылка KeepCold 750 мл", "Держит холод до 24 часов, тепло — до 12 часов.", "1690.00", 4.5, 48, "#0369a1", "#38bdf8")
        );

        int index = 1;
        for (SeedProduct seed : seeds) {
            productRepository.save(new Product()
                    .setTitle(seed.title())
                    .setDescription(seed.description())
                    .setPrice(new BigDecimal(seed.price()))
                    .setRating(seed.rating())
                    .setImages(createImages(index, seed))
                    .setStockQuantity(seed.stock()));
            index++;
        }
        log.info("Seeded {} demo products", seeds.size());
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
