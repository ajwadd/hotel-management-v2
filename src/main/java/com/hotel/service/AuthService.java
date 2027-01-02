package com.hotel.service;

import com.hotel.exception.AuthenticationException;
import com.hotel.model.User;
import com.hotel.model.enums.UserRole;
import com.hotel.repository.UserRepository;
import com.hotel.repository.jdbc.UserRepositoryImpl;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Optional;

public class AuthService {

    private final UserRepository userRepository;
    private User currentUser;

    public AuthService() {
        this.userRepository = new UserRepositoryImpl();
    }

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User register(String username, String password, String fullName, String email, UserRole role) throws AuthenticationException {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new AuthenticationException("Le nom d'utilisateur et le mot de passe sont obligatoires.");
        }
        if (userRepository.findByUsername(username).isPresent()) {
            throw new AuthenticationException("Nom d'utilisateur déjà utilisé.");
        }
        if (userRepository.findByEmail(email).isPresent()) {
            throw new AuthenticationException("Adresse email déjà utilisée.");
        }

        String salt = generateSalt();
        String hash = hashPassword(password, salt);

        User user = new User();
        user.setUsername(username.trim());
        user.setPasswordHash(hash);
        user.setSalt(salt);
        user.setRole(role != null ? role : UserRole.CLIENT);
        user.setFullName(fullName.trim());
        user.setEmail(email.trim());

        return userRepository.save(user);
    }

    public User login(String username, String password) throws AuthenticationException {
        Optional<User> optUser = userRepository.findByUsername(username);
        if (optUser.isEmpty()) {
            throw new AuthenticationException("Identifiants incorrects (utilisateur inconnu).");
        }

        User user = optUser.get();
        String hashCandidate = hashPassword(password, user.getSalt());
        if (!hashCandidate.equals(user.getPasswordHash())) {
            throw new AuthenticationException("Identifiants incorrects (mot de passe invalide).");
        }

        this.currentUser = user;
        return user;
    }

    public void logout() {
        this.currentUser = null;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    public boolean isAdmin() {
        return currentUser != null && currentUser.getRole() == UserRole.ADMIN;
    }

    public void requireAdmin() throws AuthenticationException {
        if (!isAdmin()) {
            throw new AuthenticationException("Accès refusé : Cette fonctionnalité exige le rôle ADMINISTRATEUR.");
        }
    }

    public void requireLoggedIn() throws AuthenticationException {
        if (!isLoggedIn()) {
            throw new AuthenticationException("Accès refusé : Veuillez vous connecter.");
        }
    }

    private String generateSalt() {
        SecureRandom random = new SecureRandom();
        byte[] salt = new byte[16];
        random.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    private String hashPassword(String password, String salt) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(salt.getBytes(StandardCharsets.UTF_8));
            byte[] hash = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            throw new RuntimeException("Erreur de hachage du mot de passe", e);
        }
    }
}
