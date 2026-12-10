# BT9_24162006_LeDangHoangAnh — VideoHub (Spring Boot 4 + Spring Security 7 + MapStruct + Thymeleaf)

- **Sinh viên thực hiện:** Lê Đặng Hoàng Anh — MSSV: `24162006`
- **Công nghệ chính:**
  - Spring Boot `4.2.0` · Java `21`
  - Spring Security `7` + `thymeleaf-extras-springsecurity6`
  - Spring Data JPA / Hibernate · MySQL (chạy thật) · H2 in-memory (kiểm thử tự động)
  - MapStruct `1.6.3` + Lombok (`lombok-mapstruct-binding 0.2.0`)
  - Thymeleaf (layout trang đăng nhập thuần Thymeleaf không dùng Dialect) · Bootstrap 5

---

## 1. Tổng quan chức năng

Dự án **VideoHub** tích hợp **Spring Security 7** kết hợp **MapStruct** và **Thymeleaf**:

- **Xác thực & Phân quyền (Spring Security 7):** Đăng nhập bằng `email` + `password` (BCrypt), phân quyền theo `ROLE_ADMIN`, `ROLE_MANAGER`, `ROLE_USER`, lưu `session.account` khi đăng nhập thành công, đăng xuất an toàn bằng `POST /logout` kèm CSRF token và trang thông báo `403` (`/access-denied`).
- **Quản lý Role & Đồng bộ dữ liệu:** Bổ sung entity `Role` (`roles`) liên kết `@ManyToOne` với `User`, tự động đồng bộ từ cột `roleid` cũ và tự mã hóa BCrypt cho mật khẩu chưa hash khi khởi động.
- **MapStruct:** Ánh xạ hai chiều giữa `User` và `UserDTO` thông qua `UserMapper` (kèm `LoginDTO` cho dữ liệu đăng nhập).
- **Thymeleaf & Spring Security Extras:** Hiển thị email người dùng đang đăng nhập trên `header.html` bằng `sec:authentication="name"`, phân quyền menu với `sec:authorize`, và sử dụng layout thuần Thymeleaf không dùng Dialect (`layouts/layout-simple.html`) cho trang đăng nhập.
- **Bảo toàn đầy đủ tính năng VideoHub:** Quản lý Category, Video, User, Profile cá nhân, đăng ký & quên mật khẩu xác thực OTP qua email, upload ảnh Cloudinary.

---

## 2. Kiến trúc & các thành phần chính

### Các file mới / đã cập nhật

| Nhóm | File | Vai trò |
| :--- | :--- | :--- |
| **Build & Config** | `pom.xml` | Thêm `spring-boot-starter-security`, `thymeleaf-extras-springsecurity6`, `spring-boot-starter-security-test`, `mapstruct 1.6.3`, `lombok-mapstruct-binding`. |
| | `application.properties` | Bổ sung `spring.main.allow-bean-definition-overriding=true`. |
| | `EncodingConfig.java` | Cấu hình `CharacterEncodingFilter` UTF-8 (`Integer.MIN_VALUE`). |
| | `SecurityConfig.java` | Cấu hình `SecurityFilterChain`, `BCryptPasswordEncoder(10)`, form login (`usernameParameter("email")`), `AuthenticationSuccessHandler` lưu `session.account`, logout POST + CSRF, `/access-denied`. |
| | `WebMvcConfig.java` | Giữ `LocaleChangeInterceptor` (i18n `VI \| EN`), gỡ `PasswordEncoder` trùng và interceptor cũ. |
| | `GlobalViewAttributes.java` | Truyền `currentUri` và tự đồng bộ `session.account` từ `SecurityContext` nếu cần. |
| | `DataInitializer.java` | Tự động seed `ROLE_USER`, `ROLE_MANAGER`, `ROLE_ADMIN`, đồng bộ `role` từ `roleid` cũ, mã hóa BCrypt cho mật khẩu chưa hash và tạo tài khoản Admin mẫu. |
| **Security** | `CustomUserDetailsService.java` | Tải `User` theo email (`findByEmailWithRole`) và map sang `UserDetails` của Spring Security. |
| **Entity & Repo** | `Role.java`, `RoleRepository.java` | Entity bảng `roles` (`ROLE_USER`, `ROLE_MANAGER`, `ROLE_ADMIN`). |
| | `User.java`, `UserRepository.java` | Bổ sung quan hệ `@ManyToOne` `role` (`role_id`, `nullable = true`), `isEnabled()`, `findByEmailWithRole(...)`. |
| | `UserServiceImpl.java` | Tự động đồng bộ `Role` tương ứng với `roleid` khi đăng ký hoặc tạo/sửa user từ Admin. |
| **DTO & MapStruct** | `UserDTO.java`, `LoginDTO.java`, `UserMapper.java` | Ánh xạ hai chiều giữa `User` và `UserDTO` bằng MapStruct. |
| **Controller** | `AuthController.java` | Giữ `/login` (GET), `/waiting`, `/access-denied`, `/register`, `/verify-otp`, `/forgot-password`, `/reset-password`; bỏ POST `/login` & `/logout` thủ công để Spring Security 7 xử lý. |
| **Views (Thymeleaf)** | `layouts/layout-simple.html` | Layout thuần Thymeleaf (không dùng Dialect) cho trang đăng nhập và trang 403. |
| | `login.html`, `access-denied.html` | Form đăng nhập bằng `email` + `password`, hiển thị thông báo `error`, `verified`, `reset`, `logout`. |
| | `fragments/header.html`, `fragments/sidebar.html`, `admin/fragments/header.html` | Hiển thị email người dùng qua `sec:authentication="name"`, phân quyền menu với `sec:authorize`, và nút Đăng xuất dùng `<form th:action="@{/logout}" method="post">`. |

