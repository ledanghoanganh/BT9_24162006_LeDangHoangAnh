package com.hoanganh.baitap9.config;

import java.util.Date;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.hoanganh.baitap9.entity.Category;
import com.hoanganh.baitap9.entity.Role;
import com.hoanganh.baitap9.entity.User;
import com.hoanganh.baitap9.entity.Video;
import com.hoanganh.baitap9.repository.CategoryRepository;
import com.hoanganh.baitap9.repository.RoleRepository;
import com.hoanganh.baitap9.repository.UserRepository;
import com.hoanganh.baitap9.repository.VideoRepository;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initData(
            RoleRepository roles,
            UserRepository users,
            CategoryRepository categories,
            VideoRepository videos,
            PasswordEncoder encoder,
            @Value("${ADMIN_EMAIL:admin@videohub.vn}") String adminEmail,
            @Value("${ADMIN_PASSWORD:123456}") String adminPassword) {
        return args -> {
            Role userRole = roles.findByNameIgnoreCase("ROLE_USER")
                    .orElseGet(() -> roles.save(new Role("ROLE_USER")));
            Role managerRole = roles.findByNameIgnoreCase("ROLE_MANAGER")
                    .orElseGet(() -> roles.save(new Role("ROLE_MANAGER")));
            Role adminRole = roles.findByNameIgnoreCase("ROLE_ADMIN")
                    .orElseGet(() -> roles.save(new Role("ROLE_ADMIN")));

            for (User u : users.findAll()) {
                boolean changed = false;
                if (u.getRole() == null) {
                    Role mapped = switch (u.getRoleid()) {
                        case 1 -> adminRole;
                        case 2 -> managerRole;
                        default -> userRole;
                    };
                    u.setRole(mapped);
                    changed = true;
                }
                String pwd = u.getPassword();
                if (pwd != null && !pwd.startsWith("$2a$") && !pwd.startsWith("$2b$") && !pwd.startsWith("$2y$")) {
                    u.setPassword(encoder.encode(pwd));
                    changed = true;
                }
                if (changed) {
                    users.save(u);
                }
            }

            if (!users.existsByEmailIgnoreCase(adminEmail)) {
                String adminUsername = users.existsByUsername("admin") ? "admin_security" : "admin";
                User admin = User.builder()
                        .username(adminUsername)
                        .email(adminEmail.toLowerCase())
                        .fullname("System Administrator")
                        .avatar("/images/avatar.jpg")
                        .password(encoder.encode(adminPassword))
                        .roleid(1)
                        .role(adminRole)
                        .status(1)
                        .createddate(new Date())
                        .build();
                users.save(admin);
            }

            if (users.findByUsername("manager01").isEmpty() && !users.existsByEmailIgnoreCase("manager01@videohub.vn")) {
                User manager = User.builder()
                        .username("manager01")
                        .email("manager01@videohub.vn")
                        .fullname("Trần Quản Lý")
                        .avatar("/images/avatar.jpg")
                        .password(encoder.encode("123456"))
                        .roleid(2)
                        .role(managerRole)
                        .status(1)
                        .createddate(new Date())
                        .build();
                users.save(manager);
            }

            User sampleUser = users.findByUsername("user01").orElse(null);
            if (sampleUser == null && !users.existsByEmailIgnoreCase("user01@gmail.com")) {
                sampleUser = users.save(User.builder()
                        .username("user01")
                        .email("user01@gmail.com")
                        .fullname("Lê Đặng Hoàng Anh")
                        .avatar("/images/avatar.jpg")
                        .password(encoder.encode("123456"))
                        .roleid(5)
                        .role(userRole)
                        .status(1)
                        .createddate(new Date())
                        .build());
            }

            Category catJava = ensureCategory(categories, "Lập trình Java & Spring",
                    "https://images.unsplash.com/photo-1517694712202-14dd9538aa97?w=500");
            Category catDb = ensureCategory(categories, "Cơ sở dữ liệu",
                    "https://images.unsplash.com/photo-1544383835-bda2bc66a55d?w=500");
            Category catWeb = ensureCategory(categories, "Giao diện Web",
                    "https://images.unsplash.com/photo-1507238691740-187a5b1d37b8?w=500");
            Category catDevOps = ensureCategory(categories, "Công cụ & DevOps",
                    "https://images.unsplash.com/photo-1556075798-4825dfaaf498?w=500");

            User videoOwner = sampleUser != null ? sampleUser : users.findByEmailIgnoreCase(adminEmail).orElse(null);
            if (videoOwner != null) {
                long now = System.currentTimeMillis();
                seedYoutubeVideo(videos, "YT_SPRING_BOOT",
                        "Spring Boot Full Course — Xây dựng ứng dụng Web hiện đại",
                        "Hướng dẫn toàn diện Spring Boot, JPA, REST API và kiến trúc MVC.",
                        "https://www.youtube.com/watch?v=9SGDpanrc8U", 128, videoOwner, catJava, new Date(now - 6000));
                seedYoutubeVideo(videos, "YT_SPRING_SEC",
                        "Spring Security — Xác thực & Phân quyền chuyên sâu",
                        "Tìm hiểu SecurityFilterChain, UserDetailsService, BCrypt và phân quyền theo Role.",
                        "https://www.youtube.com/watch?v=b9O9NI-fw3o", 95, videoOwner, catJava, new Date(now - 5000));
                seedYoutubeVideo(videos, "YT_JAVA_21",
                        "Java & Lập trình hướng đối tượng thực chiến",
                        "Nền tảng Java Core, OOP, Collections và Stream API cho dự án Spring Boot.",
                        "https://www.youtube.com/watch?v=eIrMbAQSU34", 214, videoOwner, catJava, new Date(now - 4000));
                seedYoutubeVideo(videos, "YT_MYSQL_JPA",
                        "Thiết kế CSDL MySQL & Spring Data JPA",
                        "Thực hành thiết kế quan hệ 1-N, truy vấn JPQL và tối ưu Hibernate.",
                        "https://www.youtube.com/watch?v=7S_tz1z_5bA", 162, videoOwner, catDb, new Date(now - 3000));
                seedYoutubeVideo(videos, "YT_THYMELEAF",
                        "Bootstrap 5 & Thiết kế giao diện Web Responsive",
                        "Xây dựng giao diện hiện đại với Bootstrap 5 kết hợp Thymeleaf.",
                        "https://www.youtube.com/watch?v=4sosXZsdy-s", 87, videoOwner, catWeb, new Date(now - 2000));
                seedYoutubeVideo(videos, "YT_GIT_GITHUB",
                        "Git & GitHub — Quy trình quản lý mã nguồn chuyên nghiệp",
                        "Hướng dẫn commit, branch, merge và làm việc nhóm hiệu quả trên GitHub.",
                        "https://www.youtube.com/watch?v=RGOj5yH7evk", 179, videoOwner, catDevOps, new Date(now - 1000));
            }
        };
    }

    private Category ensureCategory(CategoryRepository categories, String name, String imageUrl) {
        return categories.findByCategoryname(name).orElseGet(() -> categories.save(Category.builder()
                .categoryname(name)
                .images(imageUrl)
                .status(1)
                .build()));
    }

    private void seedYoutubeVideo(
            VideoRepository videos,
            String videoId,
            String title,
            String description,
            String youtubeUrl,
            int views,
            User owner,
            Category category,
            Date createdDate) {
        if (!videos.existsById(videoId)) {
            Video v = Video.builder()
                    .videoId(videoId)
                    .title(title)
                    .description(description)
                    .videoPath(youtubeUrl)
                    .views(views)
                    .active(1)
                    .createdDate(createdDate)
                    .user(owner)
                    .category(category)
                    .build();
            v.setPoster(v.getYoutubeThumbnailUrl());
            videos.save(v);
        }
    }
}
