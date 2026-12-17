package com.foodwaste.service;

import com.foodwaste.dto.RegisterRequest;
import com.foodwaste.entity.*;
import com.foodwaste.exception.ConflictException;
import com.foodwaste.exception.ForbiddenException;
import com.foodwaste.exception.NotFoundException;
import com.foodwaste.exception.UnauthorizedException;
import com.foodwaste.repository.DonorRepository;
import com.foodwaste.repository.NGORepository;
import com.foodwaste.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;

@Service
public class AuthService {
    public static final String USER_ID = "userId";

    private final UserRepository userRepository;
    private final DonorRepository donorRepository;
    private final NGORepository ngoRepository;

    public AuthService(UserRepository userRepository, DonorRepository donorRepository, NGORepository ngoRepository) {
        this.userRepository = userRepository;
        this.donorRepository = donorRepository;
        this.ngoRepository = ngoRepository;
    }

    @Transactional
    public User register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists");
        }

        User user = new User();
        user.setName(request.name().trim());
        user.setEmail(normalizedEmail);
        user.setPassword(request.password());
        user.setRole(request.role());
        user.setPhone(request.phone().trim());
        user.setAddress(request.address().trim());
        user = userRepository.save(user);

        if (user.getRole() == Role.DONOR) {
            Donor donor = donorRepository.findByEmailIgnoreCase(user.getEmail()).orElseGet(Donor::new);
            donor.setName(user.getName());
            if (donor.getOrganizationType() == null) {
                donor.setOrganizationType(OrganizationType.RESTAURANT);
            }
            donor.setPhone(user.getPhone());
            donor.setEmail(user.getEmail());
            donor.setAddress(user.getAddress());
            donor.setUser(user);
            donorRepository.save(donor);
        } else {
            NGO ngo = ngoRepository.findByEmailIgnoreCase(user.getEmail()).orElseGet(NGO::new);
            ngo.setName(user.getName());
            ngo.setContactPerson(user.getName());
            ngo.setPhone(user.getPhone());
            ngo.setEmail(user.getEmail());
            ngo.setAddress(user.getAddress());
            ngo.setUser(user);
            ngoRepository.save(ngo);
        }
        return user;
    }

    public User login(String email, String password) {
        User user = userRepository.findByEmailIgnoreCase(email.trim())
                .filter(account -> account.getPassword().equals(password))
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));
        return user;
    }

    public User requireRole(HttpSession session, Role requiredRole) {
        User user = requireSignedIn(session);
        if (user.getRole() != requiredRole) {
            throw new ForbiddenException("This action requires the " + requiredRole + " role");
        }
        return user;
    }

    public Optional<User> findSignedIn(HttpSession session) {
        Object id = session.getAttribute(USER_ID);
        if (!(id instanceof Long userId)) {
            return Optional.empty();
        }
        return userRepository.findById(userId);
    }

    public User requireSignedIn(HttpSession session) {
        Object id = session.getAttribute(USER_ID);
        if (!(id instanceof Long userId)) {
            throw new UnauthorizedException("Please log in to continue");
        }
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Signed-in user was not found"));
    }

    public Long requireDonorId(User user) {
        if (user.getRole() != Role.DONOR) {
            throw new ForbiddenException("This action requires the DONOR role");
        }
        return donorRepository.findByUser_Id(user.getId())
                .orElseThrow(() -> new NotFoundException("Donor profile was not found"))
                .getId();
    }

    public Long requireNgoId(User user) {
        if (user.getRole() != Role.NGO) {
            throw new ForbiddenException("This action requires the NGO role");
        }
        return ngoRepository.findByUser_Id(user.getId())
                .orElseThrow(() -> new NotFoundException("NGO profile was not found"))
                .getId();
    }
}