### Bảng phân quyền URL

| Đường dẫn | Quyền truy cập |
| :--- | :--- |
| `/`, `/home`, `/login`, `/register`, `/verify-otp`, `/forgot-password`, `/reset-password`, `/css/**`, `/js/**`, `/images/**`, `/image`, `/video/detail`, `/video/stream`, `/products`, `/error`, `/access-denied` | Công khai (`permitAll`) |
| `/admin/users/**`, `/dashboard` | Chỉ `ROLE_ADMIN` |
| `/admin/**`, `/manager/**`, `/views/admin/**` | `ROLE_ADMIN` hoặc `ROLE_MANAGER` |
| `/profile/**`, `/video`, `/video/upload`, `/video/edit`, `/video/update`, `/video/delete` và các request khác | Đã đăng nhập (`authenticated`) |

---

## 3. Thông tin tài khoản test

> **Lưu ý:** Form `/login` đăng nhập bằng **Email** (`name="email"`).

| Loại tài khoản | Email đăng nhập | Mật khẩu | Vai trò | Ghi chú |
| :--- | :--- | :--- | :--- | :--- |
| **Admin mẫu (tự seed)** | `admin@videohub.vn` | `123456` | `ROLE_ADMIN` | Có nút tự điền ngay trên trang `/login`. |
| **Manager mẫu (tự seed)** | `manager01@videohub.vn` | `123456` | `ROLE_MANAGER` | Có nút tự điền ngay trên trang `/login`. |
| **User mẫu (tự seed)** | `user01@gmail.com` | `123456` | `ROLE_USER` | Có nút tự điền ngay trên trang `/login`. |
| **Tài khoản MySQL có sẵn** | Email của user trong bảng `users` | Mật khẩu hiện tại của user đó | Theo `roleid` (`1`: `ROLE_ADMIN`, `2`: `ROLE_MANAGER`, khác: `ROLE_USER`) | `DataInitializer` tự động gán `role_id` từ `roleid` cũ và tự hash BCrypt nếu mật khẩu cũ còn dạng plain-text. |
| **Tài khoản User mới** | Email bạn đăng ký tại `/register` | Mật khẩu bạn đặt | `ROLE_USER` | Cần xác thực OTP qua email tại `/verify-otp` trước khi đăng nhập. |

> Trang `/login` có sẵn các nút **Tài khoản test nhanh** ngay dưới dòng *"Chưa có tài khoản? Đăng ký ngay"* — bấm vào để tự động điền Email và Mật khẩu.
> Ngoài ra hệ thống hỗ trợ phát và tải lên cả **link YouTube** (`youtube.com/watch?v=...`, `youtu.be/...`) lẫn **file `.mp4` upload từ máy**.

---

## 4. Hướng dẫn cấu hình, import Database & chạy ứng dụng

### Yêu cầu môi trường
- **JDK 21**
- **Maven** (hoặc chạy trực tiếp từ STS / Eclipse / IntelliJ)
- **MySQL Server**

