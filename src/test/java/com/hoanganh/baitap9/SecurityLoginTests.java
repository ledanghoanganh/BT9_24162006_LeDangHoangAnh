package com.hoanganh.baitap9;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Date;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.hoanganh.baitap9.dto.UserDTO;
import com.hoanganh.baitap9.entity.Role;
import com.hoanganh.baitap9.entity.User;
import com.hoanganh.baitap9.mapper.UserMapper;
import com.hoanganh.baitap9.repository.RoleRepository;
import com.hoanganh.baitap9.repository.UserRepository;

@SpringBootTest
@ActiveProfiles("test")
class SecurityLoginTests {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserMapper userMapper;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(webApplicationContext)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @Test
    void dataInitializerSeedsRolesAndAdminUserAndSyncsLegacyUser() {
        assertThat(roleRepository.findByNameIgnoreCase("ROLE_ADMIN")).isPresent();
        assertThat(roleRepository.findByNameIgnoreCase("ROLE_MANAGER")).isPresent();
        assertThat(roleRepository.findByNameIgnoreCase("ROLE_USER")).isPresent();

        User admin = userRepository.findByEmailWithRole("admin@videohub.vn").orElse(null);
        assertThat(admin).isNotNull();
        assertThat(admin.getRole()).isNotNull();
        assertThat(admin.getRole().getName()).isEqualTo("ROLE_ADMIN");

        UserDTO dto = userMapper.toDto(admin);
        assertThat(dto.getEmail()).isEqualTo("admin@videohub.vn");
        assertThat(dto.getFullName()).isEqualTo("System Administrator");
        assertThat(dto.getRoleId()).isEqualTo(admin.getRole().getId());
        assertThat(dto.getRoleName()).isEqualTo("ROLE_ADMIN");
        assertThat(dto.isEnabled()).isTrue();
    }

    @Test
    void loginPageRendersWithoutDialectAndContainsEmailFieldAndCsrf() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"email\"")))
                .andExpect(content().string(containsString("name=\"password\"")))
                .andExpect(content().string(containsString("name=\"_csrf\"")))
                .andExpect(content().string(containsString("fillTestAccount('admin@videohub.vn', '123456')")))
                .andExpect(content().string(containsString("fillTestAccount('manager01@videohub.vn', '123456')")))
                .andExpect(content().string(containsString("fillTestAccount('user01@gmail.com', '123456')")));
    }

    @Test
    void databaseSchemaAndSeedSqlExistWithValidBcryptHash() throws Exception {
        Path schemaPath = Path.of("database", "schema.sql");
        Path seedPath = Path.of("database", "seed_data.sql");
        assertThat(Files.exists(schemaPath)).isTrue();
        assertThat(Files.exists(seedPath)).isTrue();

        String seedSql = Files.readString(seedPath);
        Matcher m = Pattern.compile("\\$2a\\$10\\$[A-Za-z0-9./]{53}").matcher(seedSql);
        assertThat(m.find()).isTrue();
        assertThat(passwordEncoder.matches("123456", m.group())).isTrue();
    }

    @Test
    void loginWithManagerAndUserEmailRedirectsCorrectly() throws Exception {
        mockMvc.perform(post("/login")
                        .param("email", "manager01@videohub.vn")
                        .param("password", "123456")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/categories/searchpaginated"));

        mockMvc.perform(post("/login")
                        .param("email", "user01@gmail.com")
                        .param("password", "123456")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/home"));
    }

    @Test
    void loginWithValidAdminEmailRedirectsAndShowsEmailInHeader() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/login")
                        .param("email", "admin@videohub.vn")
                        .param("password", "123456")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/categories/searchpaginated"))
                .andReturn();

        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertThat(session).isNotNull();
        assertThat(session.getAttribute("account")).isNotNull();

        mockMvc.perform(get("/home").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("admin@videohub.vn")))
                .andExpect(content().string(containsString("/logout")));
    }

    @Test
    void loginWithInvalidPasswordRedirectsToError() throws Exception {
        mockMvc.perform(post("/login")
                        .param("email", "admin@videohub.vn")
                        .param("password", "wrongpass")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=true"));
    }

    @Test
    void loginWithDisabledUserFails() throws Exception {
        String disabledEmail = "disabled_test@videohub.vn";
        if (!userRepository.existsByEmailIgnoreCase(disabledEmail)) {
            Role userRole = roleRepository.findByNameIgnoreCase("ROLE_USER").orElseThrow();
            userRepository.save(User.builder()
                    .username("disabled_test")
                    .email(disabledEmail)
                    .fullname("Disabled User")
                    .password(passwordEncoder.encode("123456"))
                    .roleid(5)
                    .role(userRole)
                    .status(0)
                    .createddate(new Date())
                    .build());
        }

        mockMvc.perform(post("/login")
                        .param("email", disabledEmail)
                        .param("password", "123456")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=true"));
    }

    @Test
    void roleBasedAuthorizationEnforced() throws Exception {
        mockMvc.perform(get("/admin/users"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        mockMvc.perform(get("/admin/users").with(user("normal@videohub.vn").roles("USER")))
                .andExpect(status().isForbidden())
                .andExpect(forwardedUrl("/access-denied"));

        mockMvc.perform(get("/admin/users").with(user("admin@videohub.vn").roles("ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void logoutWithCsrfInvalidatesSessionAndRedirects() throws Exception {
        mockMvc.perform(post("/logout").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?logout=true"));
    }
}

