package com.example.demo.controller;

import com.example.demo.model.Customer;
import com.example.demo.model.Product;
import com.example.demo.model.ShippingAddress;
import com.example.demo.repository.CustomerRepository;
import com.example.demo.repository.ProductRepository;
import com.example.demo.repository.ShippingAddressRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
public class CheckoutController {

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ShippingAddressRepository shippingAddressRepository;

    @Autowired
    private com.example.demo.repository.CartItemRepository cartItemRepository;

    @Autowired
    private com.example.demo.repository.PromotionRepository promotionRepository;

    @GetMapping("/thanhtoan")
    public String viewThanhToanPage(
            @RequestParam(value = "productId", required = false) Long productId,
            @RequestParam(value = "selectedIds", required = false) String selectedIds,
            Model model,
            Authentication authentication) {
        
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/dangnhap";
        }
        
        String email = authentication.getName();
        Customer customer = customerRepository.findByEmail(email).orElse(null);
        if (customer != null) {
            model.addAttribute("customer", customer);
            List<ShippingAddress> addresses = shippingAddressRepository.findByCustomer(customer);
            model.addAttribute("addresses", addresses);
            
            // Kiểm tra xem địa chỉ nào đang có đơn hàng "Chờ xác nhận"
            List<Long> lockedAddressIds = new java.util.ArrayList<>();
            for (ShippingAddress addr : addresses) {
                if (orderRepository.existsByShippingAddressAndStatus(addr, "Chờ xác nhận")) {
                    lockedAddressIds.add(addr.getId());
                }
            }
            model.addAttribute("lockedAddressIds", lockedAddressIds);
            
            // Nếu có nhiều địa chỉ, tìm địa chỉ mặc định
            ShippingAddress defaultAddress = addresses.stream()
                    .filter(ShippingAddress::isDefault)
                    .findFirst()
                    .orElse(addresses.isEmpty() ? null : addresses.get(0));
            
            model.addAttribute("defaultAddress", defaultAddress);
        }
        
        double total = 0;
        if (productId != null) {
            Product product = productRepository.findById(productId).orElse(null);
            model.addAttribute("buyNowProduct", product);
            if (product != null) {
                total = product.getPrice();
            }
        } else if (customer != null) {
            List<com.example.demo.model.CartItem> cartItems = cartItemRepository.findByCustomer(customer);
            
            // Lọc ra các sản phẩm được chọn nếu có tham số selectedIds
            if (selectedIds != null && !selectedIds.isEmpty()) {
                List<Long> ids = java.util.Arrays.stream(selectedIds.split(","))
                        .map(Long::valueOf)
                        .toList();
                cartItems = cartItems.stream()
                        .filter(item -> ids.contains(item.getId()))
                        .toList();
                model.addAttribute("selectedIds", selectedIds);
            }
            
            model.addAttribute("cartItems", cartItems);
            total = cartItems.stream().mapToDouble(item -> item.getProduct().getPrice() * item.getQuantity()).sum();
        }
        model.addAttribute("totalPrice", total);
        
        List<com.example.demo.model.Promotion> promotions = promotionRepository.findAll();
        model.addAttribute("promotions", promotions);
        
