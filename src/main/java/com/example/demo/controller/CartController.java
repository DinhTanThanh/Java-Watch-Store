package com.example.demo.controller;

import com.example.demo.model.CartItem;
import com.example.demo.model.Customer;
import com.example.demo.model.Product;
import com.example.demo.repository.CartItemRepository;
import com.example.demo.repository.CustomerRepository;
import com.example.demo.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Optional;

@Controller
public class CartController {

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private com.example.demo.repository.OrderRepository orderRepository;

    @Autowired
    private com.example.demo.repository.ReviewRepository reviewRepository;

    @Autowired
    private com.example.demo.repository.OrderDetailRepository orderDetailRepository;

    @Autowired
    private com.example.demo.repository.WishlistItemRepository wishlistItemRepository;

    @PostMapping("/giohang/them")
    public String addToCart(
            @RequestParam("productId") Long productId, 
            @RequestParam(value = "quantity", required = false, defaultValue = "1") int quantity,
            Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/dangnhap";
        }
        
        String email = authentication.getName();
        Customer customer = customerRepository.findByEmail(email).orElse(null);
        if (customer == null) return "redirect:/dangnhap";
        
        Product product = productRepository.findById(productId).orElse(null);
        if (product != null) {
            Optional<CartItem> existingItem = cartItemRepository.findByCustomerAndProduct(customer, product);
            if (existingItem.isPresent()) {
                CartItem item = existingItem.get();
                item.setQuantity(item.getQuantity() + quantity);
                cartItemRepository.save(item);
            } else {
                CartItem newItem = new CartItem();
                newItem.setCustomer(customer);
                newItem.setProduct(product);
                newItem.setQuantity(quantity);
                cartItemRepository.save(newItem);
            }
        }
        
