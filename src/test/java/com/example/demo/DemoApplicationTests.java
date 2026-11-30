package com.example.demo;

import com.example.demo.model.Customer;
import com.example.demo.model.ConciergeMessage;
import com.example.demo.repository.CustomerRepository;
import com.example.demo.repository.ConciergeMessageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DemoApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private ConciergeMessageRepository conciergeMessageRepository;

    private static final String TEST_EMAIL = "testuser@example.com";

    @BeforeEach
    void setUp() {
        // Clean up or ensure a test customer exists
        if (!customerRepository.existsByEmail(TEST_EMAIL)) {
            Customer customer = new Customer();
            customer.setName("Nguyễn Văn Test");
            customer.setEmail(TEST_EMAIL);
            customer.setPassword("password123");
            customer.setPhone("0987654321");
            customer.setAddress("123 Test Street");
            customerRepository.save(customer);
        }
    }

    @Test
    void contextLoads() {
    }

    @Test
    void testViewProfilePage_AuthenticatedUser() throws Exception {
        mockMvc.perform(get("/thongtincanhan").with(user(TEST_EMAIL).authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk())
                .andExpect(view().name("user/Profile"))
                .andExpect(model().attributeExists("customer"))
                .andExpect(model().attributeExists("orders"));
    }

    @Test
    void testUpdateProfile_Success() throws Exception {
        mockMvc.perform(post("/thongtincanhan/update")
                        .with(user(TEST_EMAIL).authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_USER")))
                        .param("name", "Nguyễn Văn Đã Sửa")
                        .param("phone", "0901234567")
                        .param("address", "456 New Address"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/thongtincanhan"))
                .andExpect(flash().attributeExists("success"));

        // Verify changes are persisted in the database
        Optional<Customer> updatedOpt = customerRepository.findByEmail(TEST_EMAIL);
        assertThat(updatedOpt).isPresent();
        Customer updated = updatedOpt.get();
        assertThat(updated.getName()).isEqualTo("Nguyễn Văn Đã Sửa");
        assertThat(updated.getPhone()).isEqualTo("0901234567");
        assertThat(updated.getAddress()).isEqualTo("456 New Address");
    }

    @Test
    void testUpdateProfile_InvalidPhone() throws Exception {
        mockMvc.perform(post("/thongtincanhan/update")
                        .with(user(TEST_EMAIL).authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_USER")))
                        .param("name", "Nguyễn Văn Đã Sửa")
                        .param("phone", "invalid-phone")
                        .param("address", "456 New Address"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/thongtincanhan"))
                .andExpect(flash().attributeExists("error"));

        // Verify changes are NOT persisted in the database
        Optional<Customer> unchangedOpt = customerRepository.findByEmail(TEST_EMAIL);
        assertThat(unchangedOpt).isPresent();
        Customer unchanged = unchangedOpt.get();
        assertThat(unchanged.getPhone()).isEqualTo("0987654321"); // Remains original
    }

    @Test
    void testConcierge_GetMessages_AuthenticatedUser() throws Exception {
        conciergeMessageRepository.deleteAll();

        mockMvc.perform(get("/thongtincanhan/concierge/messages")
                        .with(user(TEST_EMAIL).authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void testConcierge_GetMessages_Unauthorized() throws Exception {
        mockMvc.perform(get("/thongtincanhan/concierge/messages"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void testConcierge_SendMessage_Success() throws Exception {
        mockMvc.perform(post("/thongtincanhan/concierge/send")
                        .with(user(TEST_EMAIL).authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_USER")))
                        .param("content", "Xin chào Concierge"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("Xin chào Concierge"))
                .andExpect(jsonPath("$.sender").value("CUSTOMER"));
    }

    @Test
    void testConcierge_SendMessage_BadRequest() throws Exception {
        mockMvc.perform(post("/thongtincanhan/concierge/send")
                        .with(user(TEST_EMAIL).authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_USER")))
                        .param("content", ""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testAdminConcierge_GetActiveUsers() throws Exception {
        Customer customer = customerRepository.findByEmail(TEST_EMAIL).orElseThrow();
        ConciergeMessage msg = new ConciergeMessage();
        msg.setCustomer(customer);
        msg.setSender("CUSTOMER");
        msg.setContent("Tôi cần giúp đỡ");
        msg.setTimestamp(java.time.LocalDateTime.now());
        conciergeMessageRepository.save(msg);

        mockMvc.perform(get("/admin/concierge/users")
                        .with(user("admin@horologe.com").authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].email").value(TEST_EMAIL))
                .andExpect(jsonPath("$[0].lastMessage").value("Tôi cần giúp đỡ"));
    }

    @Test
    void testAdminConcierge_GetMessagesForUser() throws Exception {
        Customer customer = customerRepository.findByEmail(TEST_EMAIL).orElseThrow();
        
        ConciergeMessage msg = new ConciergeMessage();
        msg.setCustomer(customer);
        msg.setSender("CUSTOMER");
        msg.setContent("Tôi có câu hỏi");
        msg.setTimestamp(java.time.LocalDateTime.now());
        msg.setReadByAdmin(false);
        conciergeMessageRepository.save(msg);

        mockMvc.perform(get("/admin/concierge/messages/" + customer.getCustomerId())
                        .with(user("admin@horologe.com").authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].content").value("Tôi có câu hỏi"));

        Optional<ConciergeMessage> savedMsg = conciergeMessageRepository.findById(msg.getId());
        assertThat(savedMsg).isPresent();
        assertThat(savedMsg.get().isReadByAdmin()).isTrue();
    }

    @Test
    void testAdminConcierge_SendMessage_Success() throws Exception {
        Customer customer = customerRepository.findByEmail(TEST_EMAIL).orElseThrow();

        mockMvc.perform(post("/admin/concierge/send")
                        .with(user("admin@horologe.com").authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_ADMIN")))
                        .param("customerId", String.valueOf(customer.getCustomerId()))
                        .param("content", "Xin chào khách hàng, tôi là Admin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("Xin chào khách hàng, tôi là Admin"))
                .andExpect(jsonPath("$.sender").value("ADMIN"));
    }

    @Test
    void testViewBaoCao_Unauthenticated_RedirectsToLogin() throws Exception {
        mockMvc.perform(get("/quanlybaocao"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dangnhap?loginRequired"));
    }

    @Test
    void testViewBaoCao_RoleUser_Forbidden() throws Exception {
        mockMvc.perform(get("/quanlybaocao")
                        .with(user("user@example.com").authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void testViewBaoCao_RoleAdmin_Success() throws Exception {
        mockMvc.perform(get("/quanlybaocao")
                        .with(user("admin@horologe.com").authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/QuanLyBaoCao"))
                .andExpect(model().attributeExists("revenueMap"))
                .andExpect(model().attributeExists("orderCountMap"))
                .andExpect(model().attributeExists("topSellingProducts"))
                .andExpect(model().attributeExists("mostStockedProducts"))
                .andExpect(model().attributeExists("unsoldProducts"))
                .andExpect(model().attributeExists("topCustomersGlobal"))
                .andExpect(model().attributeExists("newCustomersThisMonth"));
    }

    @Test
    void testExportExcel_RoleAdmin_Success() throws Exception {
        mockMvc.perform(get("/admin/baocao/export-excel")
                        .with(user("admin@horologe.com").authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
    }
}
