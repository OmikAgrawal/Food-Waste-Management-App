package com.foodwaste.service;

import com.foodwaste.dto.RegisterRequest;
import com.foodwaste.entity.Donor;
import com.foodwaste.entity.OrganizationType;
import com.foodwaste.entity.Role;
import com.foodwaste.entity.User;
import com.foodwaste.exception.ConflictException;
import com.foodwaste.exception.ForbiddenException;
import com.foodwaste.exception.UnauthorizedException;
import com.foodwaste.repository.DonorRepository;
import com.foodwaste.repository.NGORepository;
import com.foodwaste.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpSession;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthServiceTest {
    private UserRepository userRepository;
    private DonorRepository donorRepository;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        donorRepository = mock(DonorRepository.class);
        authService = new AuthService(userRepository, donorRepository, mock(NGORepository.class));
    }

    @Test
    void unauthenticatedSessionIsRejected() {
        assertThrows(UnauthorizedException.class, () -> authService.requireRole(new MockHttpSession(), Role.DONOR));
    }

    @Test
    void sessionCannotUseAnotherRole() {
        User ngo = new User();
        ngo.setId(7L);
        ngo.setRole(Role.NGO);
        when(userRepository.findById(7L)).thenReturn(Optional.of(ngo));
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(AuthService.USER_ID, 7L);

        assertThrows(ForbiddenException.class, () -> authService.requireRole(session, Role.DONOR));
    }

    @Test
    void findSignedInReturnsEmptyWhenAnonymousAndUserWhenLoggedIn() {
        assertTrue(authService.findSignedIn(new MockHttpSession()).isEmpty());

        User donor = new User();
        donor.setId(5L);
        donor.setRole(Role.DONOR);
        when(userRepository.findById(5L)).thenReturn(Optional.of(donor));
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(AuthService.USER_ID, 5L);

        assertEquals(5L, authService.findSignedIn(session).orElseThrow().getId());
    }

    @Test
    void registerTrimsEmailBeforeDuplicateCheck() {
        when(userRepository.existsByEmailIgnoreCase("cafe@example.com")).thenReturn(true);
        var request = new RegisterRequest("Cafe", "  Cafe@Example.com  ", "secret", Role.DONOR, "555-0100", "1 Main St");

        assertThrows(ConflictException.class, () -> authService.register(request));
    }

    @Test
    void registerPreservesSeededDonorOrganizationType() {
        Donor seededHostel = new Donor();
        seededHostel.setId(2L);
        seededHostel.setEmail("hostel@example.com");
        seededHostel.setOrganizationType(OrganizationType.HOSTEL);

        when(userRepository.existsByEmailIgnoreCase("hostel@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User saved = inv.getArgument(0);
            saved.setId(12L);
            return saved;
        });
        when(donorRepository.findByEmailIgnoreCase("hostel@example.com")).thenReturn(Optional.of(seededHostel));

        var request = new RegisterRequest("Sunrise Hostel", "hostel@example.com", "secret", Role.DONOR, "555-0102", "8 College Rd");
        authService.register(request);

        ArgumentCaptor<Donor> captor = ArgumentCaptor.forClass(Donor.class);
        verify(donorRepository).save(captor.capture());
        assertEquals(OrganizationType.HOSTEL, captor.getValue().getOrganizationType());
    }
}