        return "user/ThanhToan";
    }

    @Autowired
    private com.example.demo.repository.OrderRepository orderRepository;

    @Autowired
    private com.example.demo.repository.OrderDetailRepository orderDetailRepository;

    @PostMapping("/dathang")
    public String placeOrder(
            @RequestParam("paymentMethod") String paymentMethod,
            @RequestParam("totalAmount") double totalAmount,
            @RequestParam("addressId") Long addressId,
            @RequestParam(value = "productId", required = false) Long productId,
            @RequestParam(value = "selectedIds", required = false) String selectedIds,
            @RequestParam(value = "promotionId", required = false) Long promotionId,
            Authentication authentication,
            org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/dangnhap";
        }

        String email = authentication.getName();
        Customer customer = customerRepository.findByEmail(email).orElse(null);
        if (customer == null) return "redirect:/dangnhap";

        // 1. Kiểm tra số lượng tồn kho trước khi đặt hàng
        if (productId != null) {
            Product product = productRepository.findById(productId).orElse(null);
            if (product == null) {
                redirectAttributes.addFlashAttribute("error", "Sản phẩm không tồn tại.");
                return "redirect:/thanhtoan?productId=" + productId;
            }
            if (product.getStockQuantity() < 1) {
                redirectAttributes.addFlashAttribute("error", "Sản phẩm " + product.getName() + " hiện đã hết hàng hoặc không đủ số lượng để bán.");
                return "redirect:/thanhtoan?productId=" + productId;
            }
        } else if (selectedIds != null && !selectedIds.isEmpty()) {
            List<Long> ids = java.util.Arrays.stream(selectedIds.split(","))
                    .map(Long::valueOf)
                    .toList();
            List<com.example.demo.model.CartItem> cartItems = cartItemRepository.findAllById(ids);
            
            for (com.example.demo.model.CartItem item : cartItems) {
                if (item.getProduct().getStockQuantity() < item.getQuantity()) {
                    redirectAttributes.addFlashAttribute("error", "Sản phẩm " + item.getProduct().getName() + " không đủ số lượng trong kho. Chỉ còn " + item.getProduct().getStockQuantity() + " sản phẩm.");
                    return "redirect:/thanhtoan?selectedIds=" + selectedIds;
                }
            }
        }

        // 2. Kiểm tra mã giảm giá (nếu có)
        double discountPercent = 0;
        if (promotionId != null) {
            com.example.demo.model.Promotion promotion = promotionRepository.findById(promotionId).orElse(null);
            if (promotion != null && !promotion.isExpired()) {
                discountPercent = promotion.getDiscountPercent();
            }
        }

        // 3. Tạo đơn hàng (Order)
        com.example.demo.model.Order order = new com.example.demo.model.Order();
        order.setCustomer(customer);
        order.setTotalAmount(totalAmount); // Tổng tiền đã giảm từ frontend gửi lên
        order.setStatus("Chờ xác nhận");
        order.setOrderDate(java.time.LocalDateTime.now());
        
        // Lưu địa chỉ giao hàng vào đơn hàng
        ShippingAddress sa = shippingAddressRepository.findById(addressId).orElse(null);
        order.setShippingAddress(sa);
        
        order = orderRepository.save(order);

        // 4. Tạo chi tiết đơn hàng (OrderDetail) và Trừ kho sản phẩm
        if (productId != null) {
            Product product = productRepository.findById(productId).orElse(null);
            if (product != null) {
                com.example.demo.model.OrderDetail detail = new com.example.demo.model.OrderDetail();
                detail.setOrder(order);
                detail.setProduct(product);
                detail.setQuantity(1);
                
                // Tính giá đã giảm cho từng item (chỉ áp dụng mã giảm giá nếu sản phẩm được phép dùng mã đó)
                boolean isEligible = false;
                if (promotionId != null && product.getPromotions() != null) {
                    for (com.example.demo.model.Promotion p : product.getPromotions()) {
                        if (p.getPromotionId().equals(promotionId)) {
                            isEligible = true;
                            break;
                        }
                    }
                }
                double itemDiscountPercent = isEligible ? discountPercent : 0.0;
                double discountedPrice = product.getPrice() * (1 - itemDiscountPercent / 100.0);
                detail.setPrice(discountedPrice);
                
                orderDetailRepository.save(detail);

                // Trừ tồn kho
                product.setStockQuantity(product.getStockQuantity() - 1);
                if (product.getStockQuantity() == 0) {
                    product.setStatus("Hết hàng");
                }
                productRepository.save(product);
            }
        } else if (selectedIds != null && !selectedIds.isEmpty()) {
            List<Long> ids = java.util.Arrays.stream(selectedIds.split(","))
                    .map(Long::valueOf)
                    .toList();
            List<com.example.demo.model.CartItem> cartItems = cartItemRepository.findAllById(ids);
            
            for (com.example.demo.model.CartItem item : cartItems) {
                com.example.demo.model.OrderDetail detail = new com.example.demo.model.OrderDetail();
                detail.setOrder(order);
                detail.setProduct(item.getProduct());
                detail.setQuantity(item.getQuantity());
                
                // Tính giá đã giảm cho từng item (chỉ áp dụng mã giảm giá nếu sản phẩm được phép dùng mã đó)
                Product product = item.getProduct();
                boolean isEligible = false;
                if (promotionId != null && product.getPromotions() != null) {
                    for (com.example.demo.model.Promotion p : product.getPromotions()) {
                        if (p.getPromotionId().equals(promotionId)) {
                            isEligible = true;
                            break;
                        }
                    }
                }
                double itemDiscountPercent = isEligible ? discountPercent : 0.0;
                double discountedPrice = product.getPrice() * (1 - itemDiscountPercent / 100.0);
                detail.setPrice(discountedPrice);
                
                orderDetailRepository.save(detail);
                
                // Trừ tồn kho
                product.setStockQuantity(product.getStockQuantity() - item.getQuantity());
                if (product.getStockQuantity() == 0) {
                    product.setStatus("Hết hàng");
                }
                productRepository.save(product);
                
                // Xóa khỏi giỏ hàng
                cartItemRepository.delete(item);
            }
        }

        return "redirect:/thanh-toan-thanh-cong";
    }

    @GetMapping("/thanh-toan-thanh-cong")
    public String viewSuccessPage() {
        return "user/ThanhToanThanhCong";
    }

    @PostMapping("/muangay")
    public String buyNow(@RequestParam("productId") Long productId, Authentication authentication, Model model) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/dangnhap";
        }
        
        // Chuyển hướng tới trang thanh toán với tham số productId
        return "redirect:/thanhtoan?productId=" + productId;
    }

    @PostMapping("/diachi/them")
    public String addShippingAddress(
            @RequestParam("receiverName") String receiverName,
            @RequestParam("phoneNumber") String phoneNumber,
            @RequestParam("address") String address,
            @RequestParam(value = "productId", required = false) Long productId,
            @RequestParam(value = "selectedIds", required = false) String selectedIds,
            Authentication authentication) {
        
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/dangnhap";
        }

        String email = authentication.getName();
        Customer customer = customerRepository.findByEmail(email).orElse(null);
        if (customer != null) {
            List<ShippingAddress> existingAddresses = shippingAddressRepository.findByCustomer(customer);
            boolean isFirst = existingAddresses.isEmpty();

            ShippingAddress newAddress = new ShippingAddress();
            newAddress.setCustomer(customer);
            newAddress.setReceiverName(receiverName);
            newAddress.setPhoneNumber(phoneNumber);
            newAddress.setAddress(address);
            newAddress.setDefault(isFirst); // Nếu là địa chỉ đầu tiên thì mặc định

            shippingAddressRepository.save(newAddress);
            
            // Cập nhật số điện thoại cho customer nếu customer chưa có
            if (customer.getPhone() == null || customer.getPhone().isEmpty()) {
                customer.setPhone(phoneNumber);
                customerRepository.save(customer);
            }
        }

        StringBuilder redirectUrl = new StringBuilder("redirect:/thanhtoan");
        if (productId != null) {
            redirectUrl.append("?productId=").append(productId);
        } else if (selectedIds != null && !selectedIds.isEmpty()) {
            redirectUrl.append("?selectedIds=").append(selectedIds);
        }
        return redirectUrl.toString();
    }

    @PostMapping("/diachi/macdinh")
    public String setDefaultAddress(
            @RequestParam("addressId") Long addressId,
            @RequestParam(value = "productId", required = false) Long productId,
            @RequestParam(value = "selectedIds", required = false) String selectedIds,
            Authentication authentication) {
        
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/dangnhap";
        }

        String email = authentication.getName();
        Customer customer = customerRepository.findByEmail(email).orElse(null);
        if (customer != null) {
            List<ShippingAddress> existingAddresses = shippingAddressRepository.findByCustomer(customer);
            for (ShippingAddress addr : existingAddresses) {
                if (addr.getId().equals(addressId)) {
                    addr.setDefault(true);
                } else {
                    addr.setDefault(false);
                }
                shippingAddressRepository.save(addr);
            }
        }

        StringBuilder redirectUrl = new StringBuilder("redirect:/thanhtoan");
        if (productId != null) {
            redirectUrl.append("?productId=").append(productId);
        } else if (selectedIds != null && !selectedIds.isEmpty()) {
            redirectUrl.append("?selectedIds=").append(selectedIds);
        }
        return redirectUrl.toString();
    }

    @PostMapping("/diachi/sua")
    public String editShippingAddress(
            @RequestParam("addressId") Long addressId,
            @RequestParam("receiverName") String receiverName,
            @RequestParam("phoneNumber") String phoneNumber,
            @RequestParam("address") String address,
            @RequestParam(value = "productId", required = false) Long productId,
            @RequestParam(value = "selectedIds", required = false) String selectedIds,
            Authentication authentication) {
        
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/dangnhap";
        }

        ShippingAddress existingAddress = shippingAddressRepository.findById(addressId).orElse(null);
        if (existingAddress != null) {
            existingAddress.setReceiverName(receiverName);
            existingAddress.setPhoneNumber(phoneNumber);
            existingAddress.setAddress(address);
            shippingAddressRepository.save(existingAddress);
        }

        StringBuilder redirectUrl = new StringBuilder("redirect:/thanhtoan");
        if (productId != null) {
            redirectUrl.append("?productId=").append(productId);
        } else if (selectedIds != null && !selectedIds.isEmpty()) {
            redirectUrl.append("?selectedIds=").append(selectedIds);
        }
        return redirectUrl.toString();
    }
}
