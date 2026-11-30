package com.example.demo.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @org.springframework.beans.factory.annotation.Value("${spring.mail.username:}")
    private String fromEmail;

    public void sendOtpEmail(String toEmail, String otpCode) {
        String subject = "Mã xác thực khôi phục mật khẩu - HOROLOGE LUXURY GUILD";
        String content = "Chào quý khách,\n\n"
                + "Bạn đã yêu cầu đặt lại mật khẩu cho tài khoản tại HOROLOGE LUXURY GUILD.\n"
                + "Mã xác thực (OTP) của bạn là: " + otpCode + "\n"
                + "Mã này có hiệu lực trong vòng 5 phút. Vui lòng không chia sẻ mã này với bất kỳ ai.\n\n"
                + "Trân trọng,\n"
                + "Ban quản trị HOROLOGE LUXURY GUILD";

        System.out.println("==================================================");
        System.out.println("[OTP SYSTEM] Gửi email đến: " + toEmail);
        System.out.println("[OTP SYSTEM] Mã xác thực (OTP): " + otpCode);
        System.out.println("==================================================");

        if (mailSender != null) {
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                if (fromEmail != null && !fromEmail.trim().isEmpty()) {
                    message.setFrom(fromEmail);
                }
                message.setTo(toEmail);
                message.setSubject(subject);
                message.setText(content);
                mailSender.send(message);
                System.out.println("[OTP SYSTEM] Đã gửi email thực tế thành công qua SMTP.");
            } catch (Exception e) {
                System.err.println("[OTP SYSTEM] Không thể gửi email thực tế qua SMTP (Có thể chưa cấu hình SMTP trong application.properties). Chi tiết lỗi: " + e.getMessage());
            }
        } else {
            System.out.println("[OTP SYSTEM] JavaMailSender chưa được cấu hình. Chỉ in mã xác thực ra Console.");
        }
    }
}
