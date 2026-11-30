package com.example.demo.config;

import com.example.demo.model.Customer;
import com.example.demo.model.Role;
import com.example.demo.repository.CustomerRepository;
import com.example.demo.repository.RoleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Collections;

@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        // Kiểm tra xem ROLE_ADMIN đã tồn tại chưa
        Role adminRole = roleRepository.findByName("ROLE_ADMIN").orElse(null);
        if (adminRole == null) {
            adminRole = new Role();
            adminRole.setName("ROLE_ADMIN");
            roleRepository.save(adminRole);
        }

        // Kiểm tra xem ROLE_USER đã tồn tại chưa
        Role userRole = roleRepository.findByName("ROLE_USER").orElse(null);
        if (userRole == null) {
            userRole = new Role();
            userRole.setName("ROLE_USER");
            roleRepository.save(userRole);
        }

        // Tạo tài khoản admin mặc định nếu chưa có
        if (!customerRepository.existsByEmail("admin@horologe.com")) {
            Customer admin = new Customer();
            admin.setName("Quản Trị Viên");
            admin.setEmail("admin@horologe.com");
            admin.setPassword(passwordEncoder.encode("admin123")); // Mật khẩu là: admin123
            admin.setRoles(Collections.singleton(adminRole));
            
            customerRepository.save(admin);
            System.out.println("====== TÀI KHOẢN ADMIN ĐÃ ĐƯỢC TẠO ======");
            System.out.println("Email: admin@horologe.com");
            System.out.println("Mật khẩu: admin123");
            System.out.println("=========================================");
        }
    }
}