### Bước 1: Import Database (tùy chọn cho người chấm điểm)
- Chạy `database/schema.sql` để tạo database `BanHang` và các bảng (`roles`, `users`, `categories`, `videos`).
- Chạy `database/seed_data.sql` để nạp sẵn 3 tài khoản mẫu (`admin@videohub.vn`, `manager01@videohub.vn`, `user01@gmail.com`), 4 danh mục và 6 video YouTube mẫu.

### Bước 2: Tạo file `.env`
Sao chép `.env.example` thành `.env` ở thư mục gốc (ngang cấp `pom.xml`) và điền thông tin phù hợp với máy của bạn:

- `DB_URL`, `DB_USER`, `DB_PASSWORD` (kết nối MySQL)
- `SMTP_HOST`, `SMTP_PORT`, `SMTP_FROM_EMAIL`, `SMTP_PASSWORD`, `SMTP_SENDER_NAME` (gửi OTP)
- `CLOUDINARY_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET` (upload ảnh)
- *(Tùy chọn)* `ADMIN_EMAIL`, `ADMIN_PASSWORD` (mặc định là `admin@videohub.vn` / `123456`)

### Bước 2: Chạy ứng dụng
```bash
mvn spring-boot:run
```
Hoặc chạy class `com.hoanganh.baitap9.Baitap9Application` trong IDE.

Truy cập:
- Trang đăng nhập: `http://localhost:8080/login`
- Trang chủ: `http://localhost:8080/home`

---

## 5. Hướng dẫn kiểm thử

### A. Kiểm thử tự động (dùng H2 in-memory, không cần MySQL)
Chạy lệnh:
```bash
mvn test
```
Bộ test gồm **8 test cases** trong `Baitap9ApplicationTests` và `SecurityLoginTests`:
1. `contextLoads`: Kiểm tra context Spring Boot khởi động thành công.
2. `dataInitializerSeedsRolesAndAdminUserAndSyncsLegacyUser`: Kiểm tra seed `ROLE_ADMIN`, `ROLE_MANAGER`, `ROLE_USER`, tạo `admin@videohub.vn` và kiểm tra `UserMapper.toDto(...)`.
3. `loginPageRendersWithoutDialectAndContainsEmailFieldAndCsrf`: `GET /login` trả về `200`, có `name="email"`, `name="password"`, `name="_csrf"`.
4. `loginWithValidAdminEmailRedirectsAndShowsEmailInHeader`: Đăng nhập `admin@videohub.vn` / `123456` chuyển hướng `/admin/categories/searchpaginated`, lưu `session.account`, và `GET /home` hiển thị `admin@videohub.vn` ở header.
5. `loginWithInvalidPasswordRedirectsToError`: Sai mật khẩu chuyển hướng `/login?error=true`.
6. `loginWithDisabledUserFails`: Tài khoản chưa kích hoạt (`status = 0`) bị từ chối và chuyển hướng `/login?error=true`.
7. `roleBasedAuthorizationEnforced`: Kiểm tra phân quyền `/admin/users` (Anonymous -> `/login`, `ROLE_USER` -> `403 /access-denied`, `ROLE_ADMIN` -> `200`).
8. `logoutWithCsrfInvalidatesSessionAndRedirects`: `POST /logout` kèm CSRF chuyển hướng `/login?logout=true`.

### B. Kịch bản kiểm thử thủ công (Manual Test Checklist)
1. **Đăng nhập Admin:** Vào `http://localhost:8080/login`, nhập `admin@videohub.vn` / `123456` → chuyển hướng `/admin/categories/searchpaginated`, header hiển thị `admin@videohub.vn`.
2. **Đăng nhập sai mật khẩu / chưa kích hoạt:** Nhập sai mật khẩu → chuyển hướng `/login?error=true` và hiện thông báo lỗi.
3. **Kiểm tra phân quyền:**
   - Chưa đăng nhập truy cập `/admin/users` → bị chuyển về `/login`.
   - Đăng nhập bằng tài khoản `ROLE_USER` rồi truy cập `/admin/users` → hiển thị trang `403` (`/access-denied`).
4. **Đăng xuất:** Bấm nút **Đăng xuất** trên header hoặc sidebar (gửi POST kèm CSRF) → chuyển hướng `/login?logout=true`.
5. **Đăng ký OTP & Quên mật khẩu:** Thử `/register` → `/verify-otp` → `/login?verified=true`, và `/forgot-password` → `/reset-password` → `/login?reset=true`.
