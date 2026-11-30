package com.example.demo.controller;

import com.example.demo.model.ConciergeMessage;
import com.example.demo.model.Customer;
import com.example.demo.repository.ConciergeMessageRepository;
import com.example.demo.repository.CustomerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Controller
public class ConciergeController {

    @Autowired
    private ConciergeMessageRepository conciergeMessageRepository;

    @Autowired
    private CustomerRepository customerRepository;

    // --- CLIENT API ---

    @GetMapping("/thongtincanhan/concierge/messages")
    @ResponseBody
    public ResponseEntity<?> getClientMessages(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(401).body("Unauthorized");
        }
        String email = authentication.getName();
        Customer customer = customerRepository.findByEmail(email).orElse(null);
        if (customer == null) {
            return ResponseEntity.status(404).body("Customer not found");
        }

        List<ConciergeMessage> messages = conciergeMessageRepository.findByCustomerOrderByTimestampAsc(customer);
        
        // Mark as read by customer
        boolean updated = false;
        for (ConciergeMessage msg : messages) {
            if (!msg.isReadByCustomer()) {
                msg.setReadByCustomer(true);
                updated = true;
            }
        }
        if (updated) {
            conciergeMessageRepository.saveAll(messages);
        }

        // Return simplified list to avoid infinite serialization loops
        List<Map<String, Object>> response = new ArrayList<>();
        for (ConciergeMessage msg : messages) {
            response.add(Map.of(
                "id", msg.getId(),
                "sender", msg.getSender(),
                "content", msg.getContent(),
                "timestamp", msg.getTimestamp().format(DateTimeFormatter.ofPattern("dd/MM HH:mm"))
            ));
        }
        return ResponseEntity.ok(response);
    }

    @GetMapping("/thongtincanhan/concierge/unread-count")
    @ResponseBody
    public ResponseEntity<?> getClientUnreadCount(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(401).body("Unauthorized");
        }
        String email = authentication.getName();
        Customer customer = customerRepository.findByEmail(email).orElse(null);
        if (customer == null) {
            return ResponseEntity.status(404).body("Customer not found");
        }
        long unreadCount = conciergeMessageRepository.countByCustomerAndSenderAndReadByCustomerFalse(customer, "ADMIN");
        return ResponseEntity.ok(Map.of("unreadCount", unreadCount));
    }

    @PostMapping("/thongtincanhan/concierge/send")
    @ResponseBody
    public ResponseEntity<?> sendClientMessage(@RequestParam("content") String content, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(401).body("Unauthorized");
        }
        if (content == null || content.trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Content cannot be empty");
        }

        String email = authentication.getName();
        Customer customer = customerRepository.findByEmail(email).orElse(null);
        if (customer == null) {
            return ResponseEntity.status(404).body("Customer not found");
        }

        ConciergeMessage message = new ConciergeMessage();
        message.setCustomer(customer);
        message.setSender("CUSTOMER");
        message.setContent(content.trim());
        message.setTimestamp(LocalDateTime.now());
        message.setReadByCustomer(true);
        message.setReadByAdmin(false);

        conciergeMessageRepository.save(message);

        return ResponseEntity.ok(Map.of(
            "id", message.getId(),
            "sender", message.getSender(),
            "content", message.getContent(),
            "timestamp", message.getTimestamp().format(DateTimeFormatter.ofPattern("dd/MM HH:mm"))
        ));
    }

    // --- ADMIN VIEW & API ---

    @GetMapping("/admin/concierge")
    public String viewAdminConcierge(Model model, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/dangnhap";
        }
        // Initial load active customers
        List<Customer> activeCustomers = conciergeMessageRepository.findActiveChatCustomers();
        model.addAttribute("activeCustomers", activeCustomers);
        return "admin/Concierge";
    }

    @GetMapping("/admin/concierge/users")
    @ResponseBody
    public ResponseEntity<?> getActiveChatUsers(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(401).body("Unauthorized");
        }

        List<Customer> activeCustomers = conciergeMessageRepository.findActiveChatCustomers();
        List<Map<String, Object>> response = new ArrayList<>();

        for (Customer customer : activeCustomers) {
            List<ConciergeMessage> history = conciergeMessageRepository.findByCustomerOrderByTimestampAsc(customer);
            String lastMessage = "";
            String lastTime = "";
            long unreadCount = 0;

            if (!history.isEmpty()) {
                ConciergeMessage last = history.get(history.size() - 1);
                lastMessage = last.getContent();
                lastTime = last.getTimestamp().format(DateTimeFormatter.ofPattern("dd/MM HH:mm"));
                unreadCount = history.stream().filter(msg -> !msg.isReadByAdmin()).count();
            }

            response.add(Map.of(
                "customerId", customer.getCustomerId(),
                "name", customer.getName(),
                "email", customer.getEmail(),
                "lastMessage", lastMessage.length() > 30 ? lastMessage.substring(0, 27) + "..." : lastMessage,
                "lastTime", lastTime,
                "unreadCount", unreadCount
            ));
        }

        return ResponseEntity.ok(response);
    }

    @GetMapping("/admin/concierge/messages/{customerId}")
    @ResponseBody
    public ResponseEntity<?> getAdminMessagesForUser(@PathVariable("customerId") Long customerId, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(401).body("Unauthorized");
        }

        Customer customer = customerRepository.findById(customerId).orElse(null);
        if (customer == null) {
            return ResponseEntity.status(404).body("Customer not found");
        }

        List<ConciergeMessage> messages = conciergeMessageRepository.findByCustomerOrderByTimestampAsc(customer);

        // Mark as read by admin
        boolean updated = false;
        for (ConciergeMessage msg : messages) {
            if (!msg.isReadByAdmin()) {
                msg.setReadByAdmin(true);
                updated = true;
            }
        }
        if (updated) {
            conciergeMessageRepository.saveAll(messages);
        }

        List<Map<String, Object>> response = new ArrayList<>();
        for (ConciergeMessage msg : messages) {
            response.add(Map.of(
                "id", msg.getId(),
                "sender", msg.getSender(),
                "content", msg.getContent(),
                "timestamp", msg.getTimestamp().format(DateTimeFormatter.ofPattern("dd/MM HH:mm"))
            ));
        }

        return ResponseEntity.ok(response);
    }

    @PostMapping("/admin/concierge/send")
    @ResponseBody
    public ResponseEntity<?> sendAdminMessage(@RequestParam("customerId") Long customerId, @RequestParam("content") String content, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(401).body("Unauthorized");
        }
        if (content == null || content.trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Content cannot be empty");
        }

        Customer customer = customerRepository.findById(customerId).orElse(null);
        if (customer == null) {
            return ResponseEntity.status(404).body("Customer not found");
        }

        ConciergeMessage message = new ConciergeMessage();
        message.setCustomer(customer);
        message.setSender("ADMIN");
        message.setContent(content.trim());
        message.setTimestamp(LocalDateTime.now());
        message.setReadByCustomer(false);
        message.setReadByAdmin(true);

        conciergeMessageRepository.save(message);

        return ResponseEntity.ok(Map.of(
            "id", message.getId(),
            "sender", message.getSender(),
            "content", message.getContent(),
            "timestamp", message.getTimestamp().format(DateTimeFormatter.ofPattern("dd/MM HH:mm"))
        ));
    }
}
