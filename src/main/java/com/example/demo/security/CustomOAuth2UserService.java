package com.example.demo.security;

import com.example.demo.model.Customer;
import com.example.demo.model.Role;
import com.example.demo.repository.CustomerRepository;
import com.example.demo.repository.RoleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User user = super.loadUser(userRequest);
        String email = user.getAttribute("email");
        String name = user.getAttribute("name");
        
        Customer customer = processOAuthPostLogin(email, name);
        
        Collection<GrantedAuthority> authorities = customer.getRoles().stream()
                .map(role -> new SimpleGrantedAuthority(role.getName()))
                .collect(Collectors.toList());

        return new CustomOAuth2User(user, authorities);
    }

    private Customer processOAuthPostLogin(String email, String name) {
        if (email == null || email.isEmpty()) {
            throw new OAuth2AuthenticationException("Email not found from OAuth2 provider");
        }

        Optional<Customer> existCustomer = customerRepository.findByEmail(email);
        
        if (existCustomer.isPresent()) {
            return existCustomer.get();
        } else {
            Customer newCustomer = new Customer();
            newCustomer.setEmail(email);
            newCustomer.setName(name);
            // Generate a random password since it's required by the DB
            newCustomer.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
            newCustomer.setPhone("");
            newCustomer.setAddress("Google Login");
            
            // Assign default role ROLE_USER
            Optional<Role> userRoleOpt = roleRepository.findByName("ROLE_USER");
            userRoleOpt.ifPresent(role -> newCustomer.getRoles().add(role));
            
            return customerRepository.save(newCustomer);
        }
    }
}
