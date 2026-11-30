package com.example.demo.controller;

import com.example.demo.model.Customer;
import com.example.demo.repository.CustomerRepository;
import com.example.demo.service.EmailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/auth/forgot-password")
public class ForgotPasswordController {

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private EmailService emailService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // Lưu trữ mã OTP trong bộ nhớ tạm (email -> OtpData)
    private static class OtpData {
        String code;
        long expiryTime;

        OtpData(String code, long expiryTime) {
            this.code = code;
            this.expiryTime = expiryTime;
        }
    }

    private final Map<String, OtpData> otpStorage = new ConcurrentHashMap<>();

    // 1. Gửi mã xác thực qua email
    @PostMapping("/send-code")
    public ResponseEntity<Map<String, Object>> sendCode(@RequestParam String email) {
        Map<String, Object> response = new HashMap<>();
        
        if (email == null || email.trim().isEmpty()) {
            response.put("success", false);
            response.put("message", "Vui lòng nhập địa chỉ email.");
            return ResponseEntity.badRequest().body(response);
        }

        email = email.trim();
        if (!customerRepository.existsByEmail(email)) {
            response.put("success", false);
            response.put("message", "Địa chỉ email không tồn tại trong hệ thống.");
            return ResponseEntity.ok(response);
        }

        // Tạo mã OTP 6 chữ số
        String otp = String.format("%06d", new Random().nextInt(1000000));
        
        // Hiệu lực 5 phút
        long expiryTime = System.currentTimeMillis() + (5 * 60 * 1000);
        otpStorage.put(email, new OtpData(otp, expiryTime));

        // Gửi email
        emailService.sendOtpEmail(email, otp);

        response.put("success", true);
        response.put("message", "Mã xác thực đã được gửi đến email của bạn.");
        return ResponseEntity.ok(response);
    }

    // 2. Xác thực mã OTP
    @PostMapping("/verify-code")
    public ResponseEntity<Map<String, Object>> verifyCode(@RequestParam String email, @RequestParam String code) {
        Map<String, Object> response = new HashMap<>();
        
        if (email == null || email.trim().isEmpty() || code == null || code.trim().isEmpty()) {
            response.put("success", false);
            response.put("message", "Thông tin xác thực không đầy đủ.");
            return ResponseEntity.badRequest().body(response);
        }

        email = email.trim();
        code = code.trim();

        OtpData otpData = otpStorage.get(email);
        if (otpData == null) {
            response.put("success", false);
            response.put("message", "Không tìm thấy yêu cầu đặt lại mật khẩu cho email này.");
            return ResponseEntity.ok(response);
        }

        if (System.currentTimeMillis() > otpData.expiryTime) {
            otpStorage.remove(email);
            response.put("success", false);
            response.put("message", "Mã xác thực đã hết hạn. Vui lòng gửi lại mã mới.");
            return ResponseEntity.ok(response);
        }

        if (!otpData.code.equals(code)) {
            response.put("success", false);
            response.put("message", "Mã xác thực không chính xác.");
            return ResponseEntity.ok(response);
        }

        response.put("success", true);
        response.put("message", "Mã xác thực chính xác.");
        return ResponseEntity.ok(response);
    }

    // 3. Đặt lại mật khẩu mới
    @PostMapping("/reset")
    public ResponseEntity<Map<String, Object>> resetPassword(
            @RequestParam String email,
            @RequestParam String code,
            @RequestParam String newPassword,
            @RequestParam String confirmPassword) {
        
        Map<String, Object> response = new HashMap<>();
        
        if (email == null || email.trim().isEmpty() || code == null || code.trim().isEmpty() ||
            newPassword == null || newPassword.isEmpty() || confirmPassword == null || confirmPassword.isEmpty()) {
            response.put("success", false);
            response.put("message", "Vui lòng nhập đầy đủ các thông tin yêu cầu.");
            return ResponseEntity.badRequest().body(response);
        }

        email = email.trim();
        code = code.trim();

        // 1. Kiểm tra lại OTP để bảo đảm tính bảo mật
        OtpData otpData = otpStorage.get(email);
        if (otpData == null || System.currentTimeMillis() > otpData.expiryTime || !otpData.code.equals(code)) {
            response.put("success", false);
            response.put("message", "Mã xác thực không hợp lệ hoặc đã hết hạn. Vui lòng thử lại.");
            return ResponseEntity.ok(response);
        }

        // 2. Kiểm tra mật khẩu trùng khớp
        if (!newPassword.equals(confirmPassword)) {
            response.put("success", false);
            response.put("message", "Mật khẩu xác nhận không khớp với mật khẩu mới.");
            return ResponseEntity.ok(response);
        }

        // 3. Kiểm tra độ dài mật khẩu mới (tối thiểu 6 ký tự)
        if (newPassword.length() < 6) {
            response.put("success", false);
            response.put("message", "Mật khẩu mới phải có ít nhất 6 ký tự.");
            return ResponseEntity.ok(response);
        }

        // 4. Tìm khách hàng và cập nhật mật khẩu
        Customer customer = customerRepository.findByEmail(email).orElse(null);
        if (customer == null) {
            response.put("success", false);
            response.put("message", "Không tìm thấy thông tin tài khoản cần đặt lại mật khẩu.");
            return ResponseEntity.ok(response);
        }

        customer.setPassword(passwordEncoder.encode(newPassword));
        customerRepository.save(customer);

        // Xóa OTP sau khi thành công
        otpStorage.remove(email);

        response.put("success", true);
        response.put("message", "Mật khẩu của bạn đã được thay đổi thành công.");
        return ResponseEntity.ok(response);
    }
}