        return "redirect:/giohang"; // Chuyển đến trang giỏ hàng
    }

    @PostMapping("/api/giohang/them")
    @org.springframework.web.bind.annotation.ResponseBody
    public org.springframework.http.ResponseEntity<?> addToCartAjax(
            @RequestParam("productId") Long productId,
            @RequestParam(value = "quantity", required = false, defaultValue = "1") int quantity,
            Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return org.springframework.http.ResponseEntity.status(401).body(java.util.Map.of("success", false, "message", "Vui lòng đăng nhập"));
        }
        
        String email = authentication.getName();
        Customer customer = customerRepository.findByEmail(email).orElse(null);
        if (customer == null) {
            return org.springframework.http.ResponseEntity.status(401).body(java.util.Map.of("success", false, "message", "Vui lòng đăng nhập"));
        }
        
        Product product = productRepository.findById(productId).orElse(null);
        if (product == null) {
            return org.springframework.http.ResponseEntity.badRequest().body(java.util.Map.of("success", false, "message", "Sản phẩm không tồn tại"));
        }
        
        // Check stock
        int currentInCart = 0;
        Optional<CartItem> existingItem = cartItemRepository.findByCustomerAndProduct(customer, product);
        if (existingItem.isPresent()) {
            currentInCart = existingItem.get().getQuantity();
        }
        
        if (currentInCart + quantity > product.getStockQuantity()) {
            return org.springframework.http.ResponseEntity.ok(java.util.Map.of(
                "success", false, 
                "message", "Sản phẩm " + product.getName() + " không đủ số lượng trong kho. Chỉ còn " + product.getStockQuantity() + " sản phẩm."
            ));
        }
        
        if (existingItem.isPresent()) {
            CartItem item = existingItem.get();
            item.setQuantity(item.getQuantity() + quantity);
            cartItemRepository.save(item);
        } else {
            CartItem newItem = new CartItem();
            newItem.setCustomer(customer);
            newItem.setProduct(product);
            newItem.setQuantity(quantity);
            cartItemRepository.save(newItem);
        }
        
        // Count total items in cart
        int totalCartItems = cartItemRepository.findByCustomer(customer).stream().mapToInt(CartItem::getQuantity).sum();
        
        return org.springframework.http.ResponseEntity.ok(java.util.Map.of(
            "success", true,
            "message", "Đã thêm thành công " + quantity + " sản phẩm vào giỏ hàng!",
            "cartCount", totalCartItems
        ));
    }
    
    @GetMapping("/giohang")
    public String viewCart(Model model, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/dangnhap";
        }
        
        String email = authentication.getName();
        Customer customer = customerRepository.findByEmail(email).orElse(null);
        if (customer != null) {
            List<CartItem> cartItems = cartItemRepository.findByCustomer(customer);
            model.addAttribute("cartItems", cartItems);
            
            double total = cartItems.stream().mapToDouble(item -> item.getProduct().getPrice() * item.getQuantity()).sum();
            model.addAttribute("totalPrice", total);

            // Thêm các đơn hàng theo trạng thái
            List<com.example.demo.model.Order> pendingOrders = orderRepository.findByCustomerAndStatusOrderByOrderDateDesc(customer, "Chờ xác nhận");
            List<com.example.demo.model.Order> shippingOrders = orderRepository.findByCustomerAndStatusOrderByOrderDateDesc(customer, "Đang giao hàng");
            List<com.example.demo.model.Order> deliveredOrders = orderRepository.findByCustomerAndStatusOrderByOrderDateDesc(customer, "Đã giao hàng");
            List<com.example.demo.model.Order> receivedOrders = orderRepository.findByCustomerAndStatusOrderByOrderDateDesc(customer, "Đã nhận hàng");
            List<com.example.demo.model.Order> cancelledOrders = orderRepository.findByCustomerAndStatusOrderByOrderDateDesc(customer, "Đã hủy");
            
            model.addAttribute("pendingOrders", pendingOrders);
            model.addAttribute("shippingOrders", shippingOrders);
            model.addAttribute("deliveredOrders", deliveredOrders);
            model.addAttribute("receivedOrders", receivedOrders);
            model.addAttribute("cancelledOrders", cancelledOrders);

            // Tìm danh sách các ID sản phẩm mà khách hàng này đã đánh giá
            List<com.example.demo.model.Review> myReviews = reviewRepository.findByCustomer_CustomerId(customer.getCustomerId());
            java.util.Set<Long> reviewedProductIds = myReviews.stream()
                .map(r -> r.getProduct().getId())
                .collect(java.util.stream.Collectors.toSet());
            model.addAttribute("reviewedProductIds", reviewedProductIds);

            // Thêm các sản phẩm gợi ý (ví dụ: lấy 4 sản phẩm mới nhất)
            java.util.List<com.example.demo.model.Product> recommendedProducts = productRepository.findByDeletedFalse(
                org.springframework.data.domain.PageRequest.of(0, 4, org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "id"))
            ).getContent();
            model.addAttribute("recommendedProducts", recommendedProducts);

            java.util.Set<Long> wishlistedProductIds = new java.util.HashSet<>();
            if (authentication != null && authentication.isAuthenticated()) {
                wishlistedProductIds = wishlistItemRepository.findByCustomer(customer).stream()
                        .map(item -> item.getProduct().getId())
                        .collect(java.util.stream.Collectors.toSet());
            }
            model.addAttribute("wishlistedProductIds", wishlistedProductIds);
        }
        
        return "user/GioHang";
    }
    @PostMapping("/giohang/capnhat")
    public String updateCart(
            @RequestParam("cartItemId") Long cartItemId, 
            @RequestParam("action") String action, 
            Authentication authentication,
            org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        if (authentication == null || !authentication.isAuthenticated()) return "redirect:/dangnhap";
        String email = authentication.getName();
        Customer customer = customerRepository.findByEmail(email).orElse(null);
        if (customer != null) {
            Optional<CartItem> itemOpt = cartItemRepository.findById(cartItemId);
            if (itemOpt.isPresent() && itemOpt.get().getCustomer().getCustomerId().equals(customer.getCustomerId())) {
                CartItem item = itemOpt.get();
                if ("increase".equals(action)) {
                    if (item.getQuantity() + 1 > item.getProduct().getStockQuantity()) {
                        redirectAttributes.addFlashAttribute("error", "Sản phẩm " + item.getProduct().getName() + " không đủ số lượng trong kho. Chỉ còn " + item.getProduct().getStockQuantity() + " sản phẩm.");
                    } else {
                        item.setQuantity(item.getQuantity() + 1);
                        cartItemRepository.save(item);
                    }
                } else if ("decrease".equals(action)) {
                    if (item.getQuantity() > 1) {
                        item.setQuantity(item.getQuantity() - 1);
                        cartItemRepository.save(item);
                    } else {
                        cartItemRepository.delete(item);
                    }
                }
            }
        }
        return "redirect:/giohang";
    }

    @PostMapping("/giohang/xoa")
    public String removeFromCart(@RequestParam("cartItemId") Long cartItemId, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) return "redirect:/dangnhap";
        String email = authentication.getName();
        Customer customer = customerRepository.findByEmail(email).orElse(null);
        if (customer != null) {
            Optional<CartItem> itemOpt = cartItemRepository.findById(cartItemId);
            if (itemOpt.isPresent() && itemOpt.get().getCustomer().getCustomerId().equals(customer.getCustomerId())) {
                cartItemRepository.delete(itemOpt.get());
            }
        }
        return "redirect:/giohang";
    }

    @PostMapping("/api/giohang/capnhat")
    @org.springframework.web.bind.annotation.ResponseBody
    public org.springframework.http.ResponseEntity<?> updateCartAjax(
            @RequestParam("cartItemId") Long cartItemId, 
            @RequestParam("action") String action, 
            @RequestParam(value = "quantity", required = false) Integer quantity,
            Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) return org.springframework.http.ResponseEntity.status(401).build();
        String email = authentication.getName();
        Customer customer = customerRepository.findByEmail(email).orElse(null);
        if (customer != null) {
            Optional<CartItem> itemOpt = cartItemRepository.findById(cartItemId);
            if (itemOpt.isPresent() && itemOpt.get().getCustomer().getCustomerId().equals(customer.getCustomerId())) {
                CartItem item = itemOpt.get();
                java.util.Map<String, Object> response = new java.util.HashMap<>();
                
                if ("increase".equals(action)) {
                    if (item.getQuantity() + 1 > item.getProduct().getStockQuantity()) {
                        response.put("error", "Sản phẩm " + item.getProduct().getName() + " không đủ số lượng trong kho. Chỉ còn " + item.getProduct().getStockQuantity() + " sản phẩm.");
                    } else {
                        item.setQuantity(item.getQuantity() + 1);
                        cartItemRepository.save(item);
                    }
                } else if ("decrease".equals(action)) {
                    if (item.getQuantity() > 1) {
                        item.setQuantity(item.getQuantity() - 1);
                        cartItemRepository.save(item);
                    }
                } else if ("set".equals(action) && quantity != null) {
                    if (quantity > item.getProduct().getStockQuantity()) {
                        response.put("error", "Sản phẩm " + item.getProduct().getName() + " không đủ số lượng trong kho. Chỉ còn " + item.getProduct().getStockQuantity() + " sản phẩm.");
                        item.setQuantity(item.getProduct().getStockQuantity());
                    } else if (quantity < 1) {
                        item.setQuantity(1);
                    } else {
                        item.setQuantity(quantity);
                    }
                    cartItemRepository.save(item);
                }
                
                response.put("newQuantity", item.getQuantity());
                response.put("itemTotal", item.getQuantity() * item.getProduct().getPrice());
                
                return org.springframework.http.ResponseEntity.ok(response);
            }
        }
        return org.springframework.http.ResponseEntity.badRequest().build();
    }

    @PostMapping("/giohang/donhang/danhan")
    public String confirmOrderReceived(@RequestParam("orderId") Long orderId, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/dangnhap";
        }
        String email = authentication.getName();
        Customer customer = customerRepository.findByEmail(email).orElse(null);
        if (customer != null) {
            Optional<com.example.demo.model.Order> orderOpt = orderRepository.findById(orderId);
            if (orderOpt.isPresent() && orderOpt.get().getCustomer().getCustomerId().equals(customer.getCustomerId())) {
                com.example.demo.model.Order order = orderOpt.get();
                if ("Đã giao hàng".equals(order.getStatus())) {
                    order.setStatus("Đã nhận hàng");
                    orderRepository.save(order);
                }
            }
        }
        return "redirect:/giohang?tab=delivered";
    }

    @PostMapping("/giohang/donhang/huy")
    public String cancelOrder(@RequestParam("orderId") Long orderId, Authentication authentication, org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/dangnhap";
        }
        String email = authentication.getName();
        Customer customer = customerRepository.findByEmail(email).orElse(null);
        if (customer != null) {
            Optional<com.example.demo.model.Order> orderOpt = orderRepository.findById(orderId);
            if (orderOpt.isPresent() && orderOpt.get().getCustomer().getCustomerId().equals(customer.getCustomerId())) {
                com.example.demo.model.Order order = orderOpt.get();
                if ("Chờ xác nhận".equals(order.getStatus())) {
                    order.setStatus("Đã hủy");
                    orderRepository.save(order);
                    
                    // Hoàn lại số lượng tồn kho sản phẩm trong đơn hàng
                    for (com.example.demo.model.OrderDetail detail : order.getOrderDetails()) {
                        Product product = detail.getProduct();
                        product.setStockQuantity(product.getStockQuantity() + detail.getQuantity());
                        // Cập nhật lại status thành "Đang bán" nếu trước đó hết hàng
                        if ("Hết hàng".equals(product.getStatus()) && product.getStockQuantity() > 0) {
                            product.setStatus("Đang bán");
                        }
                        productRepository.save(product);
                    }
                    
                    redirectAttributes.addFlashAttribute("success", "Đơn hàng #" + orderId + " đã được hủy thành công.");
                } else {
                    redirectAttributes.addFlashAttribute("error", "Không thể hủy đơn hàng ở trạng thái này.");
                }
            }
        }
        return "redirect:/giohang?tab=pending";
    }

    @PostMapping("/giohang/danhgia")
    public String addProductReview(
            @RequestParam("productId") Long productId,
            @RequestParam("rating") int rating,
            @RequestParam("comment") String comment,
            @RequestParam(value = "orderDetailId", required = false) Long orderDetailId,
            Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/dangnhap";
        }
        String email = authentication.getName();
        Customer customer = customerRepository.findByEmail(email).orElse(null);
        if (customer != null) {
            Product product = productRepository.findById(productId).orElse(null);
            if (product != null) {
                com.example.demo.model.Review review = new com.example.demo.model.Review();
                review.setCustomer(customer);
                review.setProduct(product);
                review.setRating(rating);
                review.setComment(comment);
                reviewRepository.save(review);

                if (orderDetailId != null) {
                    orderDetailRepository.findById(orderDetailId).ifPresent(od -> {
                        od.setReviewed(true);
                        orderDetailRepository.save(od);
                    });
                }
            }
        }
        return "redirect:/giohang?tab=received";
    }

    @PostMapping("/api/giohang/danhgia")
    @org.springframework.web.bind.annotation.ResponseBody
    public org.springframework.http.ResponseEntity<?> addProductReviewAjax(
            @RequestParam("productId") Long productId,
            @RequestParam("rating") int rating,
            @RequestParam("comment") String comment,
            @RequestParam(value = "orderDetailId", required = false) Long orderDetailId,
            Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return org.springframework.http.ResponseEntity.status(401).build();
        }
        String email = authentication.getName();
        Customer customer = customerRepository.findByEmail(email).orElse(null);
        if (customer != null) {
            Product product = productRepository.findById(productId).orElse(null);
            if (product != null) {
                com.example.demo.model.Review review = new com.example.demo.model.Review();
                review.setCustomer(customer);
                review.setProduct(product);
                review.setRating(rating);
                review.setComment(comment);
                reviewRepository.save(review);
                
                if (orderDetailId != null) {
                    orderDetailRepository.findById(orderDetailId).ifPresent(od -> {
                        od.setReviewed(true);
                        orderDetailRepository.save(od);
                    });
                }
                
                java.util.Map<String, Object> response = new java.util.HashMap<>();
                response.put("success", true);
                response.put("productId", productId);
                return org.springframework.http.ResponseEntity.ok(response);
            }
        }
        return org.springframework.http.ResponseEntity.badRequest().build();
    }
}
